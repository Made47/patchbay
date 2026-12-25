package pl.geesio.patchbay.compat.enderio;

import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.gametest.EnderIOTests;
import pl.geesio.patchbay.gametest.TestRegistry;

/** Integracja z Ender IO. Tej klasy wolno dotknąć tylko wtedy, gdy ten mod jest zainstalowany. */
public final class EnderIOCompat {
    private EnderIOCompat() {}

    public static void init() {
        ProbeAdapters.register(new EnderIOProductionAdapter());
        ProbeAdapters.register(new MachineAdapter());
        if (hasBankNetworks()) {
            ProbeAdapters.register(new CapacitorBankAdapter());
        }
        TestRegistry.add(EnderIOTests.class);
    }

    /** Wydania przed 8.2.13 i 9.0.7 nie mają jeszcze sieci banków; zostaje w nich zwykły odczyt energii. */
    private static boolean hasBankNetworks() {
        //? if >=1.20.5 {
        try {
            Class.forName("com.enderio.enderio.content.machines.capacitor_bank.CapacitorBankNetwork", false,
                    EnderIOCompat.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            return false;
        }
        //?}
        return true;
    }
}
