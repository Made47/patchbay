package pl.geesio.patchbay.compat.enderio;

//? if >=1.20.5 {
import com.enderio.enderio.content.machines.solar_panel.SolarPanelBlockEntity;
import com.enderio.enderio.content.machines.soul_engine.SoulEngineBlockEntity;
import com.enderio.enderio.content.machines.stirling_generator.StirlingGeneratorBlockEntity;
import com.enderio.enderio.foundation.souldata.EngineSoul;
//?} else {
/*import com.enderio.machines.common.blockentity.SoulEngineBlockEntity;
import com.enderio.machines.common.blockentity.StirlingGeneratorBlockEntity;
import com.enderio.machines.common.blockentity.solar.SolarPanelBlockEntity;
import com.enderio.machines.common.souldata.EngineSoul;
*///?}
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.probe.EnergyProductionAdapter;

/** Produkcja energii w generatorze Stirlinga, silniku dusz (Soul Engine) i panelach słonecznych Ender IO. */
final class EnderIOProductionAdapter extends EnergyProductionAdapter {
    EnderIOProductionAdapter() {
        super("enderio_energy_production");
    }

    @Nullable
    @Override
    protected Double production(ProbeContext context, @Nullable BlockEntity machine) {
        if (machine instanceof StirlingGeneratorBlockEntity generator) {
            // bez kondensatora paliwo spala się, ale energii z tego nie ma
            return generator.isGenerating() && generator.isCapacitorInstalled() ? (double) generator.getGenerationRate() : 0;
        }
        if (machine instanceof SolarPanelBlockEntity panel) {
            // w 1.20.1 sama moc nie uwzględnia zasłoniętego nieba
            return /*? if <1.20.5 {*//*!panel.isGenerating() ? 0 : *//*?}*/(double) panel.getGenerationRate();
        }
        return machine instanceof SoulEngineBlockEntity engine ? production(engine) : null;
    }

    /**
     * Silnik dusz wytwarza energię porcjami, więc to średnia. Najpierw co tick nabija licznik aż do progu duszy,
     * a w następnym ticku zużywa 1 mB paliwa, oddaje porcję i odejmuje próg. Bez miejsca na całą porcję stoi.
     */
    private static double production(SoulEngineBlockEntity engine) {
        EngineSoul.SoulData soul = soul(engine);
        if (soul == null || !engine.isCapacitorInstalled() || !hasFuel(engine)) {
            return 0;
        }
        int portion = (int) (soul.powerpermb() * engine.getGenerationRate());
        var buffer = engine.getEnergyStorage();
        //? if >=26.1 {
        /*long free = buffer.getCapacityAsLong() - buffer.getAmountAsLong();
        *///?} else {
        long free = buffer.getMaxEnergyStored() - buffer.getEnergyStored();
        //?}
        double burn = engine.getBurnRate();
        return free < portion ? 0 : portion * burn / (soul.tickpermb() + burn);
    }

    private static boolean hasFuel(SoulEngineBlockEntity engine) {
        return /*? if >=1.20.5 {*/engine.isActive()/*?} else {*//*engine.canAct() && engine.getFluidTank().getFluidAmount() > 0*//*?}*/;
    }

    /** Dane duszy są w prywatnym polu. */
    @Nullable
    private static EngineSoul.SoulData soul(SoulEngineBlockEntity engine) {
        try {
            var field = SoulEngineBlockEntity.class.getDeclaredField("soulData");
            field.setAccessible(true);
            return (EngineSoul.SoulData) field.get(engine);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Nieznana wersja Ender IO", e);
        }
    }
}
