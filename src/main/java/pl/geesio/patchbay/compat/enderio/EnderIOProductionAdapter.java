package pl.geesio.patchbay.compat.enderio;

//? if >=1.20.5 {
import com.enderio.enderio.content.machines.solar_panel.SolarPanelBlockEntity;
import com.enderio.enderio.content.machines.stirling_generator.StirlingGeneratorBlockEntity;
//?} else {
/*import com.enderio.machines.common.blockentity.StirlingGeneratorBlockEntity;
import com.enderio.machines.common.blockentity.solar.SolarPanelBlockEntity;
*///?}
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.probe.EnergyProductionAdapter;

/** Produkcja energii w generatorze Stirlinga i panelach słonecznych Ender IO. */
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
        return null;
    }
}
