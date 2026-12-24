package in.beatbook;

import org.junit.jupiter.api.Test;

import org.springframework.modulith.core.ApplicationModules;

class ModuleStructureTest {

    /** Fails if a module uses another one's internals, or if two modules depend on each other. */
    @Test
    void modulesKeepToTheirBoundaries() {
        ApplicationModules.of(BeatbookApplication.class).verify();
    }
}
