package id.bolphis.sipp.service;

import id.bolphis.sipp.persistence.StokBarang;
import id.bolphis.sipp.persistence.StokBarangRepository;
import id.bolphis.sipp.persistence.TransaksiPenjualan;
import id.bolphis.sipp.persistence.TransaksiPenjualanRepository;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Layanan transaksi penjualan kasir cabang (FR-008 & FR-009).
 * ASR-002 (Availability & Data Accuracy): @Transactional + PESSIMISTIC_WRITE row-level locking
 * menjamin pemotongan stok produk jadi bersifat atomik (0 race condition / akurasi 100%).
 */
@Service
public class PosTransactionService {

    private final StokBarangRepository stokRepository;
    private final TransaksiPenjualanRepository transaksiRepository;
    private final InventoryCatalogService catalogService;

    public PosTransactionService(
            StokBarangRepository stokRepository,
            TransaksiPenjualanRepository transaksiRepository,
            InventoryCatalogService catalogService) {
        this.stokRepository = stokRepository;
        this.transaksiRepository = transaksiRepository;
        this.catalogService = catalogService;
    }

    @Transactional
    public TransaksiRingkasanDto prosesPenjualanKasir(int idCabang, String idKasir, String kodeBarang, int jumlah) {
        // Validasi stok selalu membaca langsung dari DB dengan row-level lock (bukan dari cache)
        StokBarang stok = stokRepository.findByKodeBarangForUpdate(kodeBarang)
            .orElseThrow(() -> new IllegalArgumentException("Barang tidak ditemukan: " + kodeBarang));

        stok.kurangiStok(jumlah);
        stokRepository.save(stok);

        TransaksiPenjualan trx = transaksiRepository.save(
            new TransaksiPenjualan(idCabang, idKasir, kodeBarang, jumlah, LocalDateTime.now())
        );

        catalogService.invalidateCacheRingkasanStok();

        return new TransaksiRingkasanDto(
            trx.getId(), trx.getIdCabang(), trx.getIdKasir(),
            trx.getKodeBarang(), trx.getJumlah(), trx.getTanggalTransaksi()
        );
    }
}
