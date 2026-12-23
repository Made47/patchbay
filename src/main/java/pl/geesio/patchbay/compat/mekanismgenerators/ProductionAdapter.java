package pl.geesio.patchbay.compat.mekanismgenerators;

import mekanism.common.tile.TileEntityBoundingBlock;
import mekanism.common.tile.prefab.TileEntityMultiblock;
import mekanism.common.util.UnitDisplayUtils.EnergyUnit;
import mekanism.generators.common.config.MekanismGeneratorsConfig;
import mekanism.generators.common.content.fusion.FusionReactorMultiblockData;
import mekanism.generators.common.content.turbine.TurbineMultiblockData;
import mekanism.generators.common.tile.TileEntityBioGenerator;
import mekanism.generators.common.tile.TileEntityGasGenerator;
import mekanism.generators.common.tile.TileEntityHeatGenerator;
import mekanism.generators.common.tile.TileEntitySolarGenerator;
import mekanism.generators.common.tile.TileEntityWindGenerator;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.probe.CapabilityAdapter;

import java.util.Set;

/**
 * Ile FE na tick wytwarza generator. Standardowe API energii podaje tylko stan bufora, z którego kable zabierają
 * energię na bieżąco, więc produkcję zna sam generator; liczby są takie jak w jego oknie.
 */
final class ProductionAdapter extends CapabilityAdapter<Double> {
    private static final String RATE = "rate";

    ProductionAdapter() {
        super("energy_production");
    }

    /** Null także dla niezłożonej turbiny lub reaktora: brak danych, a nie zero. */
    @Nullable
    @Override
    protected Double find(ProbeContext context, @Nullable Direction side) {
        BlockEntity machine = context.level().getBlockEntity(context.pos());
        if (machine instanceof TileEntityBoundingBlock part) { // np. wieża wiatraka
            var main = part.getMainPos();
            machine = context.level().isLoaded(main) ? context.level().getBlockEntity(main) : null;
        }
        if (machine instanceof TileEntitySolarGenerator solar) {
            return forgeEnergy(solar.getProductionRate());
        }
        if (machine instanceof TileEntityHeatGenerator heat) {
            return forgeEnergy(heat.getProductionRate());
        }
        if (machine instanceof TileEntityWindGenerator wind) {
            double multiplier = /*? if >=1.20.5 {*/wind.getCurrentMultiplier()/*?} else {*//*wind.getCurrentMultiplier().doubleValue()*//*?}*/;
            return wind.getActive() ? forgeEnergy(MekanismGeneratorsConfig.generators.windGenerationMin.get()) * multiplier : 0;
        }
        if (machine instanceof TileEntityBioGenerator bio) {
            return bio.getActive() ? forgeEnergy(MekanismGeneratorsConfig.generators.bioGeneration.get()) : 0;
        }
        if (machine instanceof TileEntityGasGenerator gas) {
            return forgeEnergy(gas.getGenerationRate()) * gas.getUsed() * gas.getMaxBurnTicks();
        }
        if (machine instanceof TileEntityMultiblock<?> part && part.getMultiblock().isFormed()) {
            if (part.getMultiblock() instanceof TurbineMultiblockData turbine) {
                return forgeEnergy(turbine.getProductionRate());
            }
            if (part.getMultiblock() instanceof FusionReactorMultiblockData reactor) {
                return forgeEnergy(reactor.getPassiveGeneration(false, true));
            }
        }
        return null;
    }

    /** Mekanism liczy w dżulach; przelicznik na FE można zmienić w jego ustawieniach. */
    //? if >=1.20.5 {
    private static double forgeEnergy(long joules) {
        return EnergyUnit.FORGE_ENERGY.convertToDouble(joules);
    }
    //?} else {
    /*private static double forgeEnergy(mekanism.api.math.FloatingLong joules) {
        return EnergyUnit.FORGE_ENERGY.convertTo(joules).doubleValue();
    }
    *///?}

    @Override
    protected Set<String> keys(Double production) {
        return Set.of(RATE);
    }

    @Nullable
    @Override
    public Reading.Value read(Double production, String key) {
        return key.equals(RATE) ? new Reading.Value(production, 0) : null;
    }

    @Override
    public Component name(Metric metric) {
        return Component.translatable("metric.patchbay.energy_production");
    }
}
