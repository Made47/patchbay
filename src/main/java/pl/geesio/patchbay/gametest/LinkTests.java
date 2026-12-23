package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.device.DeviceBlockEntity;
import pl.geesio.patchbay.device.RelayBlock;
import pl.geesio.patchbay.link.Links;
import pl.geesio.patchbay.registry.ModBlocks;
import pl.geesio.patchbay.registry.ModItems;

import java.util.List;

/** Testy w grze: {@code ./gradlew runGameTestServer}. */
@GameTestHolder(Patchbay.MODID)
@PrefixGameTestTemplate(false)
public final class LinkTests {
    private LinkTests() {}

    private static final BlockPos CABINET = new BlockPos(1, 2, 1);
    private static final BlockPos OTHER_CABINET = new BlockPos(5, 2, 1);
    private static final BlockPos DEVICE = new BlockPos(3, 3, 3);

    @GameTest(template = "empty")
    public static void linksAndUnlinks(GameTestHelper helper) {
        placeCabinet(helper, CABINET);
        placeDevice(helper, DEVICE, ModBlocks.PROBE.get());
        expect(helper, Links.Result.LINKED, toggle(helper, CABINET, DEVICE));
        assertLinked(helper, CABINET, DEVICE);
        expect(helper, Links.Result.UNLINKED, toggle(helper, CABINET, DEVICE));
        assertNotLinked(helper, CABINET, DEVICE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void relinkingMovesDevice(GameTestHelper helper) {
        placeCabinet(helper, CABINET);
        placeCabinet(helper, OTHER_CABINET);
        placeDevice(helper, DEVICE, ModBlocks.RELAY.get());
        toggle(helper, CABINET, DEVICE);
        expect(helper, Links.Result.LINKED, toggle(helper, OTHER_CABINET, DEVICE));
        assertLinked(helper, OTHER_CABINET, DEVICE);
        helper.assertTrue(cabinet(helper, CABINET).getDevices().isEmpty(), "stara szafa nadal ma urządzenie");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingSupportRemovesDeviceAndLink(GameTestHelper helper) {
        placeCabinet(helper, CABINET);
        placeDevice(helper, DEVICE, ModBlocks.MONITOR.get());
        toggle(helper, CABINET, DEVICE);
        helper.setBlock(DEVICE.below(), Blocks.AIR);
        helper.assertBlockPresent(Blocks.AIR, DEVICE);
        helper.assertTrue(cabinet(helper, CABINET).getDevices().isEmpty(), "szafa pamięta usunięte urządzenie");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingCabinetFreesDevice(GameTestHelper helper) {
        placeCabinet(helper, CABINET);
        placeDevice(helper, DEVICE, ModBlocks.PROBE.get());
        toggle(helper, CABINET, DEVICE);
        helper.setBlock(CABINET, Blocks.AIR);
        helper.assertTrue(device(helper, DEVICE).getCabinet() == null, "urządzenie pamięta usuniętą szafę");
        expect(helper, Links.Result.CABINET_UNAVAILABLE, toggle(helper, CABINET, DEVICE));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cabinetHasDeviceLimit(GameTestHelper helper) {
        placeCabinet(helper, new BlockPos(0, 4, 0));
        for (int i = 0; i <= CabinetBlockEntity.MAX_DEVICES; i++) {
            BlockPos pos = new BlockPos(i % 7, 2, i / 7);
            placeDevice(helper, pos, ModBlocks.PROBE.get());
            expect(helper, i < CabinetBlockEntity.MAX_DEVICES ? Links.Result.LINKED : Links.Result.CABINET_FULL,
                    toggle(helper, new BlockPos(0, 4, 0), pos));
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rejectsDistantCabinetAndPlainBlocks(GameTestHelper helper) {
        placeDevice(helper, DEVICE, ModBlocks.PROBE.get());
        expect(helper, Links.Result.OUT_OF_RANGE, toggle(helper, DEVICE.east(Links.RANGE + 1), DEVICE));
        expect(helper, Links.Result.NOT_A_DEVICE, toggle(helper, CABINET, DEVICE.below()));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void linkSurvivesSaving(GameTestHelper helper) {
        placeCabinet(helper, CABINET);
        placeDevice(helper, DEVICE, ModBlocks.PROBE.get());
        toggle(helper, CABINET, DEVICE);

        var registries = helper.getLevel().registryAccess();
        CabinetBlockEntity cabinet = cabinet(helper, CABINET);
        CompoundTag cabinetTag = cabinet.saveWithoutMetadata(registries);
        var cabinetCopy = new CabinetBlockEntity(cabinet.getBlockPos(), cabinet.getBlockState());
        cabinetCopy.loadWithComponents(cabinetTag, registries);
        helper.assertValueEqual(cabinetCopy.getDevices(), cabinet.getDevices(), "urządzenia po wczytaniu");

        DeviceBlockEntity device = device(helper, DEVICE);
        var deviceCopy = new DeviceBlockEntity(device.getBlockPos(), device.getBlockState());
        deviceCopy.loadWithComponents(device.saveWithoutMetadata(registries), registries);
        helper.assertValueEqual(deviceCopy.getCabinet(), helper.absolutePos(CABINET), "szafa po wczytaniu");
        helper.succeed();
    }

    /** Przekaźnik zasila swoją maszynę, ale nie sąsiadów maszyny ani blok obok siebie. */
    @GameTest(template = "empty")
    public static void relayPowersOnlyItsMachine(GameTestHelper helper) {
        BlockPos machine = DEVICE.below();
        List<BlockPos> others = List.of(machine.below(), machine.west(), DEVICE.east());
        placeDevice(helper, DEVICE, ModBlocks.RELAY.get());
        helper.setBlock(machine, Blocks.REDSTONE_LAMP);
        others.forEach(pos -> helper.setBlock(pos, Blocks.REDSTONE_LAMP));

        RelayBlock.setPowered(helper.getLevel(), helper.absolutePos(DEVICE), true);
        helper.assertBlockProperty(machine, RedstoneLampBlock.LIT, true);
        others.forEach(pos -> helper.assertBlockProperty(pos, RedstoneLampBlock.LIT, false));

        helper.setBlock(DEVICE, Blocks.AIR);
        // lampa gaśnie z opóźnieniem 4 ticków
        helper.succeedWhen(() -> helper.assertBlockProperty(machine, RedstoneLampBlock.LIT, false));
    }

    @GameTest(template = "empty")
    public static void linkerItemLinksByClicking(GameTestHelper helper) {
        placeCabinet(helper, CABINET);
        placeDevice(helper, DEVICE, ModBlocks.PROBE.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack linker = ModItems.LINKER.toStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, linker);

        click(helper, player, linker, DEVICE); // bez wybranej szafy nic się nie dzieje
        assertNotLinked(helper, CABINET, DEVICE);
        click(helper, player, linker, CABINET);
        click(helper, player, linker, DEVICE);
        assertLinked(helper, CABINET, DEVICE);
        helper.succeed();
    }

    // ---------- pomocnicze ----------

    private static void click(GameTestHelper helper, Player player, ItemStack stack, BlockPos pos) {
        BlockPos target = helper.absolutePos(pos);
        var hit = new BlockHitResult(Vec3.atCenterOf(target), Direction.UP, target, false);
        stack.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    private static void placeCabinet(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.CABINET.get());
    }

    private static void placeDevice(GameTestHelper helper, BlockPos pos, Block block) {
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, block.defaultBlockState().setValue(DeviceBlock.FACING, Direction.UP));
    }

    private static Links.Result toggle(GameTestHelper helper, BlockPos cabinet, BlockPos device) {
        return Links.toggle(helper.getLevel(), helper.absolutePos(cabinet), helper.absolutePos(device));
    }

    private static CabinetBlockEntity cabinet(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos);
    }

    private static DeviceBlockEntity device(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos);
    }

    private static void expect(GameTestHelper helper, Links.Result expected, Links.Result actual) {
        helper.assertValueEqual(actual, expected, "wynik łączenia");
    }

    private static void assertLinked(GameTestHelper helper, BlockPos cabinet, BlockPos device) {
        helper.assertTrue(cabinet(helper, cabinet).getDevices().contains(helper.absolutePos(device)), "brak wpisu w szafie");
        helper.assertValueEqual(device(helper, device).getCabinet(), helper.absolutePos(cabinet), "szafa urządzenia");
    }

    private static void assertNotLinked(GameTestHelper helper, BlockPos cabinet, BlockPos device) {
        helper.assertTrue(cabinet(helper, cabinet).getDevices().isEmpty(), "szafa ma zbędny wpis");
        helper.assertTrue(device(helper, device).getCabinet() == null, "urządzenie ma zbędną szafę");
    }
}
