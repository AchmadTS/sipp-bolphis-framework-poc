package id.bolphis.sipp.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * Entitas transaksi penjualan cabang (FR-008 & FR-009).
 * ASR-001 & ASR-004: Composite index pada (id_cabang, tanggal_transaksi)
 * menjaga waktu query agregasi & paginasi tetap stabil hingga 50.000+ entri/bulan.
 */
@Entity
@Table(
    name = "transaksi_penjualan",
    indexes = {
        @Index(name = "idx_trx_cabang_tanggal", columnList = "id_cabang, tanggal_transaksi"),
        @Index(name = "idx_trx_kode_barang", columnList = "kode_barang")
    }
)
public class TransaksiPenjualan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_cabang", nullable = false)
    private int idCabang; // 1 s.d. 4 cabang Bolphis

    @Column(name = "id_kasir", nullable = false, length = 32)
    private String idKasir;

    @Column(name = "kode_barang", nullable = false, length = 32)
    private String kodeBarang;

    @Column(name = "jumlah", nullable = false)
    private int jumlah;

    @Column(name = "tanggal_transaksi", nullable = false)
    private LocalDateTime tanggalTransaksi;

    protected TransaksiPenjualan() {
    }

    public TransaksiPenjualan(int idCabang, String idKasir, String kodeBarang, int jumlah, LocalDateTime tanggalTransaksi) {
        this.idCabang = idCabang;
        this.idKasir = idKasir;
        this.kodeBarang = kodeBarang;
        this.jumlah = jumlah;
        this.tanggalTransaksi = tanggalTransaksi;
    }

    public Long getId() { return id; }
    public int getIdCabang() { return idCabang; }
    public String getIdKasir() { return idKasir; }
    public String getKodeBarang() { return kodeBarang; }
    public int getJumlah() { return jumlah; }
    public LocalDateTime getTanggalTransaksi() { return tanggalTransaksi; }
}
