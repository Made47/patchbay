package pl.geesio.patchbay.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.registry.ModMenus;

/** Kod tylko po stronie klienta. */
@Mod(value = Patchbay.MODID, dist = Dist.CLIENT)
public class PatchbayClient {
    public PatchbayClient(IEventBus modBus) {
        modBus.addListener(PatchbayClient::registerScreens);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.CABINET.get(), CabinetScreen::new);
    }
}
