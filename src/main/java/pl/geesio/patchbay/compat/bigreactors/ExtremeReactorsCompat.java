package pl.geesio.patchbay.compat.bigreactors;

import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.ExtremeReactorsTests;
import pl.geesio.patchbay.gametest.TestRegistry;

/** Integracja z Extreme Reactors. Tej klasy wolno dotknąć tylko wtedy, gdy ten mod jest zainstalowany. */
public final class ExtremeReactorsCompat {
    private ExtremeReactorsCompat() {}

    public static void init() {
        ProbeAdapters.register(new ReactorProductionAdapter());
        TestRegistry.add(ExtremeReactorsTests.class);
    }
}
