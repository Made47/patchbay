package pl.geesio.patchbay.compat.refinedstorage1;

import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.RefinedStorage1Tests;
import pl.geesio.patchbay.gametest.TestRegistry;

/** Integracja z Refined Storage 1 (do gry 1.20.1). Tej klasy wolno dotknąć tylko wtedy, gdy ten mod jest zainstalowany. */
public final class RefinedStorage1Compat {
    private RefinedStorage1Compat() {}

    public static void init() {
        ProbeAdapters.register(new RefinedStorage1Adapter());
        TestRegistry.add(RefinedStorage1Tests.class);
    }
}
