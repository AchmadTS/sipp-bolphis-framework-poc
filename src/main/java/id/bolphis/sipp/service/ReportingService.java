package id.bolphis.sipp.service;

import id.bolphis.sipp.persistence.TransaksiPenjualanRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Layanan laporan penjualan cabang terpaginasi (FR-010 & FR-011).
 * ASR-004 (Scalability): menggunakan Spring Data Pageable agar pemuatan laporan
 * tetap ringan meskipun tabel transaksi mencapai 50.000+ entri per bulan.
 */
@Service
public class ReportingService {

    private final TransaksiPenjualanRepository transaksiRepository;

    public ReportingService(TransaksiPenjualanRepository transaksiRepository) {
        this.transaksiRepository = transaksiRepository;
    }

    @Transactional(readOnly = true)
    public Page<TransaksiRingkasanDto> getLaporanCabang(int idCabang, int page, int size) {
        return transaksiRepository
            .findByIdCabangOrderByTanggalTransaksiDesc(idCabang, PageRequest.of(page, size))
            .map(t -> new TransaksiRingkasanDto(
                t.getId(), t.getIdCabang(), t.getIdKasir(),
                t.getKodeBarang(), t.getJumlah(), t.getTanggalTransaksi()
            ));
    }
}
