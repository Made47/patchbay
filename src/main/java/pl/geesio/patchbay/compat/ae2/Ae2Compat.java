package pl.geesio.patchbay.compat.ae2;

import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.Ae2Tests;
import pl.geesio.patchbay.gametest.TestRegistry;

/** Integracja z Applied Energistics 2. Tej klasy wolno dotknąć tylko wtedy, gdy AE2 jest zainstalowany. */
public final class Ae2Compat {
    private Ae2Compat() {}

    public static void init() {
        ProbeAdapters.register(new MeNetworkAdapter());
        TestRegistry.add(Ae2Tests.class);
    }
}
