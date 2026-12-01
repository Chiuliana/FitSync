package com.fitsync.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.FitSyncApplication;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/**
 * Verifies the boundaries between modules (specification, section 6, rule 3; NFR-07).
 * <p>
 * Spring Modulith treats every direct sub-package of {@code com.fitsync} as a module.
 * A module may use another module only through its base package or a named interface
 * (our {@code contracts} packages); everything else is internal. Cycles between modules are not allowed.
 */
class ModularityTests {

    private static final ApplicationModules MODULES = ApplicationModules.of(FitSyncApplication.class);

    @Test
    void modulesRespectTheirBoundaries() {
        MODULES.verify();
    }

    @Test
    void systemHasExactlyThePhaseOneModules() {
        // Guards against a typo creating an accidental module (e.g. "com.fitsync.trainig").
        // Media is added in Phase 2.
        assertThat(MODULES.stream().map(module -> module.getIdentifier().toString()))
                .containsExactlyInAnyOrder(
                        "sharedkernel", "identity", "training", "nutrition", "metrics",
                        "coaching", "social", "notification", "reporting");
    }

    @Test
    void writesModuleDocumentation() {
        // Writes PlantUML component diagrams to target/spring-modulith-docs:
        // a starting point for the component diagram in the report.
        new Documenter(MODULES)
                .writeModulesAsPlantUml()
                .writeIndividualModulesAsPlantUml();
    }
}
