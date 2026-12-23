package pl.geesio.patchbay.compat.refinedstorage;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.RefinedStorageTests;

/** Integracja z Refined Storage 2. Tej klasy wolno dotknąć tylko wtedy, gdy ten mod jest zainstalowany. */
public final class RefinedStorageCompat {
    private RefinedStorageCompat() {}

    public static void init(IEventBus modBus) {
        ProbeAdapters.register(new RefinedStorageAdapter());
        modBus.addListener((RegisterGameTestsEvent event) -> event.register(RefinedStorageTests.class));
    }
}
