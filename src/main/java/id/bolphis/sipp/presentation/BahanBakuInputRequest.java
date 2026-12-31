package id.bolphis.sipp.presentation;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * DTO validasi input penerimaan bahan baku dari supplier (FR-004).
 */
public record BahanBakuInputRequest(
    @NotBlank(message = "Kode bahan baku wajib diisi")
    String kodeBarang,

    @NotBlank(message = "Nama bahan baku wajib diisi")
    String namaBahan,

    @NotBlank(message = "Satuan wajib diisi")
    String satuan,

    @Min(value = 1, message = "Jumlah bahan masuk minimal 1")
    int jumlahMasuk
) {}
