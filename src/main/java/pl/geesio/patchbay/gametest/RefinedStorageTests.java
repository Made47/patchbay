package pl.geesio.patchbay.gametest;

import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
//? if neoforge
import com.refinedmods.refinedstorage.neoforge.api.RefinedStorageNeoForgeApi;
//? if fabric
/*import com.refinedmods.refinedstorage.fabric.api.RefinedStorageFabricApi;*/
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.probe.Probes;

import java.util.concurrent.atomic.AtomicBoolean;

import static pl.geesio.patchbay.gametest.TestKit.equal;

/** Rejestruje je RefinedStorageCompat. */
public final class RefinedStorageTests {
    private RefinedStorageTests() {}

    private static final BlockPos STORAGE = new BlockPos(3, 1, 3);
    private static final BlockPos CONTROLLER = STORAGE.east();
    private static final BlockPos CABLE = STORAGE.west();
    private static final Metric IRON = CompatTests.metric("refinedstorage", "item:minecraft:iron_ingot");
    private static final Metric ENERGY = CompatTests.metric("refinedstorage", "energy");

    @ModTest(timeoutTicks = 300)
    public static void readsNetworkUntilPowerIsLost(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, STORAGE, "refinedstorage:1k_storage_block");
        CompatTests.placeWithProbe(helper, CABLE, "refinedstorage:cable");
        CompatTests.placeWithProbe(helper, CONTROLLER, "refinedstorage:creative_controller");

        AtomicBoolean sawZero = new AtomicBoolean();
        helper.startSequence().thenWaitUntil(() -> CompatTests.assertAmount(helper, STORAGE, IRON, 0)).thenExecute(() -> {
            long inserted = network(helper).getComponent(StorageNetworkComponent.class)
                    .insert(new ItemResource(Items.IRON_INGOT), 100, Action.EXECUTE, Actor.EMPTY);
            equal(helper, inserted, 100L, "przyjęte żelazo");
        }).thenIdle(5).thenExecute(() -> {
            // każdy blok tej samej sieci pokazuje to samo
            for (BlockPos machine : new BlockPos[]{STORAGE, CABLE, CONTROLLER}) {
                CompatTests.assertAmount(helper, machine, IRON, 100);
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
            }
            helper.setBlock(CONTROLLER, CompatTests.block("refinedstorage:creative_controller"));
        }).thenWaitUntil(() -> {
            // po powrocie prądu od razu właściwa ilość, bez chwilowego zera
            Reading reading = CompatTests.read(helper, CABLE, IRON);
            sawZero.compareAndSet(false, reading instanceof Reading.Value value && value.amount() == 0);
            CompatTests.assertAmount(helper, CABLE, IRON, 100);
        }).thenExecute(() -> helper.assertFalse(sawZero.get(), "chwilowe zero po powrocie prądu")).thenSucceed();
    }

    private static Network network(GameTestHelper helper) {
        //? if neoforge {
        var provider = helper.getLevel().getCapability(
                RefinedStorageNeoForgeApi.INSTANCE.getNetworkNodeContainerProviderCapability(),
                helper.absolutePos(STORAGE), Direction.UP);
        //?}
        //? if fabric {
        /*var provider = RefinedStorageFabricApi.INSTANCE.getNetworkNodeContainerProviderLookup()
                .find(helper.getLevel(), helper.absolutePos(STORAGE), Direction.UP);
        *///?}
        return provider.getContainers().iterator().next().getNode().getNetwork();
    }
}
