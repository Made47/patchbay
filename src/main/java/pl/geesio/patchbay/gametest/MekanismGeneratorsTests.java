package pl.geesio.patchbay.gametest;

import mekanism.generators.common.tile.TileEntityBioGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
//? if >=1.20.5
import net.neoforged.neoforge.fluids.FluidStack;
//? if <1.20.5
/*import net.minecraftforge.fluids.FluidStack;*/
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.probe.Probes;

import static pl.geesio.patchbay.gametest.TestKit.entity;

/** Rejestruje je MekanismGeneratorsCompat. */
public final class MekanismGeneratorsTests {
    private MekanismGeneratorsTests() {}

    private static final BlockPos GENERATOR = new BlockPos(3, 1, 3);
    private static final Metric PRODUCTION = CompatTests.metric("energy_production", "rate");

    /** Biogenerator spala 1 mB na tick i daje 350 J, czyli 140 FE; po wypaleniu paliwa ma być zero. */
    @ModTest
    public static void readsProduction(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, GENERATOR, "mekanismgenerators:bio_generator");
        helper.runAfterDelay(2, () -> {
            CompatTests.assertAmount(helper, GENERATOR, PRODUCTION, 0);
            helper.assertTrue(Probes.metrics(helper.getLevel(), helper.absolutePos(GENERATOR.above())).contains(PRODUCTION),
                    "produkcji nie ma na liście");
            var fuel = BuiltInRegistries.FLUID.get(ResourceLocation.tryParse("mekanismgenerators:bioethanol"));
            entity(helper, GENERATOR, TileEntityBioGenerator.class).bioFuelTank.setStack(new FluidStack(fuel, 20));
        });
        helper.runAfterDelay(12, () -> CompatTests.assertAmount(helper, GENERATOR, PRODUCTION, 140));
        helper.runAfterDelay(40, () -> {
            CompatTests.assertAmount(helper, GENERATOR, PRODUCTION, 0);
            helper.succeed();
        });
    }
}
