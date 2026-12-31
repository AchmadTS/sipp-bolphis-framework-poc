package id.bolphis.sipp.presentation;

import java.util.List;

/**
 * Kontrak antarmuka Dashboardable sesuai Class Diagram SRS hal. 27 & arsitektur SIPP Bolphis.
 * ASR-005 (Usability - Maintain User Model) & ASR-006 (Maintainability - Encapsulate).
 */
public interface Dashboardable {
    String getRoleName();
    List<String> getMenuItems();
    String tampilkanDashboard();
}
