# SIPP Bolphis — Proof-of-Concept Software Framework (ADPL SE-49-01)

Proyek Proof-of-Concept (PoC) ini berfokus membuktikan dukungan kombinasi ekosistem Software Framework Java terhadap seluruh Architecturally Significant Requirements (**ASR-001** s.d. **ASR-006**) pada Tugas Besar **SIPP: Sistem Informasi Produksi dan Persediaan (Bolphis)**.

## Prasyarat & Cara Menjalankan Pengujian
- JDK 21+
- Apache Maven 3.9+

Jalankan seluruh pengujian otomatis (profil `test` menggunakan H2 in-memory mode PostgreSQL):
```bash
mvn -B test
```
Ringkasan hasil eksekusi yang telah diverifikasi tersimpan pada `TEST_EXECUTION_LOG.txt` (**6/6 PASS — BUILD SUCCESS**).

## Pemetaan File PoC ke ASR
- **ASR-001 (Performance)**: `service/CacheConfig.java`, `service/InventoryCatalogService.java`, `persistence/StokBarang.java` (`@Index`)
- **ASR-002 (Availability & Data Accuracy)**: `persistence/StokBarangRepository.java` (`@Lock(PESSIMISTIC_WRITE)`), `service/PosTransactionService.java`, `service/InventoryProductionService.java`, `src/main/resources/application.yml` (Actuator Probes & PostgreSQL multi-host failover URL)
- **ASR-003 (Security)**: `security/SecurityConfig.java` (`BCryptPasswordEncoder(10)`, `STATELESS`, `@EnableMethodSecurity`), `presentation/SippApiController.java` (`@PreAuthorize`), `application.yml` (TLSv1.3)
- **ASR-004 (Scalability)**: `application.yml` (HikariCP pool & Hibernate batching), `persistence/TransaksiPenjualan.java` (composite index), `persistence/TransaksiPenjualanRepository.java` (`Pageable`), `service/ReportingService.java`
- **ASR-005 (Usability)**: `presentation/TransaksiInputRequest.java`, `presentation/BahanBakuInputRequest.java`, `presentation/GlobalExceptionHandler.java`, `presentation/Dashboardable.java`, `presentation/DesktopFormModel.java` (JavaFX `TextFormatter`, `Cancel & Undo`)
- **ASR-006 (Maintainability)**: Struktur 4-layer (`presentation`, `security`, `service`, `persistence`) + `src/test/java/id/bolphis/sipp/LayeredArchitectureTest.java` (ArchUnit)
