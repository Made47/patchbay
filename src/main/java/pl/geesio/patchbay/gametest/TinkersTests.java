package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
//? if >=26.1 {
/*import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
*///?} else if >=1.20.5 {
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
//?} else {
/*import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
*///?}
import pl.geesio.patchbay.api.Metric;
import slimeknights.tconstruct.smeltery.block.controller.ControllerBlock;
import slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.component.TankBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.SmelteryBlockEntity;

import static pl.geesio.patchbay.gametest.TestKit.entity;

/** Rejestruje je TinkersCompat. */
public final class TinkersTests {
    private TinkersTests() {}

    private static final Metric FLUIDS = CompatTests.metric("fluids", "total");
    private static final Metric LAVA = CompatTests.metric("fluids", "minecraft:lava");
    private static final BlockPos CENTER = new BlockPos(3, 2, 3);

    /** Najmniejszy piec: jeden pusty blok w środku. Dwa płyny wypełniają go w połowie, a po wybiciu ściany przestaje działać. */
    @ModTest(timeoutTicks = 400)
    public static void readsSmeltery(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-1, -1, -1), CENTER.offset(1, 0, 1))) {
            helper.setBlock(pos.immutable(), CompatTests.block("tconstruct:seared_bricks"));
        }
        helper.setBlock(CENTER, Blocks.AIR);
        helper.setBlock(CENTER.east(), CompatTests.block("tconstruct:seared_fuel_tank"));
        BlockPos controller = CENTER.north();
        BlockPos drain = CENTER.south();
        CompatTests.placeWithProbe(helper, controller, "tconstruct:smeltery_controller");
        CompatTests.placeWithProbe(helper, drain, "tconstruct:seared_drain");
        int[] capacity = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> CompatTests.assertAmount(helper, controller, state("structure"), 1))
                .thenExecute(() -> {
                    CompatTests.assertAmount(helper, controller, state("heating"), 0);
                    CompatTests.assertAmount(helper, controller, state("temperature"), 0);
                    CompatTests.assertFill(helper, controller, state("melting"), 0, 100);
                    var tank = entity(helper, controller, SmelteryBlockEntity.class).getTank();
                    capacity[0] = tank.getCapacity();
                    fill(helper, tank, Fluids.LAVA, capacity[0] / 4);
                    fill(helper, tank, Fluids.WATER, capacity[0] / 4);
                })
                .thenExecuteAfter(1, () -> {
                    for (BlockPos pos : new BlockPos[] {controller, drain}) {
                        CompatTests.assertFill(helper, pos, FLUIDS, capacity[0] / 4 * 2, capacity[0]);
                        CompatTests.assertFill(helper, pos, LAVA, capacity[0] / 4, capacity[0]);
                    }
                    CompatTests.assertAmount(helper, drain, state("structure"), 1);
                    fill(helper, entity(helper, CENTER.east(), TankBlockEntity.class).getTank(), Fluids.LAVA, 1000);
                    entity(helper, controller, SmelteryBlockEntity.class).getMeltingInventory()
                            .setStackInSlot(0, CompatTests.stack("minecraft:copper_block"));
                })
                .thenWaitUntil(() -> assertMelting(helper, controller))
                .thenExecute(() -> helper.setBlock(CENTER.west(), Blocks.AIR))
                .thenWaitUntil(() -> CompatTests.assertAmount(helper, controller, state("structure"), 0))
                .thenExecute(() -> {
                    CompatTests.assertAmount(helper, controller, state("heating"), 0);
                    CompatTests.assertUnavailable(helper, drain, state("structure"));
                })
                .thenSucceed();
    }

    @ModTest(timeoutTicks = 200)
    public static void readsMelter(GameTestHelper helper) {
        helper.setBlock(CENTER.below(), CompatTests.block("tconstruct:seared_fuel_tank"));
        CompatTests.placeWithProbe(helper, CENTER, "tconstruct:seared_melter");
        // stawianie testowe nie sprawdza sąsiadów, a gracz dostałby maszynę od razu połączoną ze zbiornikiem
        helper.setBlock(CENTER, helper.getBlockState(CENTER)
                .setValue(ControllerBlock.IN_STRUCTURE, true));
        fill(helper, entity(helper, CENTER.below(), TankBlockEntity.class).getTank(), Fluids.LAVA, 1000);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    CompatTests.assertUnavailable(helper, CENTER, state("structure"));
                    CompatTests.assertAmount(helper, CENTER, state("heating"), 0);
                    entity(helper, CENTER, MelterBlockEntity.class).getItemHandler()
                            .setStackInSlot(0, CompatTests.stack("minecraft:copper_block"));
                })
                .thenWaitUntil(() -> assertMelting(helper, CENTER))
                .thenSucceed();
    }

    /** Blok miedzi stygnie w basenie 150 ticków. */
    @ModTest(timeoutTicks = 300)
    public static void readsCasting(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, CENTER, "tconstruct:seared_basin");
        double[] before = new double[1];
        helper.runAfterDelay(2, () -> {
            CompatTests.assertFill(helper, CENTER, state("casting"), 0, 100);
            Fluid copper = BuiltInRegistries.FLUID.getOptional(ResourceLocation.tryParse("tconstruct:molten_copper")).orElseThrow();
            fill(helper, entity(helper, CENTER, CastingBlockEntity.class).getTank(), copper, 810);
        });
        helper.runAfterDelay(30, () -> before[0] = CompatTests.amount(helper, CENTER, state("casting")));
        helper.runAfterDelay(105, () -> {
            double progress = CompatTests.amount(helper, CENTER, state("casting"));
            helper.assertTrue(before[0] > 0 && Math.abs(progress - before[0] - 50) < 0.01,
                    "postęp po 75 z 150 ticków: z " + before[0] + " na " + progress);
        });
        helper.runAfterDelay(200, () -> {
            CompatTests.assertAmount(helper, CENTER, state("casting"), 0);
            helper.succeed();
        });
    }

    private static void assertMelting(GameTestHelper helper, BlockPos machine) {
        CompatTests.assertAmount(helper, machine, state("heating"), 1);
        CompatTests.assertAmount(helper, machine, state("temperature"), 1000);
        double progress = CompatTests.amount(helper, machine, state("melting"));
        helper.assertTrue(progress > 20 && progress < 100, "postęp topienia: " + progress);
    }

    private static Metric state(String key) {
        return CompatTests.metric("smeltery", key);
    }

    private static void fill(GameTestHelper helper, /*? if >=26.1 {*//*ResourceHandler<FluidResource>*//*?} else {*/IFluidHandler/*?}*/ tank,
                             Fluid fluid, int amount) {
        //? if >=26.1 {
        /*int filled;
        try (Transaction transaction = Transaction.openRoot()) {
            filled = tank.insert(FluidResource.of(fluid), amount, transaction);
            transaction.commit();
        }
        *///?} else
        int filled = tank.fill(new FluidStack(fluid, amount), IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(filled == amount, "zbiornik przyjął " + filled + " z " + amount + " mB");
    }
}
