package pl.geesio.patchbay.compat.create;

import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.CreateTests;
import pl.geesio.patchbay.gametest.TestRegistry;

/** Integracja z Create. Tej klasy wolno dotknąć tylko wtedy, gdy Create jest zainstalowany. */
public final class CreateCompat {
    private CreateCompat() {}

    public static void init() {
        ProbeAdapters.register(new KineticAdapter());
        TestRegistry.add(CreateTests.class);
    }
}
