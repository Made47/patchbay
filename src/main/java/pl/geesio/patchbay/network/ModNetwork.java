package pl.geesio.patchbay.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import pl.geesio.patchbay.cabinet.CabinetMenu;

import java.util.function.Consumer;

/** Wszystkie pakiety dotyczą okna, które gracz ma właśnie otwarte; spóźnione są ignorowane. */
public final class ModNetwork {
    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(CabinetViewPayload.TYPE, CabinetViewPayload.STREAM_CODEC, (msg, ctx) ->
                withMenu(ctx, msg.containerId(), menu -> {
                    // starszy widok cofnąłby na chwilę zmianę, którą klient już pokazuje
                    if (msg.reset() || msg.view().revision() >= menu.getView().revision()) {
                        menu.setView(msg.view());
                    }
                }));
        registrar.playToClient(ProbeMetricsPayload.TYPE, ProbeMetricsPayload.STREAM_CODEC, (msg, ctx) ->
                withMenu(ctx, msg.containerId(), menu -> menu.setMetrics(msg)));
        registrar.playToServer(SaveRulesPayload.TYPE, SaveRulesPayload.STREAM_CODEC, (msg, ctx) ->
                withMenu(ctx, msg.containerId(), menu -> menu.saveRules(msg.revision(), msg.rules())));
        registrar.playToServer(RequestMetricsPayload.TYPE, RequestMetricsPayload.STREAM_CODEC, (msg, ctx) ->
                withMenu(ctx, msg.containerId(), menu -> menu.sendMetrics(msg.probe())));
    }

    /** Pakiety są domyślnie obsługiwane w głównym wątku. */
    private static void withMenu(IPayloadContext ctx, int containerId, Consumer<CabinetMenu> action) {
        if (ctx.player().containerMenu instanceof CabinetMenu menu && menu.containerId == containerId) {
            action.accept(menu);
        }
    }
}
