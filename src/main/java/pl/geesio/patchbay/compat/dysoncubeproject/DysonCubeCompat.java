package pl.geesio.patchbay.compat.dysoncubeproject;

import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.DysonCubeTests;
import pl.geesio.patchbay.gametest.TestRegistry;

/** Integracja z Dyson Cube Project. Tej klasy wolno dotknąć tylko wtedy, gdy ten mod jest zainstalowany. */
public final class DysonCubeCompat {
    private DysonCubeCompat() {}

    public static void init() {
        ProbeAdapters.register(new RayReceiverProductionAdapter());
        TestRegistry.add(DysonCubeTests.class);
    }
}
