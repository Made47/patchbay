package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import owmii.powah.block.furnator.FurnatorTile;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;

import static pl.geesio.patchbay.gametest.TestKit.entity;

/** Rejestruje je PowahCompat. */
public final class PowahTests {
    private PowahTests() {}

    private static final BlockPos GENERATOR = new BlockPos(3, 1, 3);
    private static final Metric PRODUCTION = CompatTests.metric("powah_energy_production", "rate");
    private static final Metric STORED = CompatTests.metric("energy", "stored");
    private static final int FUEL_SLOT = 1;

    /** Podana produkcja ma się zgadzać z tym, ile energii naprawdę przybywa w generatorze bez odbiorników. */
    @ModTest
    public static void readsProduction(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, GENERATOR, "powah:furnator_starter");
        double[] before = new double[1];
        helper.runAfterDelay(2, () -> {
            CompatTests.assertAmount(helper, GENERATOR, PRODUCTION, 0);
            entity(helper, GENERATOR, FurnatorTile.class).setStackInSlot(FUEL_SLOT, new ItemStack(Items.COAL));
        });
        helper.runAfterDelay(10, () -> before[0] = amount(helper, STORED));
        helper.runAfterDelay(20, () -> {
            double production = amount(helper, PRODUCTION);
            helper.assertTrue(production > 0, "generator pracuje, a produkcja to " + production);
            CompatTests.assertAmount(helper, GENERATOR, STORED, before[0] + 10 * production);
            helper.succeed();
        });
    }

    private static double amount(GameTestHelper helper, Metric metric) {
        Reading reading = CompatTests.read(helper, GENERATOR, metric);
        helper.assertTrue(reading instanceof Reading.Value, metric + ": " + reading);
        return ((Reading.Value) reading).amount();
    }
}
