package pl.geesio.patchbay.probe;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.platform.Storages;

import java.util.Set;

/** Energia zgromadzona w maszynie. */
public final class EnergyAdapter extends CapabilityAdapter<Reading.Value> {
    public static final String STORED = "stored";
    public static final EnergyAdapter INSTANCE = new EnergyAdapter();

    private EnergyAdapter() {
        super("energy");
    }

    @Nullable
    @Override
    protected Reading.Value find(ProbeContext context, @Nullable Direction side) {
        return Storages.energy(context, side);
    }

    @Override
    protected Set<String> keys(Reading.Value energy) {
        return Set.of(STORED);
    }

    @Nullable
    @Override
    public Reading.Value read(Reading.Value energy, String key) {
        return key.equals(STORED) ? energy : null;
    }

    @Override
    public Component name(Metric metric) {
        return Component.translatable("metric.patchbay.energy");
    }
}
