package id.bolphis.sipp.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repository persediaan barang dengan dukungan penguncian baris atomik (ACID).
 * ASR-002 (Availability & Data Accuracy): PESSIMISTIC_WRITE menghasilkan SELECT ... FOR UPDATE
 * untuk mencegah race condition saat Kasir & Kepala Produksi mengubah stok yang sama secara konkuren.
 */
public interface StokBarangRepository extends JpaRepository<StokBarang, Long> {

    Optional<StokBarang> findByKodeBarang(String kodeBarang);

    List<StokBarang> findByJenisOrderByKodeBarangAsc(String jenis);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM StokBarang s WHERE s.kodeBarang = :kodeBarang")
    Optional<StokBarang> findByKodeBarangForUpdate(@Param("kodeBarang") String kodeBarang);
}
