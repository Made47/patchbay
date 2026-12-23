package pl.geesio.patchbay.compat.mekanismgenerators;

import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.MekanismGeneratorsTests;
import pl.geesio.patchbay.gametest.TestRegistry;

/** Integracja z Mekanism Generators. Tej klasy wolno dotknąć tylko wtedy, gdy ten mod jest zainstalowany. */
public final class MekanismGeneratorsCompat {
    private MekanismGeneratorsCompat() {}

    public static void init() {
        ProbeAdapters.register(new ProductionAdapter());
        TestRegistry.add(MekanismGeneratorsTests.class);
    }
}
