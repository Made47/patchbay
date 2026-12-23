package pl.geesio.patchbay.compat.ae2;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.Ae2Tests;

/** Integracja z Applied Energistics 2. Tej klasy wolno dotknąć tylko wtedy, gdy AE2 jest zainstalowany. */
public final class Ae2Compat {
    private Ae2Compat() {}

    public static void init(IEventBus modBus) {
        ProbeAdapters.register(new MeNetworkAdapter());
        modBus.addListener((RegisterGameTestsEvent event) -> event.register(Ae2Tests.class));
    }
}
