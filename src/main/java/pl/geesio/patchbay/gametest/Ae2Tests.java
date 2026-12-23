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
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.probe.Probes;

/** Rejestruje je Ae2Compat. */
@PrefixGameTestTemplate(false)
public final class Ae2Tests {
    private Ae2Tests() {}

    private static final BlockPos DRIVE = new BlockPos(3, 1, 3);
    private static final BlockPos CELL = DRIVE.east();
    private static final Metric IRON = CompatTests.metric("ae2", "item:minecraft:iron_ingot");
    private static final Metric WATER = CompatTests.metric("ae2", "fluid:minecraft:water");
    private static final Metric ENERGY = CompatTests.metric("ae2", "energy");

    @GameTest(template = "empty", templateNamespace = Patchbay.MODID, timeoutTicks = 300)
    public static void readsNetworkUntilPowerIsLost(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, DRIVE, "ae2:drive");
        helper.setBlock(CELL, CompatTests.block("ae2:creative_energy_cell"));
        DriveBlockEntity drive = helper.getBlockEntity(DRIVE);
        drive.getInternalInventory().addItems(cell("item_storage_cell_1k"));
        drive.getInternalInventory().addItems(cell("fluid_storage_cell_1k"));

        helper.startSequence().thenWaitUntil(() -> CompatTests.assertAmount(helper, DRIVE, IRON, 0)).thenExecute(() -> {
            IGrid grid = GridHelper.getNodeHost(helper.getLevel(), helper.absolutePos(DRIVE)).getGridNode(Direction.UP).getGrid();
            ItemStack named = new ItemStack(Items.IRON_INGOT);
            named.set(DataComponents.CUSTOM_NAME, Component.literal("x"));
            insert(helper, grid, AEItemKey.of(Items.IRON_INGOT), 100);
            insert(helper, grid, AEItemKey.of(named), 7);
            insert(helper, grid, AEFluidKey.of(Fluids.WATER), 2500);
        }).thenIdle(5).thenExecute(() -> {
            CompatTests.assertAmount(helper, DRIVE, IRON, 107);
            CompatTests.assertAmount(helper, DRIVE, WATER, 2500);
            helper.assertTrue(CompatTests.read(helper, DRIVE, ENERGY) instanceof Reading.Value value && value.amount() > 0,
                    "energia sieci");
            var metrics = Probes.metrics(helper.getLevel(), helper.absolutePos(DRIVE.above()));
            helper.assertTrue(metrics.contains(IRON) && metrics.contains(WATER), "lista wartości: " + metrics);
            helper.setBlock(CELL, Blocks.AIR);
        }).thenWaitUntil(() -> helper.assertTrue(
                CompatTests.read(helper, DRIVE, IRON) instanceof Reading.Unavailable, "AE2 bez prądu nadal podaje żelazo")
        ).thenSucceed();
    }

    private static ItemStack cell(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("ae2", name)));
    }

    private static void insert(GameTestHelper helper, IGrid grid, AEKey key, long amount) {
        long inserted = grid.getStorageService().getInventory().insert(key, amount, Actionable.MODULATE, IActionSource.empty());
        helper.assertValueEqual(inserted, amount, "przyjęta ilość " + key);
    }
}
