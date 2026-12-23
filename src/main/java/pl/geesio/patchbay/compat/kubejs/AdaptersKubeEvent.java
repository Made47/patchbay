package pl.geesio.patchbay.compat.kubejs;

//? if >=1.20.5
import dev.latvian.mods.kubejs.event.KubeStartupEvent;
//? if <1.20.5
/*import dev.latvian.mods.kubejs.event.StartupEventJS;*/
import net.minecraft.resources.ResourceLocation;
import pl.geesio.patchbay.api.ProbeAdapters;

import java.util.LinkedHashMap;
import java.util.Map;

/** Zdarzenie startowe, w którym skrypty dodają własne adaptery sond. */
public class AdaptersKubeEvent /*? if >=1.20.5 {*/implements KubeStartupEvent/*?} else {*//*extends StartupEventJS*//*?}*/ {
    private final Map<ResourceLocation, ScriptAdapter> adapters = new LinkedHashMap<>();

    /** @param id bez przestrzeni nazw oznacza {@code kubejs:} */
    public ScriptAdapter create(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id.contains(":") ? id : "kubejs:" + id);
        if (location == null) {
            throw new IllegalArgumentException("Nieprawidłowe id adaptera: " + id);
        }
        return adapters.computeIfAbsent(location, ScriptAdapter::new);
    }

    void registerAll() {
        adapters.values().forEach(ProbeAdapters::register);
    }
}
