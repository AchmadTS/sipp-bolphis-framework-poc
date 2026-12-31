package id.bolphis.sipp.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository transaksi penjualan dengan dukungan paginasi Spring Data.
 * ASR-004 (Scalability): Pageable membatasi ukuran result set agar memori server
 * dan waktu muat laporan tetap stabil hingga 50.000+ transaksi/bulan.
 */
public interface TransaksiPenjualanRepository extends JpaRepository<TransaksiPenjualan, Long> {

    Page<TransaksiPenjualan> findByIdCabangOrderByTanggalTransaksiDesc(int idCabang, Pageable pageable);

    long countByIdCabang(int idCabang);
}
