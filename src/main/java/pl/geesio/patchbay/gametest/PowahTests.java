package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import owmii.powah.block.furnator.FurnatorTile;
import pl.geesio.patchbay.api.Metric;

import static pl.geesio.patchbay.gametest.TestKit.entity;

/** Rejestruje je PowahCompat. */
public final class PowahTests {
    private PowahTests() {}

    private static final BlockPos GENERATOR = new BlockPos(3, 1, 3);
    private static final Metric PRODUCTION = CompatTests.metric("powah_energy_production", "rate");
    private static final int FUEL_SLOT = 1;

    @ModTest
    public static void readsProduction(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, GENERATOR, "powah:furnator_starter");
        helper.runAfterDelay(2, () -> {
            CompatTests.assertAmount(helper, GENERATOR, PRODUCTION, 0);
            entity(helper, GENERATOR, FurnatorTile.class).setStackInSlot(FUEL_SLOT, new ItemStack(Items.COAL));
        });
        CompatTests.assertProduces(helper, GENERATOR, PRODUCTION, 10, 10);
    }
}
