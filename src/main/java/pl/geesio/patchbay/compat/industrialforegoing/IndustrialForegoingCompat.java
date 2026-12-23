package pl.geesio.patchbay.compat.industrialforegoing;

import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.IndustrialForegoingTests;
import pl.geesio.patchbay.gametest.TestRegistry;

/** Integracja z Industrial Foregoing. Tej klasy wolno dotknąć tylko wtedy, gdy ten mod jest zainstalowany. */
public final class IndustrialForegoingCompat {
    private IndustrialForegoingCompat() {}

    public static void init() {
        ProbeAdapters.register(new IndustrialProductionAdapter());
        TestRegistry.add(IndustrialForegoingTests.class);
    }
}
