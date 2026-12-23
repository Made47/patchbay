package pl.geesio.patchbay.gametest;

import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.link.Links;
import pl.geesio.patchbay.probe.FluidAdapter;
import pl.geesio.patchbay.probe.ItemAdapter;
import pl.geesio.patchbay.probe.Probes;
import pl.geesio.patchbay.registry.ModBlocks;
import pl.geesio.patchbay.rule.Rule;
import pl.geesio.patchbay.rule.Rule.Comparison;
import pl.geesio.patchbay.rule.Rule.Unit;

import java.util.List;

/**
 * Testy na prawdziwych blokach Create. Rejestruje je CreateCompat, więc działają tylko z tym modem
 * (./gradlew runGameTestServer -Pwith=create).
 */
@PrefixGameTestTemplate(false)
public final class CreateTests {
    private CreateTests() {}

    private static final Metric SPEED = new Metric(Patchbay.id("create"), "speed");
    private static final Metric STRESS = new Metric(Patchbay.id("create"), "stress");

    /** Napęd idzie od silnika przez sprzęgło i wał do prasy. */
    private static final BlockPos MOTOR = new BlockPos(1, 2, 3);
    private static final BlockPos CLUTCH = MOTOR.east();
    private static final BlockPos SHAFT = CLUTCH.east();
    private static final BlockPos PRESS = SHAFT.east();
    private static final BlockPos PROBE = SHAFT.above();
    private static final BlockPos RELAY = CLUTCH.above();
    private static final BlockPos CABINET = new BlockPos(1, 1, 1);

    @GameTest(template = "empty", templateNamespace = Patchbay.MODID)
    public static void readsSpeedAndStress(GameTestHelper helper) {
        buildLine(helper);
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(read(helper, SPEED), new Reading.Value(16, 256), "prędkość");
            Reading.Value stress = (Reading.Value) read(helper, STRESS);
            KineticNetwork network = kinetic(helper, MOTOR).getOrCreateNetwork();
            helper.assertTrue(stress.amount() > 0, "prasa powinna obciążać sieć: " + stress);
            helper.assertTrue(stress.capacity() > stress.amount(), "za mała pojemność: " + stress);

            // moc spada poniżej zużycia: sieć staje, a obciążenie przekracza 100%
            network.updateCapacityFor(kinetic(helper, MOTOR), 0.1F);
            helper.assertValueEqual(read(helper, SPEED), new Reading.Value(0, 256), "prędkość po przeciążeniu");
            Reading.Value overloaded = (Reading.Value) read(helper, STRESS);
            helper.assertValueEqual(overloaded.amount(), stress.amount(), "obciążenie po przeciążeniu");
            helper.assertTrue(overloaded.amount() > overloaded.capacity(), "brak przeciążenia: " + overloaded);
            helper.succeed();
        });
    }

    /** Wał bez napędu nie ma sieci, ale to nie błąd: po prostu stoi. */
    @GameTest(template = "empty", templateNamespace = Patchbay.MODID)
    public static void readsIdleShaft(GameTestHelper helper) {
        helper.setBlock(SHAFT, block("shaft").setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        helper.setBlock(PROBE, probe());
        helper.runAfterDelay(5, () -> {
            helper.assertValueEqual(read(helper, SPEED), new Reading.Value(0, 256), "prędkość");
            helper.assertValueEqual(read(helper, STRESS), new Reading.Value(0, 0), "obciążenie");
            helper.assertValueEqual(Probes.metrics(helper.getLevel(), helper.absolutePos(PROBE)),
                    List.of(SPEED, STRESS), "lista wartości");
            helper.succeed();
        });
    }

    /** Reguła „prędkość > 10 → włącz” zasila sprzęgło, które odcina prasę od silnika. */
    @GameTest(template = "empty", templateNamespace = Patchbay.MODID)
    public static void ruleDisengagesClutch(GameTestHelper helper) {
        buildLine(helper);
        helper.setBlock(CABINET, ModBlocks.CABINET.get());
        helper.setBlock(RELAY, ModBlocks.RELAY.get().defaultBlockState().setValue(DeviceBlock.FACING, Direction.UP));
        for (BlockPos device : List.of(PROBE, RELAY)) {
            Links.toggle(helper.getLevel(), helper.absolutePos(CABINET), helper.absolutePos(device));
        }
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(kinetic(helper, PRESS).getSpeed() != 0, "prasa powinna się kręcić przed regułą");
            CabinetBlockEntity cabinet = helper.getBlockEntity(CABINET);
            cabinet.setRules(List.of(new Rule(true, helper.absolutePos(PROBE), SPEED, Comparison.GREATER, Unit.AMOUNT,
                    10, 10, helper.absolutePos(RELAY), true)));
            cabinet.evaluate(helper.getLevel());
            helper.succeedWhen(() -> {
                helper.assertTrue(kinetic(helper, PRESS).getSpeed() == 0, "sprzęgło nie odcięło prasy");
                helper.assertTrue(kinetic(helper, MOTOR).getSpeed() != 0, "silnik powinien dalej pracować");
            });
        });
    }

    /** Magazyny Create działają bez adaptera, przez zwykłe capabilities. */
    @GameTest(template = "empty", templateNamespace = Patchbay.MODID)
    public static void readsVaultAndTank(GameTestHelper helper) {
        BlockPos vault = new BlockPos(2, 1, 3);
        BlockPos tank = new BlockPos(4, 1, 3);
        helper.setBlock(vault, block("item_vault"));
        helper.setBlock(tank, block("fluid_tank"));
        helper.setBlock(vault.above(), probe());
        helper.setBlock(tank.above(), probe());
        helper.runAfterDelay(10, () -> {
            var level = helper.getLevel();
            var items = level.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(vault), Direction.UP);
            ItemHandlerHelper.insertItem(items, new ItemStack(Items.IRON_INGOT, 40), false);
            var fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(tank), Direction.UP);
            fluids.fill(new FluidStack(Fluids.WATER, 3000), FluidAction.EXECUTE);

            Reading iron = Probes.read(level, helper.absolutePos(vault.above()),
                    ItemAdapter.INSTANCE.metric("minecraft:iron_ingot"));
            Reading water = Probes.read(level, helper.absolutePos(tank.above()),
                    FluidAdapter.INSTANCE.metric("minecraft:water"));
            helper.assertValueEqual(((Reading.Value) iron).amount(), 40.0, "żelazo w magazynie");
            helper.assertValueEqual(water, new Reading.Value(3000, 8000), "woda w zbiorniku");
            helper.succeed();
        });
    }

    // ---------- pomocnicze ----------

    private static void buildLine(GameTestHelper helper) {
        helper.setBlock(MOTOR, block("creative_motor").setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(CLUTCH, block("clutch").setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        helper.setBlock(SHAFT, block("shaft").setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        helper.setBlock(PRESS, block("mechanical_press").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.setBlock(PROBE, probe());
    }

    private static BlockState block(String name) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create", name));
        if (block == Blocks.AIR) {
            throw new IllegalStateException("Create nie ma bloku " + name);
        }
        return block.defaultBlockState();
    }

    private static BlockState probe() {
        return ModBlocks.PROBE.get().defaultBlockState().setValue(DeviceBlock.FACING, Direction.UP);
    }

    private static Reading read(GameTestHelper helper, Metric metric) {
        return Probes.read(helper.getLevel(), helper.absolutePos(PROBE), metric);
    }

    private static KineticBlockEntity kinetic(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos);
    }
}
