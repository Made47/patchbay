package pl.geesio.patchbay.compat.mekanism;

import mekanism.api.heat.IHeatHandler;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.platform.Storages;
import pl.geesio.patchbay.probe.CapabilityAdapter;

import java.util.Set;

/** Temperatura w kelwinach, np. grzejnika, kotła albo reaktora. */
final class HeatAdapter extends CapabilityAdapter<IHeatHandler> {
    private static final String TEMPERATURE = "temperature";

    HeatAdapter() {
        super("mekanism_heat");
    }

    @Nullable
    @Override
    protected IHeatHandler find(ProbeContext context, @Nullable Direction side) {
        return Storages.find(context, Capabilities./*? if >=1.20.5 {*/HEAT/*?} else {*//*HEAT_HANDLER*//*?}*/, side);
    }

    @Override
    protected Set<String> keys(IHeatHandler handler) {
        return handler.getHeatCapacitorCount() == 0 ? Set.of() : Set.of(TEMPERATURE);
    }

    @Nullable
    @Override
    public Reading.Value read(IHeatHandler handler, String key) {
        return key.equals(TEMPERATURE) && handler.getHeatCapacitorCount() > 0
                ? new Reading.Value(handler.getTotalTemperature(), 0) : null;
    }

    @Override
    public Component name(Metric metric) {
        return Component.translatable("metric.patchbay.temperature");
    }
}
