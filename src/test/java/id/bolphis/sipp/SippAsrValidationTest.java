package id.bolphis.sipp;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.benmanes.caffeine.cache.stats.CacheStats;
import com.zaxxer.hikari.HikariDataSource;
import id.bolphis.sipp.persistence.StokBarang;
import id.bolphis.sipp.persistence.StokBarangRepository;
import id.bolphis.sipp.persistence.TransaksiPenjualan;
import id.bolphis.sipp.persistence.TransaksiPenjualanRepository;
import id.bolphis.sipp.presentation.Dashboardable;
import id.bolphis.sipp.presentation.DesktopFormModel;
import id.bolphis.sipp.service.InventoryCatalogService;
import id.bolphis.sipp.service.InventoryProductionService;
import id.bolphis.sipp.service.PosTransactionService;
import id.bolphis.sipp.service.ReportingService;
import id.bolphis.sipp.service.StokRingkasanDto;
import id.bolphis.sipp.service.TransaksiRingkasanDto;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SippAsrValidationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private StokBarangRepository stokRepository;
    @Autowired private TransaksiPenjualanRepository transaksiRepository;
    @Autowired private InventoryCatalogService catalogService;
    @Autowired private PosTransactionService posService;
    @Autowired private InventoryProductionService productionService;
    @Autowired private ReportingService reportingService;
    @Autowired private CacheManager cacheManager;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private DataSource dataSource;

    @BeforeEach
    void setUpStok() {
        catalogService.invalidateCacheRingkasanStok();
        if (stokRepository.findByKodeBarang("BP-CK-01").isEmpty()) {
            stokRepository.save(new StokBarang("BP-CK-01", "Bolen Pisang Coklat Keju", "PRODUK_JADI", "Box", 100));
            stokRepository.save(new StokBarang("BP-OR-01", "Bolen Pisang Original", "PRODUK_JADI", "Box", 80));
            stokRepository.save(new StokBarang("BB-PS-01", "Pisang Raja Matang", "BAHAN_BAKU", "Kg", 50));
        }
    }

    @Test
    @Order(1)
    @DisplayName("ASR-001 Performance: Caffeine Cache Hit & Query Response <= 2-3 detik")
    void testAsr001PerformanceCaffeineCache() {
        // Panggilan pertama (cache miss -> query DB)
        long t1Start = System.nanoTime();
        List<StokRingkasanDto> missResult = catalogService.getRingkasanStokByJenis("PRODUK_JADI");
        long missMs = (System.nanoTime() - t1Start) / 1_000_000;

        // Panggilan kedua sampai ke-10 (cache hit -> memori Caffeine)
        long t2Start = System.nanoTime();
        for (int i = 0; i < 10; i++) {
            List<StokRingkasanDto> hitResult = catalogService.getRingkasanStokByJenis("PRODUK_JADI");
            assertEquals(missResult.size(), hitResult.size());
        }
        double avgHitMs = ((System.nanoTime() - t2Start) / 1_000_000.0) / 10.0;

        CaffeineCache cache = (CaffeineCache) cacheManager.getCache("ringkasanStok");
        assertNotNull(cache);
        CacheStats stats = cache.getNativeCache().stats();

        assertTrue(stats.hitCount() >= 10, "Harus terjadi minimal 10 cache hit");
        assertTrue(avgHitMs < 2000.0, "Latensi rata-rata harus jauh di bawah 2.000 ms");

        System.out.printf(
            "[ASR-001 EVIDENCE] Performance | Cache Miss: %d ms | Avg Cache Hit (10x): %.3f ms | Hits: %d | Misses: %d | HitRate: %.1f%% | Target: <= 2000 ms [PASS]%n",
            missMs, avgHitMs, stats.hitCount(), stats.missCount(), stats.hitRate() * 100.0
        );
    }

    @Test
    @Order(2)
    @DisplayName("ASR-002 Availability & Data Accuracy: 20 Thread Konkuren (ACID Row Lock) + Actuator Health Probe")
    void testAsr002AvailabilityConcurrencyAndHealth() throws Exception {
        // Reset stok ke 100 tepat
        StokBarang barang = stokRepository.findByKodeBarang("BP-CK-01").orElseThrow();
        int delta = 100 - barang.getJumlah();
        if (delta > 0) productionService.catatHasilProduksi("BP-CK-01", delta);
        else if (delta < 0) productionService.catatBarangRusak("BP-CK-01", -delta);

        // 20 thread simultan: 15 transaksi kasir (masing-masing -5 box) + 5 catat barang rusak (masing-masing -5 box)
        // Total permintaan = 100 box; diharapkan SEMUA 20 berhasil dan stok akhir TEPAT 0 (0 race condition)
        int totalThreads = 20;
        ExecutorService executor = Executors.newFixedThreadPool(totalThreads);
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        List<Future<?>> futures = new ArrayList<>();

        long start = System.nanoTime();
        for (int i = 0; i < totalThreads; i++) {
            final int idx = i;
            futures.add(executor.submit(() -> {
                try {
                    startGate.await();
                    if (idx < 15) {
                        posService.prosesPenjualanKasir((idx % 4) + 1, "KSR-" + idx, "BP-CK-01", 5);
                    } else {
                        productionService.catatBarangRusak("BP-CK-01", 5);
                    }
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failCount.incrementAndGet();
                }
            }));
        }
        startGate.countDown();
        for (Future<?> f : futures) {
            f.get();
        }
        executor.shutdown();
        long concurrencyMs = (System.nanoTime() - start) / 1_000_000;

        int finalStok = stokRepository.findByKodeBarang("BP-CK-01").orElseThrow().getJumlah();
        assertEquals(20, successCount.get(), "Seluruh 20 transaksi konkuren valid harus berhasil");
        assertEquals(0, failCount.get(), "Tidak boleh ada transaksi gagal/selisih");
        assertEquals(0, finalStok, "Stok akhir harus TEPAT 0 (akurasi 100%, 0 race condition)");

        // Verifikasi penolakan atomik ketika stok sudah 0
        assertThrows(IllegalStateException.class,
            () -> posService.prosesPenjualanKasir(1, "KSR-X", "BP-CK-01", 1));

        // Uji Spring Boot Actuator Health & Readiness Probe (Ping/Echo < 10 detik)
        long hStart = System.nanoTime();
        mockMvc.perform(get("/actuator/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/actuator/health/readiness"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
        long healthMs = (System.nanoTime() - hStart) / 1_000_000;

        System.out.printf(
            "[ASR-002 EVIDENCE] Availability & Accuracy | 20 Concurrent Threads: %d OK / %d Err | Stok Awal: 100 -> Akhir: %d (100%% Akurat, 0 Race Condition) | Waktu: %d ms | Actuator Health/Readiness: UP (%d ms, Target Failover < 10000 ms) [PASS]%n",
            successCount.get(), failCount.get(), finalStok, concurrencyMs, healthMs
        );
    }

    @Test
    @Order(3)
    @DisplayName("ASR-003 Security: BCrypt Adaptive Hashing & Blokir RBAC Lintas-Role < 1 detik")
    void testAsr003SecurityBcryptAndRbac() throws Exception {
        String raw = "BolphisRahasia#2026";
        String hash1 = passwordEncoder.encode(raw);
        String hash2 = passwordEncoder.encode(raw);

        assertTrue(hash1.startsWith("$2a$10$"), "Password wajib ter-hash dengan BCrypt cost 10");
        assertNotEquals(raw, hash1, "Password tidak boleh tersimpan plaintext");
        assertNotEquals(hash1, hash2, "BCrypt random salt wajib menghasilkan hash berbeda");
        assertTrue(passwordEncoder.matches(raw, hash1));
        assertFalse(passwordEncoder.matches("SalahPassword", hash1));

        // 1) Tanpa kredensial -> HTTP 401 Unauthorized
        long tUnauth = System.nanoTime();
        mockMvc.perform(get("/api/stok/PRODUK_JADI"))
            .andExpect(status().isUnauthorized());
        long unauthMs = (System.nanoTime() - tUnauth) / 1_000_000;

        // 2) Kasir mencoba akses endpoint Purchasing -> HTTP 403 Forbidden
        long tForbid = System.nanoTime();
        mockMvc.perform(post("/api/purchasing/bahan-baku")
                .with(httpBasic("kasir_cabang1", "KasirBolphis#2026"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"kodeBarang\":\"BB-01\",\"namaBahan\":\"Gula\",\"satuan\":\"Kg\",\"jumlahMasuk\":10}"))
            .andExpect(status().isForbidden());
        long forbidMs = (System.nanoTime() - tForbid) / 1_000_000;

        // 3) Purchasing mengakses endpoint miliknya sendiri -> HTTP 200 OK
        mockMvc.perform(post("/api/purchasing/bahan-baku")
                .with(httpBasic("purchasing_gudang", "PurchasingBolphis#2026"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"kodeBarang\":\"BB-PS-01\",\"namaBahan\":\"Pisang Raja Matang\",\"satuan\":\"Kg\",\"jumlahMasuk\":10}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.kodeBarang").value("BB-PS-01"));

        assertTrue(unauthMs < 1000 && forbidMs < 1000, "Penolakan akses harus < 1 detik");

        System.out.printf(
            "[ASR-003 EVIDENCE] Security | BCrypt Hash Prefix: %s | Random Salt Unique: true | 401 Unauth: %d ms | 403 Cross-Role (Kasir->Purchasing): %d ms | 200 Authorized Purchasing: OK | Target: < 1000 ms [PASS]%n",
            hash1.substring(0, 7), unauthMs, forbidMs
        );
    }

    @Test
    @Order(4)
    @DisplayName("ASR-004 Scalability: HikariCP Pool & 8 Staf Konkuren di atas 50.000 Transaksi")
    void testAsr004ScalabilityHikariAndPagination50k() throws Exception {
        assertInstanceOf(HikariDataSource.class, dataSource, "DataSource wajib menggunakan HikariCP");
        HikariDataSource hikari = (HikariDataSource) dataSource;

        // Bersihkan 15 baris sisa pengujian ASR-002 agar dataset benchmark tepat 5.000 -> 50.000
        transaksiRepository.deleteAll();

        // Seed baseline 5.000 baris transaksi
        seedTransaksiBatch(5_000);
        double baselineMs = measureConcurrentReports(8, 20);

        // Tambah hingga total 50.000 baris transaksi (skala maksimum bulanan SIPP Bolphis)
        seedTransaksiBatch(45_000);
        long totalRows = transaksiRepository.count();
        assertEquals(50_000L, totalRows);

        double peak50kMs = measureConcurrentReports(8, 20);
        double diffPct = baselineMs > 0 ? ((peak50kMs - baselineMs) / baselineMs) * 100.0 : 0.0;
        double slaMarginPct = (peak50kMs / 3000.0) * 100.0;

        assertTrue(peak50kMs < 3000.0, "Waktu muat laporan terpaginasi pada 50.000 baris wajib <= 3000 ms");

        System.out.printf(
            "[ASR-004 EVIDENCE] Scalability | Pool: %s (max=%d) | Total Rows: %d | 8-User Avg (5k rows): %.2f ms | 8-User Avg (50k rows): %.2f ms | Delta: %.2f%% | SLA Used (vs 3000ms): %.2f%% [PASS]%n",
            hikari.getPoolName(), hikari.getMaximumPoolSize(), totalRows, baselineMs, peak50kMs, diffPct, slaMarginPct
        );
    }

    @Test
    @Order(5)
    @DisplayName("ASR-005 Usability: Bean Validation < 0.5 detik, Dashboardable & Cancel/Undo JavaFX")
    void testAsr005UsabilityValidationAndJavaFxModel() throws Exception {
        long countBefore = transaksiRepository.count();

        // Kirim input tidak valid: cabang 9 (di luar 1-4), kasir kosong, jumlah -5
        long tStart = System.nanoTime();
        mockMvc.perform(post("/api/kasir/transaksi")
                .with(httpBasic("kasir_cabang1", "KasirBolphis#2026"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idCabang\":9,\"idKasir\":\"\",\"kodeBarang\":\"\",\"jumlah\":-5}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.errors.idCabang").exists())
            .andExpect(jsonPath("$.errors.idKasir").exists())
            .andExpect(jsonPath("$.errors.jumlah").exists());
        long validationMs = (System.nanoTime() - tStart) / 1_000_000;

        assertEquals(countBefore, transaksiRepository.count(), "Input salah wajib tertahan sebelum menyentuh DB");
        assertTrue(validationMs < 500, "Validasi input harus selesai < 500 ms");

        // Uji Dashboardable per role (Maintain User Model)
        List<Dashboardable> dashboards = DesktopFormModel.buildRoleDashboards();
        assertEquals(3, dashboards.size());
        assertEquals(List.of("KASIR", "KEPALA_PRODUKSI", "PURCHASING"),
            dashboards.stream().map(Dashboardable::getRoleName).toList());

        // Uji JavaFX DesktopFormModel: Cancel & Undo + penolakan karakter non-digit
        DesktopFormModel form = new DesktopFormModel();
        form.updateJumlah("12");
        form.updateJumlah("25");
        assertThrows(IllegalArgumentException.class, () -> form.updateJumlah("abc"));
        form.undoLastEdit();
        assertEquals("12", form.getJumlahInput());
        form.cancelAndResetForm();
        assertEquals("", form.getJumlahInput());

        System.out.printf(
            "[ASR-005 EVIDENCE] Usability | Invalid Form Blocked (HTTP 400): %d ms (Target < 500 ms) | DB Untouched: true | Roles Dashboardable: 3 | JavaFX Cancel & Undo: OK [PASS]%n",
            validationMs
        );
    }

    private void seedTransaksiBatch(int count) {
        LocalDateTime base = LocalDateTime.of(2026, 12, 1, 8, 0);
        int batchSize = 1_000;
        List<TransaksiPenjualan> batch = new ArrayList<>(batchSize);
        for (int i = 0; i < count; i++) {
            batch.add(new TransaksiPenjualan(
                (i % 4) + 1,
                "KSR-" + ((i % 6) + 1),
                (i % 2 == 0) ? "BP-CK-01" : "BP-OR-01",
                (i % 5) + 1,
                base.plusMinutes(i)
            ));
            if (batch.size() == batchSize) {
                transaksiRepository.saveAll(batch);
                batch.clear();
            }
        }
        if (!batch.isEmpty()) {
            transaksiRepository.saveAll(batch);
        }
    }

    private double measureConcurrentReports(int users, int pageSize) throws Exception {
        // Warmup singkat agar JIT & query plan stabil
        reportingService.getLaporanCabang(1, 0, pageSize);

        ExecutorService pool = Executors.newFixedThreadPool(users);
        CountDownLatch gate = new CountDownLatch(1);
        List<Future<Long>> results = new ArrayList<>();
        for (int u = 0; u < users; u++) {
            final int cabang = (u % 4) + 1;
            results.add(pool.submit(() -> {
                gate.await();
                long s = System.nanoTime();
                Page<TransaksiRingkasanDto> page = reportingService.getLaporanCabang(cabang, 0, pageSize);
                assertFalse(page.isEmpty());
                return System.nanoTime() - s;
            }));
        }
        gate.countDown();
        double totalMs = 0.0;
        for (Future<Long> f : results) {
            totalMs += f.get() / 1_000_000.0;
        }
        pool.shutdown();
        return totalMs / users;
    }
}
