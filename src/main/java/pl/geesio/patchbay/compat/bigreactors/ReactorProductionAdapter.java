package pl.geesio.patchbay.compat.bigreactors;

import it.zerono.mods.extremereactors.gamecontent.multiblock.reactor.MultiblockReactor;
import it.zerono.mods.extremereactors.gamecontent.multiblock.reactor.part.AbstractReactorEntity;
import it.zerono.mods.extremereactors.gamecontent.multiblock.turbine.MultiblockTurbine;
import it.zerono.mods.extremereactors.gamecontent.multiblock.turbine.part.AbstractTurbineEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.probe.EnergyProductionAdapter;

/** Produkcja energii w reaktorach i turbinach Extreme Reactors, z dowolnego bloku złożonej konstrukcji. */
final class ReactorProductionAdapter extends EnergyProductionAdapter {
    ReactorProductionAdapter() {
        super("extremereactors_energy_production");
    }

    @Nullable
    @Override
    protected Double production(ProbeContext context, @Nullable BlockEntity machine) {
        if (machine instanceof AbstractReactorEntity part && part.isMachineAssembled()) {
            return part.getMultiblockController().map(ReactorProductionAdapter::reactor).orElse(null);
        }
        if (machine instanceof AbstractTurbineEntity part && part.isMachineAssembled()) {
            return part.getMultiblockController().map(MultiblockTurbine::getEnergyGeneratedLastTick).orElse(null);
        }
        return null;
    }

    /** Reaktor z chłodzeniem aktywnym podaje w tym samym polu milibary pary; energii nie wytwarza. */
    private static double reactor(MultiblockReactor reactor) {
        return reactor.getOperationalMode().isPassive() ? reactor.getUiStats().getAmountGeneratedLastTick() : 0;
    }
}
