package id.bolphis.sipp.service;

import java.time.LocalDateTime;

public record TransaksiRingkasanDto(
    Long id,
    int idCabang,
    String idKasir,
    String kodeBarang,
    int jumlah,
    LocalDateTime tanggalTransaksi
) {}
