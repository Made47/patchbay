package pl.geesio.patchbay.compat.dysoncubeproject;

import com.buuz135.dysoncubeproject.Config;
import com.buuz135.dysoncubeproject.block.tile.MultiblockStructureBlockEntity;
import com.buuz135.dysoncubeproject.block.tile.RayReceiverBlockEntity;
import com.buuz135.dysoncubeproject.world.DysonSphereProgressSavedData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.probe.EnergyProductionAdapter;

/**
 * Moc, którą sfera Dysona daje odbiornikowi promieni. Mod nie zapisuje, ile z niej wziął konkretny odbiornik,
 * więc każdy odbiornik tej samej sfery pokazuje całą dostępną moc, także przy pełnym buforze.
 */
final class RayReceiverProductionAdapter extends EnergyProductionAdapter {
    RayReceiverProductionAdapter() {
        super("dysoncubeproject_energy_production");
    }

    @Nullable
    @Override
    protected Double production(ProbeContext context, @Nullable BlockEntity machine) {
        Level level = context.level();
        if (machine instanceof MultiblockStructureBlockEntity part) {
            var controller = part.getControllerPos();
            machine = controller != null && level.isLoaded(controller) ? level.getBlockEntity(controller) : null;
        }
        if (!(machine instanceof RayReceiverBlockEntity receiver)) {
            return null;
        }
        var spheres = DysonSphereProgressSavedData.get(level);
        var sphere = spheres == null ? null : spheres.getSpheres().get(receiver.getDysonSphereId());
        if (sphere == null || !level.isDay() || level.isRaining() || !level.canSeeSky(receiver.getBlockPos().above())) {
            return 0.0;
        }
        return Math.min(Config.RAY_RECEIVER_EXTRACT_POWER, (double) sphere.getSolarPanels() * Config.POWER_PER_SAIL);
    }
}
