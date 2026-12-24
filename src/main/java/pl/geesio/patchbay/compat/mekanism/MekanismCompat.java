package pl.geesio.patchbay.compat.mekanism;

import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.MekanismTests;
import pl.geesio.patchbay.gametest.TestRegistry;

/** Integracja z Mekanism. Tej klasy wolno dotknąć tylko wtedy, gdy Mekanism jest zainstalowany. */
public final class MekanismCompat {
    private MekanismCompat() {}

    public static void init() {
        ProbeAdapters.register(new ChemicalAdapter());
        ProbeAdapters.register(new HeatAdapter());
        ProbeAdapters.register(new InductionMatrixAdapter());
        TestRegistry.add(MekanismTests.class);
    }
}
