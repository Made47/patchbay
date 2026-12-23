package pl.geesio.patchbay.network;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import pl.geesio.patchbay.cabinet.CabinetMenu;
import pl.geesio.patchbay.cabinet.LinkedMenu;
import pl.geesio.patchbay.device.MonitorMenu;

import java.util.function.Consumer;

/** Wszystkie pakiety dotyczą okna, które gracz ma właśnie otwarte; spóźnione są ignorowane. */
public final class ModNetwork {
    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(CabinetViewPayload.TYPE, CabinetViewPayload.STREAM_CODEC, (msg, ctx) ->
                withMenu(ctx, LinkedMenu.class, msg.containerId(), menu -> {
                    // starszy widok cofnąłby na chwilę zmianę, którą klient już pokazuje
                    if (msg.reset() || msg.view().revision() >= menu.getView().revision()) {
                        menu.setView(msg.view());
                    }
                }));
        registrar.playToClient(ProbeMetricsPayload.TYPE, ProbeMetricsPayload.STREAM_CODEC, (msg, ctx) ->
                withMenu(ctx, LinkedMenu.class, msg.containerId(), menu -> menu.setMetrics(msg)));
        registrar.playToServer(SaveRulesPayload.TYPE, SaveRulesPayload.STREAM_CODEC, (msg, ctx) ->
                withMenu(ctx, CabinetMenu.class, msg.containerId(), menu -> menu.saveRules(msg.revision(), msg.rules())));
        registrar.playToServer(RequestMetricsPayload.TYPE, RequestMetricsPayload.STREAM_CODEC, (msg, ctx) ->
                withMenu(ctx, LinkedMenu.class, msg.containerId(), menu -> menu.sendMetrics(msg.probe())));
        registrar.playToServer(SaveSourcesPayload.TYPE, SaveSourcesPayload.STREAM_CODEC, (msg, ctx) ->
                withMenu(ctx, MonitorMenu.class, msg.containerId(), menu -> menu.saveSources(msg.sources())));
    }

    /** Pakiety są domyślnie obsługiwane w głównym wątku. */
    private static <T extends LinkedMenu> void withMenu(IPayloadContext ctx, Class<T> type, int containerId,
                                                        Consumer<T> action) {
        AbstractContainerMenu menu = ctx.player().containerMenu;
        if (type.isInstance(menu) && menu.containerId == containerId) {
            action.accept(type.cast(menu));
        }
    }
}
