package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.link.Links;
import pl.geesio.patchbay.registry.ModBlocks;
import pl.geesio.patchbay.rule.Rule;
import pl.geesio.patchbay.rule.Rule.Comparison;
import pl.geesio.patchbay.rule.Rule.Unit;

import java.util.List;

import static pl.geesio.patchbay.gametest.TestKit.entity;
import static pl.geesio.patchbay.gametest.TestKit.equal;

/** Testy skryptów z src/test/kubejs, które Gradle kopiuje do katalogu testów. */
public final class KubeJSTests {
    private KubeJSTests() {}

    private static final BlockPos COMPOSTER = new BlockPos(3, 1, 3);
    private static final BlockPos RELAY = new BlockPos(5, 2, 3);
    private static final BlockPos CABINET = new BlockPos(1, 1, 1);
    private static final Metric LEVEL = new Metric(ResourceLocation.tryParse("kubejs:composter"), "level");

    @ModTest
    public static void scriptAdapterAndRuleEvent(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, COMPOSTER, "minecraft:composter");
        helper.setBlock(RELAY.below(), Blocks.REDSTONE_LAMP);
        helper.setBlock(RELAY, ModBlocks.RELAY.get().defaultBlockState().setValue(DeviceBlock.FACING, Direction.UP));
        helper.setBlock(CABINET, ModBlocks.CABINET.get());
        for (BlockPos device : List.of(COMPOSTER.above(), RELAY)) {
            Links.toggle(helper.getLevel(), helper.absolutePos(CABINET), helper.absolutePos(device));
        }
        CabinetBlockEntity cabinet = entity(helper, CABINET, CabinetBlockEntity.class);
        cabinet.setRules(List.of(new Rule(true, helper.absolutePos(COMPOSTER.above()), LEVEL, Comparison.GREATER,
                Unit.PERCENT, 50, 50, helper.absolutePos(RELAY), true)));

        cabinet.evaluate(helper.getLevel());
        helper.assertBlockNotPresent(Blocks.GOLD_BLOCK, CABINET.above());

        helper.setBlock(COMPOSTER, Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 6));
        equal(helper, CompatTests.read(helper, COMPOSTER, LEVEL), new Reading.Value(6, 8), "odczyt skryptu");
        cabinet.evaluate(helper.getLevel());
        // skrypt stawia złoto, gdy reguła 1 przejdzie z idle do active przy 75%, a Patchbay.read zwróci 6
        helper.assertBlockPresent(Blocks.GOLD_BLOCK, CABINET.above());
        helper.succeed();
    }
}
