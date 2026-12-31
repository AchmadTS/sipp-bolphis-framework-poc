package id.bolphis.sipp.presentation;

import id.bolphis.sipp.service.InventoryCatalogService;
import id.bolphis.sipp.service.InventoryProductionService;
import id.bolphis.sipp.service.PosTransactionService;
import id.bolphis.sipp.service.ReportingService;
import id.bolphis.sipp.service.StokRingkasanDto;
import id.bolphis.sipp.service.TransaksiRingkasanDto;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST Controller terpusat dengan otorisasi RBAC berbasis anotasi (ASR-003)
 * dan validasi input instan @Valid (ASR-005).
 */
@RestController
@RequestMapping("/api")
public class SippApiController {

    private final InventoryCatalogService catalogService;
    private final InventoryProductionService productionService;
    private final PosTransactionService posService;
    private final ReportingService reportingService;

    public SippApiController(
            InventoryCatalogService catalogService,
            InventoryProductionService productionService,
            PosTransactionService posService,
            ReportingService reportingService) {
        this.catalogService = catalogService;
        this.productionService = productionService;
        this.posService = posService;
        this.reportingService = reportingService;
    }

    // FR-003 & FR-011: Ringkasan stok read-only (Caffeine Cache)
    @GetMapping("/stok/{jenis}")
    @PreAuthorize("hasAnyRole('KASIR', 'KEPALA_PRODUKSI', 'PURCHASING')")
    public List<StokRingkasanDto> getRingkasanStok(@PathVariable String jenis) {
        return catalogService.getRingkasanStokByJenis(jenis);
    }

    // FR-004 & FR-005: Khusus role PURCHASING
    @PostMapping("/purchasing/bahan-baku")
    @PreAuthorize("hasRole('PURCHASING')")
    public ResponseEntity<StokRingkasanDto> inputBahanBaku(@Valid @RequestBody BahanBakuInputRequest req) {
        return ResponseEntity.ok(
            productionService.tambahBahanBaku(req.kodeBarang(), req.namaBahan(), req.satuan(), req.jumlahMasuk())
        );
    }

    // FR-006 & FR-007: Khusus role KEPALA_PRODUKSI
    @PostMapping("/produksi/barang-rusak")
    @PreAuthorize("hasRole('KEPALA_PRODUKSI')")
    public ResponseEntity<StokRingkasanDto> inputBarangRusak(
            @RequestParam String kodeProduk,
            @RequestParam int jumlahRusak) {
        return ResponseEntity.ok(productionService.catatBarangRusak(kodeProduk, jumlahRusak));
    }

    // FR-008 & FR-009: Khusus role KASIR
    @PostMapping("/kasir/transaksi")
    @PreAuthorize("hasRole('KASIR')")
    public ResponseEntity<TransaksiRingkasanDto> inputTransaksi(@Valid @RequestBody TransaksiInputRequest req) {
        return ResponseEntity.ok(
            posService.prosesPenjualanKasir(req.idCabang(), req.idKasir(), req.kodeBarang(), req.jumlah())
        );
    }

    // FR-010: Laporan penjualan harian terpaginasi
    @GetMapping("/laporan/cabang/{idCabang}")
    @PreAuthorize("hasAnyRole('KASIR', 'KEPALA_PRODUKSI')")
    public Page<TransaksiRingkasanDto> getLaporanCabang(
            @PathVariable int idCabang,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return reportingService.getLaporanCabang(idCabang, page, size);
    }
}
