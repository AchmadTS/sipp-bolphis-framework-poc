package id.bolphis.sipp;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * ASR-006 (Maintainability): Pengujian otomatis arsitektur 4-layer SIPP Bolphis
 * menggunakan ArchUnit untuk mencegah pelanggaran dependensi antar-lapisan.
 * - Presentation -> hanya boleh mengakses Service (dilarang lompat ke Persistence)
 * - Security     -> lapisan filter keamanan terpusat
 * - Service      -> hanya boleh mengakses Persistence
 * - Persistence  -> tidak boleh mengakses lapisan di atasnya
 */
@AnalyzeClasses(
    packages = "id.bolphis.sipp",
    importOptions = ImportOption.DoNotIncludeTests.class
)
class LayeredArchitectureTest {

    @ArchTest
    static final ArchRule empatLayerHarusTerjaga = layeredArchitecture()
        .consideringAllDependencies()
        .layer("Presentation").definedBy("..presentation..")
        .layer("Security").definedBy("..security..")
        .layer("Service").definedBy("..service..")
        .layer("Persistence").definedBy("..persistence..")
        .whereLayer("Presentation").mayNotBeAccessedByAnyLayer()
        .whereLayer("Security").mayNotBeAccessedByAnyLayer()
        .whereLayer("Service").mayOnlyBeAccessedByLayers("Presentation", "Security")
        .whereLayer("Persistence").mayOnlyBeAccessedByLayers("Service");
}
