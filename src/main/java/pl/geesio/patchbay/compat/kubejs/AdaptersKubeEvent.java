package pl.geesio.patchbay.compat.kubejs;

import dev.latvian.mods.kubejs.event.KubeStartupEvent;
import net.minecraft.resources.ResourceLocation;
import pl.geesio.patchbay.api.ProbeAdapters;

import java.util.LinkedHashMap;
import java.util.Map;

/** Zdarzenie startowe, w którym skrypty dodają własne adaptery sond. */
public class AdaptersKubeEvent implements KubeStartupEvent {
    private final Map<ResourceLocation, ScriptAdapter> adapters = new LinkedHashMap<>();

    /** @param id bez przestrzeni nazw oznacza {@code kubejs:} */
    public ScriptAdapter create(String id) {
        ResourceLocation location = id.contains(":") ? ResourceLocation.parse(id)
                : ResourceLocation.fromNamespaceAndPath("kubejs", id);
        return adapters.computeIfAbsent(location, ScriptAdapter::new);
    }

    void registerAll() {
        adapters.values().forEach(ProbeAdapters::register);
    }
}
