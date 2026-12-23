package pl.geesio.patchbay.compat.powah;

import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.PowahTests;
import pl.geesio.patchbay.gametest.TestRegistry;

/** Integracja z Powah. Tej klasy wolno dotknąć tylko wtedy, gdy ten mod jest zainstalowany. */
public final class PowahCompat {
    private PowahCompat() {}

    public static void init() {
        ProbeAdapters.register(new PowahProductionAdapter());
        TestRegistry.add(PowahTests.class);
    }
}
