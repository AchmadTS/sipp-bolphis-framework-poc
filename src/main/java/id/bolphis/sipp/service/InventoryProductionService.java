package id.bolphis.sipp.service;

import id.bolphis.sipp.persistence.StokBarang;
import id.bolphis.sipp.persistence.StokBarangRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Layanan bahan baku (Purchasing), hasil produksi & barang rusak (Kepala Produksi).
 * ASR-002: menggunakan penguncian baris PESSIMISTIC_WRITE yang sama agar tidak bentrok dengan transaksi kasir.
 */
@Service
public class InventoryProductionService {

    private final StokBarangRepository stokRepository;
    private final InventoryCatalogService catalogService;

    public InventoryProductionService(
            StokBarangRepository stokRepository,
            InventoryCatalogService catalogService) {
        this.stokRepository = stokRepository;
        this.catalogService = catalogService;
    }

    @Transactional
    public StokRingkasanDto tambahBahanBaku(String kodeBarang, String namaBahan, String satuan, int jumlahMasuk) {
        StokBarang stok = stokRepository.findByKodeBarangForUpdate(kodeBarang)
            .orElseGet(() -> new StokBarang(kodeBarang, namaBahan, "BAHAN_BAKU", satuan, 0));
        stok.tambahStok(jumlahMasuk);
        StokBarang saved = stokRepository.save(stok);
        catalogService.invalidateCacheRingkasanStok();
        return toDto(saved);
    }

    @Transactional
    public StokRingkasanDto catatHasilProduksi(String kodeProduk, int jumlahProduksi) {
        StokBarang stok = stokRepository.findByKodeBarangForUpdate(kodeProduk)
            .orElseThrow(() -> new IllegalArgumentException("Produk tidak ditemukan: " + kodeProduk));
        stok.tambahStok(jumlahProduksi);
        StokBarang saved = stokRepository.save(stok);
        catalogService.invalidateCacheRingkasanStok();
        return toDto(saved);
    }

    @Transactional
    public StokRingkasanDto catatBarangRusak(String kodeProduk, int jumlahRusak) {
        StokBarang stok = stokRepository.findByKodeBarangForUpdate(kodeProduk)
            .orElseThrow(() -> new IllegalArgumentException("Produk tidak ditemukan: " + kodeProduk));
        stok.kurangiStok(jumlahRusak);
        StokBarang saved = stokRepository.save(stok);
        catalogService.invalidateCacheRingkasanStok();
        return toDto(saved);
    }

    private StokRingkasanDto toDto(StokBarang s) {
        return new StokRingkasanDto(s.getKodeBarang(), s.getNamaBarang(), s.getJenis(), s.getSatuan(), s.getJumlah());
    }
}
