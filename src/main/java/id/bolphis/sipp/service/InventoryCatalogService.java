package id.bolphis.sipp.service;

import id.bolphis.sipp.persistence.StokBarangRepository;
import java.util.List;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Layanan katalog & ringkasan stok read-only untuk tampilan Dashboard.
 * ASR-001 (Performance): @Cacheable menyajikan data dashboard dari Caffeine Cache
 * tanpa query berulang ke basis data; @CacheEvict membersihkan cache setiap ada mutasi stok.
 */
@Service
public class InventoryCatalogService {

    private final StokBarangRepository stokRepository;

    public InventoryCatalogService(StokBarangRepository stokRepository) {
        this.stokRepository = stokRepository;
    }

    @Cacheable(value = "ringkasanStok", key = "#jenis")
    @Transactional(readOnly = true)
    public List<StokRingkasanDto> getRingkasanStokByJenis(String jenis) {
        return stokRepository.findByJenisOrderByKodeBarangAsc(jenis).stream()
            .map(s -> new StokRingkasanDto(s.getKodeBarang(), s.getNamaBarang(), s.getJenis(), s.getSatuan(), s.getJumlah()))
            .toList();
    }

    @CacheEvict(value = "ringkasanStok", allEntries = true)
    public void invalidateCacheRingkasanStok() {
        // Anotasi @CacheEvict otomatis membersihkan entri cache read-only.
    }
}
