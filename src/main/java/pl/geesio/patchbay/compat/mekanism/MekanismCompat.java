package pl.geesio.patchbay.compat.mekanism;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.MekanismTests;

/** Integracja z Mekanism. Tej klasy wolno dotknąć tylko wtedy, gdy Mekanism jest zainstalowany. */
public final class MekanismCompat {
    private MekanismCompat() {}

    public static void init(IEventBus modBus) {
        ProbeAdapters.register(new ChemicalAdapter());
        ProbeAdapters.register(new HeatAdapter());
        modBus.addListener((RegisterGameTestsEvent event) -> event.register(MekanismTests.class));
    }
}
