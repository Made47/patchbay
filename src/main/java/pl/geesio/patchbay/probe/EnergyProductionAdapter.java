package pl.geesio.patchbay.probe;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;

import java.util.Set;

/**
 * Ile FE na tick wytwarza generator. Standardowe API energii podaje tylko stan bufora, z którego kable zabierają
 * energię na bieżąco, więc produkcję zna sam generator i każdy mod potrzebuje własnego adaptera.
 */
public abstract class EnergyProductionAdapter extends CapabilityAdapter<Double> {
    private static final String RATE = "rate";

    protected EnergyProductionAdapter(String name) {
        super(name);
    }

    /** Null, gdy to nie generator albo jego konstrukcja nie jest złożona: brak danych, a nie zero. */
    @Nullable
    protected abstract Double production(ProbeContext context, @Nullable BlockEntity machine);

    @Nullable
    @Override
    protected final Double find(ProbeContext context, @Nullable Direction side) {
        return production(context, context.level().getBlockEntity(context.pos()));
    }

    @Override
    protected final Set<String> keys(Double production) {
        return Set.of(RATE);
    }

    @Nullable
    @Override
    public final Reading.Value read(Double production, String key) {
        return key.equals(RATE) ? new Reading.Value(production, 0) : null;
    }

    @Override
    public final Component name(Metric metric) {
        return Component.translatable("metric.patchbay.energy_production");
    }
}
