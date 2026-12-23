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
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.probe.EnergyProductionAdapter;

/** Produkcja energii w generatorach Mekanism; liczby są takie jak w ich oknach. */
final class ProductionAdapter extends EnergyProductionAdapter {
    ProductionAdapter() {
        super("energy_production");
    }

    @Nullable
    @Override
    protected Double production(ProbeContext context, @Nullable BlockEntity machine) {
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
}
