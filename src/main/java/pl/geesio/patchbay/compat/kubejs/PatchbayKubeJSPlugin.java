package pl.geesio.patchbay.compat.kubejs;

import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;
import dev.latvian.mods.kubejs.script.ScriptType;
import pl.geesio.patchbay.api.RuleChangedEvent;
//? if >=1.20.5 {
import dev.latvian.mods.kubejs.event.EventGroupRegistry;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.script.BindingRegistry;
//?} else {
/*import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.script.BindingsEvent;
*///?}

/** Klasę ładuje tylko KubeJS (kubejs.plugins.txt). */
public class PatchbayKubeJSPlugin /*? if >=1.20.5 {*/implements/*?} else {*//*extends*//*?}*/ KubeJSPlugin {
    private static final EventGroup GROUP = EventGroup.of("PatchbayEvents");
    private static final EventHandler ADAPTERS = GROUP.startup("adapters", () -> AdaptersKubeEvent.class);
    private static final EventHandler RULE_CHANGED = GROUP.server("ruleChanged", () -> RuleChangedKubeEvent.class);

    @Override
    public void init() {
        RuleChangedEvent.listen(event -> {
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
    public void registerEvents(/*? if >=1.20.5 {*/EventGroupRegistry registry/*?}*/) {
        //? if >=1.20.5
        registry.register(GROUP);
        //? if <1.20.5
        /*GROUP.register();*/
    }

    @Override
    public void registerBindings(/*? if >=1.20.5 {*/BindingRegistry/*?} else {*//*BindingsEvent*//*?}*/ bindings) {
        bindings.add("Patchbay", PatchbayBinding.class);
    }
}
