package pl.geesio.patchbay.gametest;

import appeng.api.config.Actionable;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.blockentity.storage.DriveBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
//? if >=1.20.5
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.probe.Probes;

import java.util.List;

import static pl.geesio.patchbay.gametest.TestKit.entity;
import static pl.geesio.patchbay.gametest.TestKit.equal;

/** Rejestruje je Ae2Compat. */
public final class Ae2Tests {
    private Ae2Tests() {}

    private static final BlockPos DRIVE = new BlockPos(3, 1, 3);
    private static final BlockPos CELL = DRIVE.east();
    private static final Metric IRON = CompatTests.metric("ae2", "item:minecraft:iron_ingot");
    private static final Metric WATER = CompatTests.metric("ae2", "fluid:minecraft:water");
    private static final Metric ITEM_DISKS = CompatTests.metric("ae2", "disks:item");
    private static final Metric FLUID_DISKS = CompatTests.metric("ae2", "disks:fluid");
    private static final Metric ENERGY = CompatTests.metric("ae2", "energy");

    @ModTest(timeoutTicks = 300)
    public static void readsNetworkUntilPowerIsLost(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, DRIVE, "ae2:drive");
        helper.setBlock(CELL, CompatTests.block("ae2:creative_energy_cell"));
        DriveBlockEntity drive = entity(helper, DRIVE, DriveBlockEntity.class);
        drive.getInternalInventory().addItems(cell("item_storage_cell_1k"));
        drive.getInternalInventory().addItems(cell("fluid_storage_cell_1k"));

        helper.startSequence().thenWaitUntil(() -> CompatTests.assertAmount(helper, DRIVE, IRON, 0)).thenExecute(() -> {
            IGrid grid = GridHelper.getNodeHost(helper.getLevel(), helper.absolutePos(DRIVE)).getGridNode(Direction.UP).getGrid();
            ItemStack named = new ItemStack(Items.IRON_INGOT);
            //? if >=1.20.5
            named.set(DataComponents.CUSTOM_NAME, Component.literal("x"));
            //? if <1.20.5
            /*named.setHoverName(Component.literal("x"));*/
            insert(helper, grid, AEItemKey.of(Items.IRON_INGOT), 100);
            insert(helper, grid, AEItemKey.of(named), 7);
            insert(helper, grid, AEFluidKey.of(Fluids.WATER), AEFluidKey.AMOUNT_BUCKET * 5L / 2);
        }).thenIdle(5).thenExecute(() -> {
            CompatTests.assertAmount(helper, DRIVE, IRON, 107);
            CompatTests.assertAmount(helper, DRIVE, WATER, 2500);
            // każdy rodzaj zajmuje 8 bajtów, do tego bajt na 8 przedmiotów albo 8 wiader
            CompatTests.assertFill(helper, DRIVE, ITEM_DISKS, 2 * 8 + 14, 1024);
            CompatTests.assertFill(helper, DRIVE, FLUID_DISKS, 8 + 1, 1024);
            helper.assertTrue(CompatTests.read(helper, DRIVE, ENERGY) instanceof Reading.Value value && value.amount() > 0,
                    "energia sieci");
            var metrics = Probes.metrics(helper.getLevel(), helper.absolutePos(DRIVE.above()));
            helper.assertTrue(metrics.containsAll(List.of(IRON, WATER, ITEM_DISKS, FLUID_DISKS)), "lista wartości: " + metrics);
            drive.getInternalInventory().setItemDirect(1, ItemStack.EMPTY);
        }).thenWaitUntil(() -> CompatTests.assertUnavailable(helper, DRIVE, FLUID_DISKS)).thenExecute(() -> {
            CompatTests.assertFill(helper, DRIVE, ITEM_DISKS, 2 * 8 + 14, 1024);
            helper.setBlock(CELL, Blocks.AIR);
        }).thenWaitUntil(() -> {
            CompatTests.assertUnavailable(helper, DRIVE, IRON);
            CompatTests.assertUnavailable(helper, DRIVE, ITEM_DISKS);
        }).thenSucceed();
    }

    private static ItemStack cell(String name) {
        return CompatTests.stack("ae2:" + name);
    }

    private static void insert(GameTestHelper helper, IGrid grid, AEKey key, long amount) {
        long inserted = grid.getStorageService().getInventory().insert(key, amount, Actionable.MODULATE, IActionSource.empty());
        equal(helper, inserted, amount, "przyjęta ilość " + key);
    }
}
