package pl.geesio.patchbay.network;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import pl.geesio.patchbay.cabinet.LinkedMenu;
import pl.geesio.patchbay.platform.Network;

import java.util.function.Consumer;

/** Wszystkie pakiety dotyczą okna, które gracz ma właśnie otwarte; spóźnione są ignorowane. */
public final class ModNetwork {
    private ModNetwork() {}

    public static void init() {
        Network.register(CabinetViewPayload.class, CabinetViewPayload::read);
        Network.register(ProbeMetricsPayload.class, ProbeMetricsPayload::read);
        Network.register(MonitorSourcesPayload.class, MonitorSourcesPayload::read);
        Network.register(SaveRulesPayload.class, SaveRulesPayload::read);
        Network.register(RequestMetricsPayload.class, RequestMetricsPayload::read);
        Network.register(SaveSourcesPayload.class, SaveSourcesPayload::read);
    }

    static <T extends LinkedMenu> void withMenu(Player player, Class<T> type, int containerId, Consumer<T> action) {
        AbstractContainerMenu menu = player.containerMenu;
        if (type.isInstance(menu) && menu.containerId == containerId) {
            action.accept(type.cast(menu));
        }
    }
}
