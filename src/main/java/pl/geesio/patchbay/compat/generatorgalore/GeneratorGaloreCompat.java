package pl.geesio.patchbay.compat.generatorgalore;

import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.GeneratorGaloreTests;
import pl.geesio.patchbay.gametest.TestRegistry;

/** Integracja z Generator Galore. Tej klasy wolno dotknąć tylko wtedy, gdy ten mod jest zainstalowany. */
public final class GeneratorGaloreCompat {
    private GeneratorGaloreCompat() {}

    public static void init() {
        ProbeAdapters.register(new GeneratorGaloreProductionAdapter());
        TestRegistry.add(GeneratorGaloreTests.class);
    }
}
