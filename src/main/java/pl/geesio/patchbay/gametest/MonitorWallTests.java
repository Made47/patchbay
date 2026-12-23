package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.device.MonitorBlock;
import pl.geesio.patchbay.device.MonitorBlockEntity;
import pl.geesio.patchbay.device.MonitorMenu;
import pl.geesio.patchbay.device.MonitorWall;
import pl.geesio.patchbay.device.ScreenPart;
import pl.geesio.patchbay.link.Links;
import pl.geesio.patchbay.probe.ItemAdapter;
import pl.geesio.patchbay.probe.Source;
import pl.geesio.patchbay.registry.ModBlocks;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

/** Testy łączenia monitorów. Ściana patrzy na północ, więc lewa strona ekranu ma większe x. */
@GameTestHolder(Patchbay.MODID)
@PrefixGameTestTemplate(false)
public final class MonitorWallTests {
    private MonitorWallTests() {}

    private static final BlockPos CORNER = new BlockPos(5, 4, 3);
    private static final BlockPos CABINET = new BlockPos(1, 2, 1);
    private static final BlockPos OTHER_CABINET = new BlockPos(5, 2, 1);

    /** Kolejność stawiania nie ma znaczenia, a niepełny prostokąt się nie łączy. */
    @GameTest(template = "empty")
    public static void joinsIntoRectangle(GameTestHelper helper) {
        place(helper, 0, 0);
        place(helper, 1, 1);
        assertScreen(helper, 0, 0, ScreenPart.SINGLE);
        assertScreen(helper, 1, 1, ScreenPart.SINGLE);
        place(helper, 0, 1);
        place(helper, 1, 0);
        for (int column = 0; column < 2; column++) {
            for (int row = 0; row < 2; row++) {
                assertScreen(helper, column, row, new ScreenPart(column, row, 2, 2));
            }
        }
        var corner = helper.getBlockState(cell(0, 0));
        helper.assertTrue(corner.getValue(MonitorBlock.RIGHT) && corner.getValue(MonitorBlock.BOTTOM)
                && !corner.getValue(MonitorBlock.LEFT) && !corner.getValue(MonitorBlock.TOP), "ramka rogu: " + corner);
        helper.assertValueEqual(monitor(helper, 0, 0).getCapacity(), 16, "pojemność ekranu 2x2");

        var registries = helper.getLevel().registryAccess();
        MonitorBlockEntity saved = monitor(helper, 1, 1);
        var copy = new MonitorBlockEntity(saved.getBlockPos(), saved.getBlockState());
        copy.loadWithComponents(saved.saveWithoutMetadata(registries), registries);
        helper.assertValueEqual(copy.getScreen(), saved.getScreen(), "miejsce po wczytaniu");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void screenIsOneDevice(GameTestHelper helper) {
        CabinetBlockEntity cabinet = cabinet(helper, CABINET);
        place(helper, 1, 0);
        place(helper, 1, 1);
        toggle(helper, CABINET, 1, 1); // dolny monitor prowadzi do rogu
        MonitorBlockEntity old = monitor(helper, 1, 0);
        List<Source> sources = sources(6);
        old.setSources(sources);
        place(helper, 0, 0);
        place(helper, 0, 1);

        MonitorBlockEntity corner = monitor(helper, 0, 0);
        helper.assertValueEqual(cabinet.getDevices(), Set.of(corner.getBlockPos()), "urządzenia szafy");
        helper.assertValueEqual(corner.getSources(), sources, "wartości przeniesione do rogu");
        helper.assertTrue(old.getCabinet() == null && old.getSources().isEmpty(), "dawny róg nadal ma szafę lub wartości");
        cabinet.evaluate(helper.getLevel());
        helper.assertValueEqual(corner.getContent().lines().size(), 6, "linie ekranu");

        // kliknięcie dowolnej części otwiera ten sam ekran, a odległość liczy się od klikniętej
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(cell(1, 1))).add(0, 0, -2));
        var menu = new MonitorMenu(1, player.getInventory(), corner, helper.absolutePos(cell(1, 1)), cabinet);
        helper.assertTrue(menu.saveSources(sources(3)), "zapis odrzucony");
        helper.assertValueEqual(corner.getSources().size(), 3, "zapisane wartości");

