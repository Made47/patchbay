package pl.geesio.patchbay.gametest;

import com.buuz135.dysoncubeproject.Config;
import com.buuz135.dysoncubeproject.block.tile.RayReceiverBlockEntity;
import com.buuz135.dysoncubeproject.world.DysonSphereProgressSavedData;
import com.buuz135.dysoncubeproject.world.DysonSphereStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import pl.geesio.patchbay.api.Metric;

import static pl.geesio.patchbay.gametest.TestKit.entity;

/** Rejestruje je DysonCubeCompat. */
public final class DysonCubeTests {
    private DysonCubeTests() {}

    private static final BlockPos RECEIVER = new BlockPos(3, 1, 3);
    private static final Metric PRODUCTION = CompatTests.metric("dysoncubeproject_energy_production", "rate");
    private static final int PANELS = 5;

    /** Odbiornik musi widzieć niebo (sonda go nie zasłania); pod dachem nie dostaje nic. */
    @ModTest
    public static void readsProduction(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, RECEIVER, "dysoncubeproject:ray_receiver_controller");
        String id = helper.absolutePos(RECEIVER).toShortString();
        entity(helper, RECEIVER, RayReceiverBlockEntity.class).setDysonSphereId(id);
        DysonSphereProgressSavedData.get(helper.getLevel()).getSpheres().put(id, new DysonSphereStructure(PANELS, PANELS));
        helper.runAfterDelay(5, () -> {
            CompatTests.assertAmount(helper, RECEIVER, PRODUCTION, PANELS * Config.POWER_PER_SAIL);
            helper.setBlock(RECEIVER.above(3), Blocks.STONE);
        });
        helper.runAfterDelay(30, () -> {
            CompatTests.assertAmount(helper, RECEIVER, PRODUCTION, 0);
            helper.succeed();
        });
    }
}
