package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.device.MonitorBlockEntity;
import pl.geesio.patchbay.device.MonitorContent;
import pl.geesio.patchbay.device.MonitorMenu;
import pl.geesio.patchbay.link.Links;
import pl.geesio.patchbay.probe.ItemAdapter;
import pl.geesio.patchbay.probe.Source;
import pl.geesio.patchbay.registry.ModBlocks;
import pl.geesio.patchbay.rule.Rule;
import pl.geesio.patchbay.rule.Rule.Comparison;
import pl.geesio.patchbay.rule.Rule.Unit;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Testy treści monitora i wyboru wartości. */
@GameTestHolder(Patchbay.MODID)
@PrefixGameTestTemplate(false)
public final class MonitorTests {
    private MonitorTests() {}

    private static final BlockPos CABINET = new BlockPos(1, 2, 1);
    private static final BlockPos CHEST = new BlockPos(3, 2, 3);
    private static final BlockPos PROBE = CHEST.above();
    private static final BlockPos RELAY = new BlockPos(5, 3, 3);
    private static final BlockPos MONITOR = CABINET.above();

    @GameTest(template = "empty")
    public static void showsRuleValuesByDefault(GameTestHelper helper) {
        CabinetBlockEntity cabinet = build(helper);
        cabinet.evaluate(helper.getLevel());
        helper.assertValueEqual(content(helper), new MonitorContent(
                List.of(line("minecraft:iron_ingot", 5, true)), 0), "treść z reguł");

        // bez sondy: ostatnia reguła nie ma danych
        Links.toggle(helper.getLevel(), helper.absolutePos(CABINET), helper.absolutePos(PROBE));
        cabinet.evaluate(helper.getLevel());
        helper.assertValueEqual(content(helper).errors(), 1, "liczba reguł bez danych");
        helper.assertTrue(content(helper).lines().getFirst().amount().isEmpty(), "wartość bez sondy");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void showsChosenValues(GameTestHelper helper) {
        CabinetBlockEntity cabinet = build(helper);
        MonitorMenu menu = new MonitorMenu(1, player(helper).getInventory(), monitor(helper), helper.absolutePos(MONITOR), cabinet);
        List<Source> chosen = List.of(source(helper, "minecraft:diamond"), source(helper, "minecraft:iron_ingot"));
        helper.assertTrue(menu.saveSources(chosen), "wybór został odrzucony");
        helper.assertValueEqual(content(helper).lines(),
                List.of(line("minecraft:diamond", 0, false), line("minecraft:iron_ingot", 5, true)), "wybrane wartości");

        helper.assertFalse(menu.saveSources(Collections.nCopies(MonitorBlockEntity.MAX_LINES + 1, chosen.getFirst())),
                "przyjęto za dużo wartości");
        Links.toggle(helper.getLevel(), helper.absolutePos(CABINET), helper.absolutePos(MONITOR));
        helper.assertFalse(menu.saveSources(List.of()), "odłączony monitor przyjął zmianę");
        helper.assertValueEqual(content(helper), MonitorContent.EMPTY, "treść po odłączeniu");
        helper.assertValueEqual(monitor(helper).getSources(), chosen, "wybór powinien przetrwać odłączenie");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void contentReachesClient(GameTestHelper helper) {
        CabinetBlockEntity cabinet = build(helper);
        monitor(helper).setSources(List.of(source(helper, "minecraft:iron_ingot")));
        cabinet.evaluate(helper.getLevel());
        var registries = helper.getLevel().registryAccess();
        MonitorBlockEntity server = monitor(helper);
        var client = new MonitorBlockEntity(server.getBlockPos(), server.getBlockState());
        client.handleUpdateTag(server.getUpdateTag(registries), registries);
        helper.assertValueEqual(client.getContent(), server.getContent(), "treść na kliencie");
        helper.assertValueEqual(client.getSources(), server.getSources(), "wybór na kliencie");
        helper.assertValueEqual(client.getCabinet(), server.getCabinet(), "szafa na kliencie");
        helper.succeed();
    }

    // ---------- pomocnicze ----------

    /** Skrzynia z 5 żelaza, spełniona reguła „żelazo < 10” i monitor na szafie. */
    private static CabinetBlockEntity build(GameTestHelper helper) {
        helper.setBlock(CABINET, ModBlocks.CABINET.get());
        helper.setBlock(CHEST, Blocks.CHEST);
        helper.setBlock(RELAY.below(), Blocks.REDSTONE_LAMP);
        ChestBlockEntity chest = helper.getBlockEntity(CHEST);
        chest.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        device(helper, PROBE, ModBlocks.PROBE.get());
        device(helper, RELAY, ModBlocks.RELAY.get());
        device(helper, MONITOR, ModBlocks.MONITOR.get());
        CabinetBlockEntity cabinet = helper.getBlockEntity(CABINET);
        Source iron = source(helper, "minecraft:iron_ingot");
        cabinet.setRules(List.of(new Rule(true, iron.probe(), iron.metric(), Comparison.LESS, Unit.AMOUNT,
                10, 10, helper.absolutePos(RELAY), true)));
        return cabinet;
    }

    private static void device(GameTestHelper helper, BlockPos pos, Block block) {
        helper.setBlock(pos, block.defaultBlockState().setValue(DeviceBlock.FACING, Direction.UP));
        Links.toggle(helper.getLevel(), helper.absolutePos(CABINET), helper.absolutePos(pos));
    }

    private static Source source(GameTestHelper helper, String item) {
        return new Source(helper.absolutePos(PROBE), ItemAdapter.INSTANCE.metric(item));
    }

    private static MonitorContent.Line line(String item, double amount, boolean active) {
        return new MonitorContent.Line(ItemAdapter.INSTANCE.metric(item), Blocks.CHEST, Optional.of(amount), 27 * 64, active);
    }

    private static MonitorBlockEntity monitor(GameTestHelper helper) {
        return helper.getBlockEntity(MONITOR);
    }

    private static MonitorContent content(GameTestHelper helper) {
        return monitor(helper).getContent();
    }

    private static Player player(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absolutePos(MONITOR).above().getBottomCenter());
        return player;
    }
}
