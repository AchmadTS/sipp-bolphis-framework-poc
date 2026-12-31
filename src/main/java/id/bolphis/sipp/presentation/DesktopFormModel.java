package id.bolphis.sipp.presentation;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.control.TextFormatter;

/**
 * Model formulir Desktop Client berbasis JavaFX Property & TextFormatter.
 * ASR-005 (Usability): menyediakan validasi format angka positif instan (< 0.5 detik)
 * serta fitur Cancel & Undo isian formulir sebelum disimpan ke server.
 */
public class DesktopFormModel {

    private final StringProperty jumlahInput = new SimpleStringProperty("");
    private final Deque<String> riwayatJumlah = new ArrayDeque<>();

    /**
     * TextFormatter JavaFX untuk menolak karakter non-digit secara instan di sisi klien.
     */
    public static TextFormatter<String> createPositiveIntegerFormatter() {
        return new TextFormatter<>(change ->
            change.getControlNewText().matches("\\d*") ? change : null
        );
    }

    public void updateJumlah(String nilaiBaru) {
        if (nilaiBaru == null || !nilaiBaru.matches("\\d*")) {
            throw new IllegalArgumentException("Input jumlah hanya menerima angka bulat positif");
        }
        riwayatJumlah.push(jumlahInput.get());
        jumlahInput.set(nilaiBaru);
    }

    public void undoLastEdit() {
        if (!riwayatJumlah.isEmpty()) {
            jumlahInput.set(riwayatJumlah.pop());
        }
    }

    public void cancelAndResetForm() {
        riwayatJumlah.clear();
        jumlahInput.set("");
    }

    public String getJumlahInput() {
        return jumlahInput.get();
    }

    public StringProperty jumlahInputProperty() {
        return jumlahInput;
    }

    public static List<Dashboardable> buildRoleDashboards() {
        return List.of(
            new Dashboardable() {
                @Override public String getRoleName() { return "KASIR"; }
                @Override public List<String> getMenuItems() {
                    return List.of("Input Transaksi Penjualan", "Dashboard Stok", "Laporan Penjualan Harian");
                }
                @Override public String tampilkanDashboard() {
                    return "Dashboard Kasir: " + String.join(" | ", getMenuItems());
                }
            },
            new Dashboardable() {
                @Override public String getRoleName() { return "KEPALA_PRODUKSI"; }
                @Override public List<String> getMenuItems() {
                    return List.of("Dashboard Total Stok", "Input Hasil Produksi", "Input Barang Rusak");
                }
                @Override public String tampilkanDashboard() {
                    return "Dashboard Kepala Produksi: " + String.join(" | ", getMenuItems());
                }
            },
            new Dashboardable() {
                @Override public String getRoleName() { return "PURCHASING"; }
                @Override public List<String> getMenuItems() {
                    return List.of("Input Bahan Baku Masuk", "Cek Persediaan Bahan Baku", "Dashboard Stok");
                }
                @Override public String tampilkanDashboard() {
                    return "Dashboard Purchasing: " + String.join(" | ", getMenuItems());
                }
            }
        );
    }
}
