package pl.geesio.patchbay.compat.refinedstorage;

import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.RefinedStorageTests;
import pl.geesio.patchbay.gametest.TestRegistry;

/** Integracja z Refined Storage 2. Tej klasy wolno dotknąć tylko wtedy, gdy ten mod jest zainstalowany. */
public final class RefinedStorageCompat {
    private RefinedStorageCompat() {}

    public static void init() {
        ProbeAdapters.register(new RefinedStorageAdapter());
        TestRegistry.add(RefinedStorageTests.class);
    }
}
