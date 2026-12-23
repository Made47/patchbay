package pl.geesio.patchbay.compat.create;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.CreateTests;

/** Integracja z Create. Tej klasy wolno dotknąć tylko wtedy, gdy Create jest zainstalowany. */
public final class CreateCompat {
    private CreateCompat() {}

    public static void init(IEventBus modBus) {
        ProbeAdapters.register(new KineticAdapter());
        modBus.addListener((RegisterGameTestsEvent event) -> event.register(CreateTests.class));
    }
}
