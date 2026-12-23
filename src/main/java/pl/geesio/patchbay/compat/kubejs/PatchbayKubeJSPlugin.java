package pl.geesio.patchbay.compat.kubejs;

import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventGroupRegistry;
import dev.latvian.mods.kubejs.event.EventHandler;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.script.BindingRegistry;
import dev.latvian.mods.kubejs.script.ScriptType;
import net.neoforged.neoforge.common.NeoForge;
import pl.geesio.patchbay.api.RuleChangedEvent;

/** Klasę ładuje tylko KubeJS (kubejs.plugins.txt). */
public class PatchbayKubeJSPlugin implements KubeJSPlugin {
    private static final EventGroup GROUP = EventGroup.of("PatchbayEvents");
    private static final EventHandler ADAPTERS = GROUP.startup("adapters", () -> AdaptersKubeEvent.class);
    private static final EventHandler RULE_CHANGED = GROUP.server("ruleChanged", () -> RuleChangedKubeEvent.class);

    @Override
    public void init() {
        NeoForge.EVENT_BUS.addListener((RuleChangedEvent event) -> {
            if (RULE_CHANGED.hasListeners()) {
                RULE_CHANGED.post(ScriptType.SERVER, new RuleChangedKubeEvent(event));
            }
        });
    }

    /** Skrypty startowe są już wczytane. */
    @Override
    public void initStartup() {
        if (ADAPTERS.hasListeners()) {
            AdaptersKubeEvent event = new AdaptersKubeEvent();
            ADAPTERS.post(ScriptType.STARTUP, event);
            event.registerAll();
        }
    }

    @Override
    public void registerEvents(EventGroupRegistry registry) {
        registry.register(GROUP);
    }

    @Override
    public void registerBindings(BindingRegistry bindings) {
        bindings.add("Patchbay", PatchbayBinding.class);
    }
}