        toggle(helper, CABINET, 1, 1);
        helper.assertTrue(cabinet.getDevices().isEmpty(), "odłączenie przez inną część ekranu");
        helper.succeed();
    }

    /** Po rozbiciu rogu szafę i wszystkie wartości przejmuje największa część, a ponowne postawienie wszystko przywraca. */
    @GameTest(template = "empty")
    public static void breakingSplitsScreen(GameTestHelper helper) {
        CabinetBlockEntity cabinet = cabinet(helper, CABINET);
        for (int i = 0; i < 6; i++) {
            place(helper, i % 3, i / 3);
        }
        toggle(helper, CABINET, 2, 1);
        monitor(helper, 0, 0).setSources(sources(16));
        helper.setBlock(cell(0, 0), Blocks.AIR);

        assertScreen(helper, 0, 1, ScreenPart.SINGLE);
        assertScreen(helper, 2, 1, new ScreenPart(1, 1, 2, 2));
        MonitorBlockEntity heir = monitor(helper, 1, 0);
        helper.assertValueEqual(cabinet.getDevices(), Set.of(heir.getBlockPos()), "urządzenia po rozbiciu");
        helper.assertValueEqual(heir.getSources().size(), 16, "wartości po rozbiciu");
        helper.assertFalse(helper.getBlockState(cell(1, 0)).getValue(MonitorBlock.LEFT), "brak ramki po rozbiciu");

        place(helper, 0, 0);
        assertScreen(helper, 2, 1, new ScreenPart(2, 1, 3, 2));
        helper.assertValueEqual(cabinet.getDevices(), Set.of(monitor(helper, 0, 0).getBlockPos()), "urządzenia po naprawie");
        helper.assertValueEqual(monitor(helper, 0, 0).getSources().size(), 16, "wartości po naprawie");

        // ekran mniejszy niż liczba wartości pokazuje początek, ale niczego nie gubi
        for (int i = 1; i < 6; i++) {
            helper.setBlock(cell(i % 3, i / 3), Blocks.AIR);
        }
        cabinet.evaluate(helper.getLevel());
        helper.assertValueEqual(monitor(helper, 0, 0).getContent().lines().size(), 4, "linie małego ekranu");
        helper.assertValueEqual(monitor(helper, 0, 0).getSources().size(), 16, "wartości małego ekranu");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void keepsCabinetsApart(GameTestHelper helper) {
        CabinetBlockEntity first = cabinet(helper, CABINET);
        CabinetBlockEntity second = cabinet(helper, OTHER_CABINET);
        place(helper, 0, 0);
        place(helper, 2, 0);
        toggle(helper, CABINET, 0, 0);
        toggle(helper, OTHER_CABINET, 2, 0);
        place(helper, 1, 0); // może dołączyć tylko do jednego z nich
        helper.assertValueEqual(first.getDevices().size(), 1, "pierwsza szafa");
        helper.assertValueEqual(second.getDevices().size(), 1, "druga szafa");
        helper.assertValueEqual(monitor(helper, 1, 0).getScreen().width(), 2, "szerokość ekranu");
        helper.succeed();
    }

    /** Dwa ekrany obok siebie: pierwszy monitor drugiego ekranu gracz stawia ze wciśniętym Shift. */
    @GameTest(template = "empty")
    public static void sneakingStartsNewScreen(GameTestHelper helper) {
        for (int i = 0; i < 4; i++) {
            placeByHand(helper, i % 2, i / 2, false);
        }
        placeByHand(helper, 2, 0, true);
        placeByHand(helper, 3, 0, false);
        placeByHand(helper, 2, 1, false);
        placeByHand(helper, 3, 1, false);
        assertScreen(helper, 1, 1, new ScreenPart(1, 1, 2, 2));
        assertScreen(helper, 2, 0, new ScreenPart(0, 0, 2, 2));
        assertScreen(helper, 3, 1, new ScreenPart(1, 1, 2, 2));
        helper.succeed();
    }

    // ---------- pomocnicze ----------

    private static BlockPos cell(int column, int row) {
        return CORNER.offset(-column, -row, 0);
    }

    private static void place(GameTestHelper helper, int column, int row) {
        BlockPos pos = cell(column, row);
        helper.setBlock(pos.south(), Blocks.STONE);
        helper.setBlock(pos, ModBlocks.MONITOR.get().defaultBlockState().setValue(DeviceBlock.FACING, Direction.NORTH));
        MonitorWall.place(helper.getLevel(), helper.absolutePos(pos), false);
    }

    private static void placeByHand(GameTestHelper helper, int column, int row, boolean sneaking) {
        BlockPos wall = cell(column, row).south();
        helper.setBlock(wall, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(sneaking);
        ItemStack stack = new ItemStack(ModBlocks.MONITOR.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(wall);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(
                Vec3.atCenterOf(pos).add(0, 0, -0.5), Direction.NORTH, pos, false)));
        helper.assertBlockPresent(ModBlocks.MONITOR.get(), cell(column, row));
    }

    private static CabinetBlockEntity cabinet(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.CABINET.get());
        return helper.getBlockEntity(pos);
    }

    private static void toggle(GameTestHelper helper, BlockPos cabinet, int column, int row) {
        Links.toggle(helper.getLevel(), helper.absolutePos(cabinet), helper.absolutePos(cell(column, row)));
    }

    private static MonitorBlockEntity monitor(GameTestHelper helper, int column, int row) {
        return helper.getBlockEntity(cell(column, row));
    }

    private static void assertScreen(GameTestHelper helper, int column, int row, ScreenPart expected) {
        helper.assertValueEqual(monitor(helper, column, row).getScreen(), expected, "monitor " + column + ", " + row);
    }

    private static List<Source> sources(int count) {
        return IntStream.range(0, count).mapToObj(i -> new Source(new BlockPos(i, 0, 0),
                ItemAdapter.INSTANCE.metric("minecraft:iron_ingot"))).toList();
    }
}
