package pl.geesio.patchbay.gametest;

import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.MekanismAPI;
//? if >=1.20.5
import mekanism.api.chemical.ChemicalStack;
//? if <1.20.5
/*import mekanism.api.chemical.gas.GasStack;*/
//? if <1.20.5
/*import mekanism.api.heat.HeatAPI;*/
//? if <1.20.5
/*import mekanism.api.math.FloatingLong;*/
import mekanism.common.capabilities.Capabilities;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.multiblock.TileEntityInductionCasing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.platform.Storages;
import pl.geesio.patchbay.probe.EnergyAdapter;
import pl.geesio.patchbay.probe.Probes;
import pl.geesio.patchbay.registry.ModBlocks;

import java.util.List;

import static pl.geesio.patchbay.gametest.TestKit.entity;
import static pl.geesio.patchbay.gametest.TestKit.equal;

/** Rejestruje je MekanismCompat. */
public final class MekanismTests {
    private MekanismTests() {}

    private static final BlockPos MACHINE = new BlockPos(3, 1, 3);
    private static final ResourceLocation HYDROGEN = ResourceLocation.tryParse("mekanism:hydrogen");
    private static final Metric HYDROGEN_METRIC = CompatTests.metric("chemicals", HYDROGEN.toString());

    private static final Metric MATRIX_STORED = CompatTests.metric("induction_matrix", "stored");
    private static final Metric MATRIX_INPUT = CompatTests.metric("induction_matrix", "input");
    private static final Metric MATRIX_OUTPUT = CompatTests.metric("induction_matrix", "output");

