package pl.geesio.patchbay.gametest;

import com.refinedmods.refinedstorage.api.network.INetwork;
import com.refinedmods.refinedstorage.api.util.Action;
import com.refinedmods.refinedstorage.capability.NetworkNodeProxyCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.probe.Probes;

import java.util.concurrent.atomic.AtomicBoolean;

/** Rejestruje je RefinedStorage1Compat. */
public final class RefinedStorage1Tests {
    private RefinedStorage1Tests() {}

    private static final BlockPos STORAGE = new BlockPos(3, 1, 3);
    private static final BlockPos CONTROLLER = STORAGE.east();
    private static final BlockPos CABLE = STORAGE.west();
    private static final BlockPos FLUID_STORAGE = STORAGE.south();
    private static final Metric IRON = CompatTests.metric("refinedstorage", "item:minecraft:iron_ingot");
    private static final Metric WATER = CompatTests.metric("refinedstorage", "fluid:minecraft:water");
    private static final Metric ITEM_DISKS = CompatTests.metric("refinedstorage", "disks:item");
    private static final Metric FLUID_DISKS = CompatTests.metric("refinedstorage", "disks:fluid");
    private static final Metric ENERGY = CompatTests.metric("refinedstorage", "energy");

    @ModTest(timeoutTicks = 300)
    public static void readsNetworkUntilPowerIsLost(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, STORAGE, "refinedstorage:1k_storage_block");
        helper.setBlock(FLUID_STORAGE, CompatTests.block("refinedstorage:64k_fluid_storage_block"));
        CompatTests.placeWithProbe(helper, CABLE, "refinedstorage:cable");
        CompatTests.placeWithProbe(helper, CONTROLLER, "refinedstorage:creative_controller");

        AtomicBoolean sawZero = new AtomicBoolean();
        helper.startSequence().thenWaitUntil(() -> {
            CompatTests.assertAmount(helper, STORAGE, IRON, 0);
            CompatTests.assertFill(helper, STORAGE, ITEM_DISKS, 0, 1000);
            CompatTests.assertFill(helper, STORAGE, FLUID_DISKS, 0, 64000);
        }).thenExecute(() -> {
            ItemStack rest = network(helper).insertItem(new ItemStack(Items.IRON_INGOT), 100, Action.PERFORM);
            helper.assertTrue(rest.isEmpty(), "nieprzyjęte żelazo: " + rest);
            FluidStack water = network(helper).insertFluid(new FluidStack(Fluids.WATER, 2000), 2000, Action.PERFORM);
            helper.assertTrue(water.isEmpty(), "nieprzyjęta woda: " + water.getAmount());
        }).thenIdle(5).thenExecute(() -> {
            // każdy blok tej samej sieci pokazuje to samo
            for (BlockPos machine : new BlockPos[]{STORAGE, CABLE, CONTROLLER}) {
                CompatTests.assertAmount(helper, machine, IRON, 100);
                CompatTests.assertAmount(helper, machine, WATER, 2000);
                CompatTests.assertFill(helper, machine, ITEM_DISKS, 100, 1000);
                CompatTests.assertFill(helper, machine, FLUID_DISKS, 2000, 64000);
            }
            helper.assertTrue(CompatTests.read(helper, STORAGE, ENERGY) instanceof Reading.Value value && value.amount() > 0,
                    "energia sieci");
            helper.assertTrue(Probes.metrics(helper.getLevel(), helper.absolutePos(STORAGE.above())).contains(IRON),
                    "żelaza nie ma na liście");
            helper.setBlock(CONTROLLER, Blocks.AIR);
        }).thenWaitUntil(() -> {
            for (BlockPos machine : new BlockPos[]{STORAGE, CABLE}) {
                helper.assertTrue(CompatTests.read(helper, machine, IRON) instanceof Reading.Unavailable,
                        "RS bez prądu nadal podaje żelazo: " + helper.getBlockState(machine));
                CompatTests.assertUnavailable(helper, machine, ITEM_DISKS);
            }
            helper.setBlock(CONTROLLER, CompatTests.block("refinedstorage:creative_controller"));
        }).thenWaitUntil(() -> {
            // po powrocie prądu od razu właściwa ilość, bez chwilowego zera
            Reading reading = CompatTests.read(helper, CABLE, IRON);
            sawZero.compareAndSet(false, reading instanceof Reading.Value value && value.amount() == 0);
            CompatTests.assertAmount(helper, CABLE, IRON, 100);
        }).thenExecute(() -> helper.assertFalse(sawZero.get(), "chwilowe zero po powrocie prądu")).thenSucceed();
    }

    private static INetwork network(GameTestHelper helper) {
        return helper.getLevel().getBlockEntity(helper.absolutePos(CONTROLLER))
                .getCapability(NetworkNodeProxyCapability.NETWORK_NODE_PROXY_CAPABILITY, Direction.UP).resolve().orElseThrow()
                .getNode().getNetwork();
    }
}
