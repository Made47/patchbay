package pl.geesio.patchbay.probe;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;

import java.util.Set;

/** Energia (FE) zgromadzona w maszynie. */
public final class EnergyAdapter extends CapabilityAdapter<IEnergyStorage> {
    public static final String STORED = "stored";
    public static final EnergyAdapter INSTANCE = new EnergyAdapter();

    private EnergyAdapter() {
        super("energy", Capabilities.EnergyStorage.BLOCK);
    }

    @Override
    protected Set<String> keys(IEnergyStorage handler) {
        return Set.of(STORED);
    }

    @Nullable
    @Override
    public Reading.Value read(IEnergyStorage handler, String key) {
        return key.equals(STORED) ? new Reading.Value(handler.getEnergyStored(), handler.getMaxEnergyStored()) : null;
    }

    @Override
    public Component name(Metric metric) {
        return Component.translatable("metric.patchbay.energy");
    }
}
