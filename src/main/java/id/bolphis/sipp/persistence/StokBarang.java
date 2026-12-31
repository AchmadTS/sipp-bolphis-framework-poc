package id.bolphis.sipp.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * Entitas persediaan barang/produk jadi & bahan baku SIPP Bolphis.
 * ASR-001 (Performance): @Index mempercepat pencarian berdasarkan kodeBarang & jenis.
 */
@Entity
@Table(
    name = "stok_barang",
    indexes = {
        @Index(name = "idx_stok_kode_barang", columnList = "kode_barang", unique = true),
        @Index(name = "idx_stok_jenis", columnList = "jenis")
    }
)
public class StokBarang {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kode_barang", nullable = false, unique = true, length = 32)
    private String kodeBarang;

    @Column(name = "nama_barang", nullable = false, length = 120)
    private String namaBarang;

    @Column(name = "jenis", nullable = false, length = 32)
    private String jenis; // BAHAN_BAKU atau PRODUK_JADI

    @Column(name = "satuan", nullable = false, length = 20)
    private String satuan;

    @Column(name = "jumlah", nullable = false)
    private int jumlah;

    protected StokBarang() {
    }

    public StokBarang(String kodeBarang, String namaBarang, String jenis, String satuan, int jumlah) {
        this.kodeBarang = kodeBarang;
        this.namaBarang = namaBarang;
        this.jenis = jenis;
        this.satuan = satuan;
        this.jumlah = jumlah;
    }

    public void tambahStok(int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Jumlah tambahan stok harus > 0");
        }
        this.jumlah += qty;
    }

    public void kurangiStok(int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Jumlah pengurangan stok harus > 0");
        }
        if (this.jumlah < qty) {
            throw new IllegalStateException(
                "Stok tidak mencukupi untuk " + namaBarang + " (tersedia: " + jumlah + ", diminta: " + qty + ")"
            );
        }
        this.jumlah -= qty;
    }

    public Long getId() { return id; }
    public String getKodeBarang() { return kodeBarang; }
    public String getNamaBarang() { return namaBarang; }
    public String getJenis() { return jenis; }
    public String getSatuan() { return satuan; }
    public int getJumlah() { return jumlah; }
}
