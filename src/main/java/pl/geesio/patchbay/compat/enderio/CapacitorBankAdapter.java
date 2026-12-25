package pl.geesio.patchbay.compat.enderio;

//? if >=1.20.5 {
import com.enderio.enderio.content.machines.capacitor_bank.CapacitorBankBlockEntity;
//?} else {
/*import com.enderio.machines.common.blockentity.capacitorbank.CapacitorBankBlockEntity;
import com.enderio.machines.common.io.energy.ILargeMachineEnergyStorage;
*///?}
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.probe.CapabilityAdapter;

import java.util.Set;

/**
 * Energia wszystkich połączonych banków kondensatorów, z dowolnego z nich. Zwykły odczyt energii kończy się
 * na około 2,1 mld FE, bo standardowe API liczy energię w int.
 */
final class CapacitorBankAdapter extends CapabilityAdapter<Reading.Value> {
    private static final String STORED = "stored";

    CapacitorBankAdapter() {
        super("capacitor_bank");
    }

    @Nullable
    @Override
    protected Reading.Value find(ProbeContext context, @Nullable Direction side) {
        if (!(context.level().getBlockEntity(context.pos()) instanceof CapacitorBankBlockEntity bank)) {
            return null;
        }
        //? if >=1.20.5 {
        var network = bank.getNetwork();
        return new Reading.Value(network.getTotalEnergyStored(), network.getTotalMaxEnergyStored());
        //?} else {
        /*return bank.getExposedEnergyStorage() instanceof ILargeMachineEnergyStorage storage
                ? new Reading.Value(storage.getLargeEnergyStored(), storage.getLargeMaxEnergyStored()) : null;
        *///?}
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
        return Component.translatable("metric.patchbay.capacitor_bank");
    }
}
