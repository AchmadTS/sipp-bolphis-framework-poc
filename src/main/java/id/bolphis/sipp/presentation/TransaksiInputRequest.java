package id.bolphis.sipp.presentation;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * DTO validasi input transaksi penjualan kasir cabang (FR-008).
 * ASR-005 (Usability): validasi deklaratif Jakarta Bean Validation menahan
 * 100% kesalahan input sebelum permintaan menyentuh lapisan bisnis/database.
 */
public record TransaksiInputRequest(
    @Min(value = 1, message = "ID Cabang harus antara 1 sampai 4")
    @Max(value = 4, message = "ID Cabang harus antara 1 sampai 4")
    int idCabang,

    @NotBlank(message = "ID Kasir wajib diisi")
    String idKasir,

    @NotBlank(message = "Kode produk wajib diisi")
    String kodeBarang,

    @Min(value = 1, message = "Jumlah penjualan minimal 1 unit")
    int jumlah
) {}
