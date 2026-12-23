package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import pl.geesio.patchbay.api.Metric;

/** Rejestruje je GeneratorGaloreCompat. */
public final class GeneratorGaloreTests {
    private GeneratorGaloreTests() {}

    private static final BlockPos GENERATOR = new BlockPos(3, 1, 3);
    private static final Metric PRODUCTION = CompatTests.metric("generatorgalore_energy_production", "rate");

    @ModTest
    public static void idleGeneratorProducesNothing(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, GENERATOR, "generatorgalore:iron_generator");
        helper.runAfterDelay(10, () -> {
            CompatTests.assertAmount(helper, GENERATOR, PRODUCTION, 0);
            helper.succeed();
        });
    }

    @ModTest
    public static void readsProduction(GameTestHelper helper) {
        CompatTests.placeWithCoal(helper, GENERATOR, "generatorgalore:iron_generator");
        CompatTests.assertProduces(helper, GENERATOR, PRODUCTION, 30, 40);
    }
}
