//? if fabric {
/*package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import pl.geesio.patchbay.api.Metric;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.SimpleEnergyStorage;

/^* Energia na Fabric ma osobną bibliotekę, a sama gra nie ma bloku, który ją przechowuje. ^/
public final class FabricTests {
    private FabricTests() {}

    private static final BlockPos MACHINE = new BlockPos(3, 1, 3);
    private static final Metric ENERGY = CompatTests.metric("energy", "stored");

    static void init() {
        SimpleEnergyStorage battery = new SimpleEnergyStorage(10_000, 0, 0);
        battery.amount = 2_500;
        // tylko od góry, tak jak maszyny z zamkniętymi ściankami
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                side == net.minecraft.core.Direction.UP ? battery : null, Blocks.SPONGE);
        TestRegistry.add(FabricTests.class);
    }

    @ModTest
    public static void readsEnergy(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, MACHINE, "minecraft:sponge");
        CompatTests.assertAmount(helper, MACHINE, ENERGY, 2_500);
        helper.succeed();
    }
}
*///?}