    @ModTest
    public static void readsChemicals(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, MACHINE, "mekanism:basic_chemical_tank");
        helper.runAfterDelay(5, () -> {
            // góra zbiornika, na której wisi sonda, jest zamknięta, a odczyt i tak ma działać; w 1.20.1 wszystkie ścianki są otwarte
            //? if >=1.20.5 {
            helper.assertTrue(Storages.find(new ProbeContext(helper.getLevel(), helper.absolutePos(MACHINE), Direction.UP),
                    Capabilities.CHEMICAL.block(), Direction.UP) == null, "góra jest otwarta");
            //?}
            TileEntityChemicalTank tank = entity(helper, MACHINE, TileEntityChemicalTank.class);
            tank./*? if >=1.20.5 {*/getChemicalTank()/*?} else {*//*getGasTank()*//*?}*/.setStack(hydrogen(500));
            CompatTests.assertAmount(helper, MACHINE, HYDROGEN_METRIC, 500);
            CompatTests.assertAmount(helper, MACHINE, CompatTests.metric("chemicals", "total"), 500);
            CompatTests.assertAmount(helper, MACHINE, CompatTests.metric("chemicals", "mekanism:oxygen"), 0);
            Reading.Value value = (Reading.Value) CompatTests.read(helper, MACHINE, HYDROGEN_METRIC);
            helper.assertTrue(value.capacity() > 500, "pojemność: " + value);
            helper.assertTrue(Probes.metrics(helper.getLevel(), helper.absolutePos(MACHINE.above())).contains(HYDROGEN_METRIC),
                    "wodoru nie ma na liście");
            equal(helper, ProbeAdapters.metricFor(Patchbay.id("chemicals"), hydrogen(1)),
                    HYDROGEN_METRIC, "wartość dla przeciągniętego wodoru");
            helper.succeed();
        });
    }

    //? if >=1.20.5 {
    private static ChemicalStack hydrogen(long amount) {
        return new ChemicalStack(MekanismAPI.CHEMICAL_REGISTRY.get(HYDROGEN), amount);
    }
    //?} else {
    /*private static GasStack hydrogen(long amount) {
        return new GasStack(MekanismAPI.gasRegistry().getValue(HYDROGEN), amount);
    }
    *///?}

    @ModTest
    public static void readsTemperatureAndEnergy(GameTestHelper helper) {
        BlockPos cube = MACHINE.east(2);
        CompatTests.placeWithProbe(helper, MACHINE, "mekanism:fuelwood_heater");
        CompatTests.placeWithProbe(helper, cube, "mekanism:basic_energy_cube");
        helper.runAfterDelay(5, () -> {
            CompatTests.assertAmount(helper, MACHINE, CompatTests.metric("mekanism_heat", "temperature"),
                    /*? if >=1.20.5 {*/300/*?} else {*//*HeatAPI.getAmbientTemp(helper.getLevel(), helper.absolutePos(MACHINE))*//*?}*/);
            Reading energy = CompatTests.read(helper, cube, EnergyAdapter.INSTANCE.metric(EnergyAdapter.STORED));
            helper.assertTrue(energy instanceof Reading.Value value && value.capacity() > 0, "energia: " + energy);
            helper.succeed();
        });
    }

    /** Najmniejsza macierz: 3x4x3 z jedną komórką i jednym dostawcą, zasilana stałą mocą 25 kJ/t, czyli 10 kFE/t. */
    @ModTest(timeoutTicks = 200)
    public static void readsInductionMatrix(GameTestHelper helper) {
        BlockPos top = new BlockPos(3, 4, 3);
        BlockPos glass = new BlockPos(2, 2, 3);
        BlockPos corner = new BlockPos(2, 1, 2);
        for (BlockPos pos : BlockPos.betweenClosed(corner, new BlockPos(4, 4, 4))) {
            helper.setBlock(pos.immutable(), CompatTests.block("mekanism:induction_casing"));
        }
        helper.setBlock(new BlockPos(3, 2, 3), CompatTests.block("mekanism:basic_induction_cell"));
        helper.setBlock(new BlockPos(3, 3, 3), CompatTests.block("mekanism:basic_induction_provider"));
        helper.setBlock(glass, CompatTests.block("mekanism:structural_glass"));
        CompatTests.placeWithProbe(helper, top, "mekanism:induction_casing");
        BlockPos glassProbe = glass.west();
        helper.setBlock(glassProbe, ModBlocks.PROBE.get().defaultBlockState().setValue(DeviceBlock.FACING, Direction.WEST));

        helper.onEachTick(() -> {
            if (helper.getLevel().getBlockEntity(helper.absolutePos(top)) instanceof TileEntityInductionCasing casing
                    && casing.getMultiblock().isFormed()) {
                casing.getMultiblock().getEnergyContainer().insert(
                        /*? if >=1.20.5 {*/25_000/*?} else {*//*FloatingLong.createConst(25_000)*//*?}*/, Action.EXECUTE, AutomationType.INTERNAL);
            }
        });
        double[] before = new double[1];
        helper.startSequence()
                .thenWaitUntil(() -> CompatTests.assertAmount(helper, top, MATRIX_INPUT, 10_000))
                .thenExecute(() -> before[0] = CompatTests.amount(helper, top, MATRIX_STORED))
                .thenIdle(10)
                .thenExecute(() -> {
                    CompatTests.assertAmount(helper, top, MATRIX_STORED, before[0] + 10 * 10_000);
                    CompatTests.assertAmount(helper, top, MATRIX_OUTPUT, 0);
                    Reading stored = CompatTests.read(helper, top, MATRIX_STORED);
                    helper.assertTrue(stored instanceof Reading.Value value && value.capacity() > Integer.MAX_VALUE,
                            "pojemność obcięta do int: " + stored);
                    equal(helper, Probes.read(helper.getLevel(), helper.absolutePos(glassProbe), MATRIX_STORED), stored, "odczyt ze szkła");
                    helper.assertTrue(Probes.metrics(helper.getLevel(), helper.absolutePos(top.above()))
                            .containsAll(List.of(MATRIX_STORED, MATRIX_INPUT, MATRIX_OUTPUT)), "macierzy nie ma na liście");
                    helper.setBlock(corner, Blocks.AIR);
                })
                .thenWaitUntil(() -> CompatTests.assertUnavailable(helper, top, MATRIX_STORED))
                .thenSucceed();
    }
}
