package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import pl.geesio.patchbay.api.Metric;

/** Rejestruje je IndustrialForegoingCompat. */
public final class IndustrialForegoingTests {
    private IndustrialForegoingTests() {}

    private static final BlockPos GENERATOR = new BlockPos(3, 1, 3);
    private static final Metric PRODUCTION = CompatTests.metric("industrialforegoing_energy_production", "rate");

    @ModTest
    public static void idleGeneratorProducesNothing(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, GENERATOR, "industrialforegoing:pitiful_generator");
        helper.runAfterDelay(10, () -> {
            CompatTests.assertAmount(helper, GENERATOR, PRODUCTION, 0);
            helper.succeed();
        });
    }

    @ModTest
    public static void readsProduction(GameTestHelper helper) {
        CompatTests.placeWithCoal(helper, GENERATOR, "industrialforegoing:pitiful_generator");
        CompatTests.assertProduces(helper, GENERATOR, PRODUCTION, 30, 40);
    }

    /** Ten generator przestaje działać, gdy ktoś zawoła jego getProgressBar(), więc sonda czyta go tu w trakcie pracy. */
    @ModTest
    public static void probeDoesNotStopMycelialGenerator(GameTestHelper helper) {
        CompatTests.placeWithCoal(helper, GENERATOR, "industrialforegoing:mycelial_furnace");
        helper.runAfterDelay(25, () -> CompatTests.amount(helper, GENERATOR, PRODUCTION));
        CompatTests.assertProduces(helper, GENERATOR, PRODUCTION, 30, 40);
    }
}
