package id.bolphis.sipp.service;

public record StokRingkasanDto(
    String kodeBarang,
    String namaBarang,
    String jenis,
    String satuan,
    int jumlah
) {}
