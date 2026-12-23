package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.probe.Probes;
import pl.geesio.patchbay.registry.ModBlocks;

/** Pomocnicze metody testów z innymi modami. Testy uruchamia {@code ./gradlew runGameTestServer -Pwith=...}. */
final class CompatTests {
    private CompatTests() {}

    static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(id)).orElseThrow());
    }

    static BlockState block(String id) {
        Block block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.tryParse(id)).orElse(Blocks.AIR);
        if (block == Blocks.AIR) {
            throw new IllegalStateException("Nie ma bloku " + id);
        }
        return block.defaultBlockState();
    }

    /** Stawia maszynę z sondą na górze. */
    static void placeWithProbe(GameTestHelper helper, BlockPos machine, String id) {
        helper.setBlock(machine, block(id));
        helper.setBlock(machine.above(), ModBlocks.PROBE.get().defaultBlockState()
                .setValue(DeviceBlock.FACING, Direction.UP));
    }

    static Metric metric(String adapter, String key) {
        return new Metric(Patchbay.id(adapter), key);
    }

    static Reading read(GameTestHelper helper, BlockPos machine, Metric metric) {
        return Probes.read(helper.getLevel(), helper.absolutePos(machine.above()), metric);
    }

    static void assertAmount(GameTestHelper helper, BlockPos machine, Metric metric, double expected) {
        Reading reading = read(helper, machine, metric);
        helper.assertTrue(reading instanceof Reading.Value value && Math.abs(value.amount() - expected) < 0.01,
                metric + ": oczekiwano " + expected + ", jest " + reading);
    }
}
