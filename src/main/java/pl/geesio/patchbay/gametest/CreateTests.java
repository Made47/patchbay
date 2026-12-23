package pl.geesio.patchbay.gametest;

import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.link.Links;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.platform.Storages;
import pl.geesio.patchbay.probe.FluidAdapter;
import pl.geesio.patchbay.probe.ItemAdapter;
import pl.geesio.patchbay.probe.Probes;
import pl.geesio.patchbay.registry.ModBlocks;
//? if neoforge {
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.ItemHandlerHelper;
//?}
//? if forge {
/*import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.items.ItemHandlerHelper;
*///?}
//? if fabric {
/*import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
*///?}
import pl.geesio.patchbay.rule.Rule;
import pl.geesio.patchbay.rule.Rule.Comparison;
import pl.geesio.patchbay.rule.Rule.Unit;

import java.util.List;

import static pl.geesio.patchbay.gametest.TestKit.entity;
import static pl.geesio.patchbay.gametest.TestKit.equal;

/**
 * Testy na prawdziwych blokach Create. Rejestruje je CreateCompat, więc działają tylko z tym modem
 * (./gradlew runGameTestServer -Pwith=create).
 */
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

    @ModTest
    public static void readsSpeedAndStress(GameTestHelper helper) {
        buildLine(helper);
        helper.runAfterDelay(20, () -> {
            equal(helper, read(helper, SPEED), new Reading.Value(16, 256), "prędkość");
            Reading.Value stress = (Reading.Value) read(helper, STRESS);
            KineticNetwork network = kinetic(helper, MOTOR).getOrCreateNetwork();
            helper.assertTrue(stress.amount() > 0, "prasa powinna obciążać sieć: " + stress);
            helper.assertTrue(stress.capacity() > stress.amount(), "za mała pojemność: " + stress);

            // moc spada poniżej zużycia: sieć staje, a obciążenie przekracza 100%
            network.updateCapacityFor(kinetic(helper, MOTOR), 0.1F);
            equal(helper, read(helper, SPEED), new Reading.Value(0, 256), "prędkość po przeciążeniu");
            Reading.Value overloaded = (Reading.Value) read(helper, STRESS);
            equal(helper, overloaded.amount(), stress.amount(), "obciążenie po przeciążeniu");
            helper.assertTrue(overloaded.amount() > overloaded.capacity(), "brak przeciążenia: " + overloaded);
            helper.succeed();
        });
    }

    /** Wał bez napędu nie ma sieci, ale to nie błąd: po prostu stoi. */
    @ModTest
    public static void readsIdleShaft(GameTestHelper helper) {
        helper.setBlock(SHAFT, block("shaft").setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        helper.setBlock(PROBE, probe());
        helper.runAfterDelay(5, () -> {
            equal(helper, read(helper, SPEED), new Reading.Value(0, 256), "prędkość");
            equal(helper, read(helper, STRESS), new Reading.Value(0, 0), "obciążenie");
            equal(helper, Probes.metrics(helper.getLevel(), helper.absolutePos(PROBE)),
                    List.of(SPEED, STRESS), "lista wartości");
            helper.succeed();
        });
    }

    /** Reguła „prędkość > 10 → włącz” zasila sprzęgło, które odcina prasę od silnika. */
    @ModTest
    public static void ruleDisengagesClutch(GameTestHelper helper) {
        buildLine(helper);
        helper.setBlock(CABINET, ModBlocks.CABINET.get());
        helper.setBlock(RELAY, ModBlocks.RELAY.get().defaultBlockState().setValue(DeviceBlock.FACING, Direction.UP));
        for (BlockPos device : List.of(PROBE, RELAY)) {
            Links.toggle(helper.getLevel(), helper.absolutePos(CABINET), helper.absolutePos(device));
        }
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(kinetic(helper, PRESS).getSpeed() != 0, "prasa powinna się kręcić przed regułą");
            CabinetBlockEntity cabinet = entity(helper, CABINET, CabinetBlockEntity.class);
            cabinet.setRules(List.of(new Rule(true, helper.absolutePos(PROBE), SPEED, Comparison.GREATER, Unit.AMOUNT,
                    10, 10, helper.absolutePos(RELAY), true)));
            cabinet.evaluate(helper.getLevel());
            helper.succeedWhen(() -> {
                helper.assertTrue(kinetic(helper, PRESS).getSpeed() == 0, "sprzęgło nie odcięło prasy");
                helper.assertTrue(kinetic(helper, MOTOR).getSpeed() != 0, "silnik powinien dalej pracować");
            });
        });
    }

    /** Magazyny Create działają bez adaptera, przez zwykłe API loadera. */
    @ModTest
    public static void readsVaultAndTank(GameTestHelper helper) {
        BlockPos vault = new BlockPos(2, 1, 3);
        BlockPos tank = new BlockPos(4, 1, 3);
        helper.setBlock(vault, block("item_vault"));
        helper.setBlock(tank, block("fluid_tank"));
        helper.setBlock(vault.above(), probe());
        helper.setBlock(tank.above(), probe());
        helper.runAfterDelay(10, () -> {
            var level = helper.getLevel();
            var vaultContext = new ProbeContext(level, helper.absolutePos(vault), Direction.UP);
            var tankContext = new ProbeContext(level, helper.absolutePos(tank), Direction.UP);
            //? if !fabric {
            var items = Storages.find(vaultContext,
                    /*? if neoforge {*/Capabilities.ItemHandler.BLOCK/*?} else {*//*ForgeCapabilities.ITEM_HANDLER*//*?}*/, Direction.UP);
            ItemHandlerHelper.insertItem(items, new ItemStack(Items.IRON_INGOT, 40), false);
            var fluids = Storages.find(tankContext,
                    /*? if neoforge {*/Capabilities.FluidHandler.BLOCK/*?} else {*//*ForgeCapabilities.FLUID_HANDLER*//*?}*/, Direction.UP);
            fluids.fill(new FluidStack(Fluids.WATER, 3000), FluidAction.EXECUTE);
            //?}
            //? if fabric {
            /*try (Transaction transaction = Transaction.openOuter()) {
                Storages.find(vaultContext, ItemStorage.SIDED, Direction.UP).insert(ItemVariant.of(Items.IRON_INGOT), 40, transaction);
                Storages.find(tankContext, FluidStorage.SIDED, Direction.UP).insert(FluidVariant.of(Fluids.WATER), 3 * FluidConstants.BUCKET, transaction);
                transaction.commit();
            }
            *///?}

            Reading iron = Probes.read(level, helper.absolutePos(vault.above()),
                    ItemAdapter.INSTANCE.metric("minecraft:iron_ingot"));
            Reading water = Probes.read(level, helper.absolutePos(tank.above()),
                    FluidAdapter.INSTANCE.metric("minecraft:water"));
            equal(helper, ((Reading.Value) iron).amount(), 40.0, "żelazo w magazynie");
            equal(helper, water, new Reading.Value(3000, 8000), "woda w zbiorniku");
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
        return CompatTests.block("create:" + name);
    }

    private static BlockState probe() {
        return ModBlocks.PROBE.get().defaultBlockState().setValue(DeviceBlock.FACING, Direction.UP);
    }

    private static Reading read(GameTestHelper helper, Metric metric) {
        return Probes.read(helper.getLevel(), helper.absolutePos(PROBE), metric);
    }

    private static KineticBlockEntity kinetic(GameTestHelper helper, BlockPos pos) {
        return entity(helper, pos, KineticBlockEntity.class);
    }
}
