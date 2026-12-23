package pl.geesio.patchbay.compat.powah;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import owmii.powah.block.furnator.FurnatorTile;
import owmii.powah.block.magmator.MagmatorTile;
import owmii.powah.block.reactor.ReactorPartTile;
import owmii.powah.block.reactor.ReactorTile;
import owmii.powah.block.solar.SolarTile;
import owmii.powah.block.thermo.ThermoTile;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.probe.EnergyProductionAdapter;

/**
 * Produkcja energii w generatorach Powah. Generator zatrzymany redstone'em albo bez paliwa zostawia w polach
 * ostatnie wartości, więc te warunki trzeba sprawdzić osobno.
 */
final class PowahProductionAdapter extends EnergyProductionAdapter {
    PowahProductionAdapter() {
        super("powah_energy_production");
    }

    @Nullable
    @Override
    protected Double production(ProbeContext context, @Nullable BlockEntity machine) {
        if (machine instanceof ReactorPartTile part) {
            machine = context.level().isLoaded(part.getCorePos()) ? part.core().orElse(null) : null;
        }
        if (machine instanceof ReactorTile reactor) {
            if (!reactor.isBuilt()) {
                return null;
            }
            return reactor.checkRedstone() && reactor.isRunning() ? reactor.calcProduction() : 0;
        }
        if (machine instanceof FurnatorTile furnator) {
            return furnator.checkRedstone() && furnator.isBurning() ? furnator.getGeneration() : 0.0;
        }
        if (machine instanceof MagmatorTile magmator) {
            return magmator.checkRedstone() && magmator.isBurning() ? magmator.getGeneration() : 0.0;
        }
        if (machine instanceof ThermoTile thermo) {
            return thermo.checkRedstone() && !thermo.getTank().isEmpty() ? thermo.generating : 0.0;
        }
        if (machine instanceof SolarTile solar) {
            return solar.checkRedstone() && seesSun(context.level(), solar) ? solar.getGeneration() : 0.0;
        }
        return null;
    }

    /** Panel nie zapisuje, czy pracuje. Te same warunki sprawdza Powah, poza pełnym buforem. */
    private static boolean seesSun(Level level, SolarTile solar) {
        return (solar.canSeeSky() || solar.hasLensOfEnder())
                && level.dimensionType().hasSkyLight() && level.getSkyDarken() < 4;
    }
}
