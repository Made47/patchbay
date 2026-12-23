package pl.geesio.patchbay.gametest;

import mekanism.api.MekanismAPI;
//? if >=1.20.5
import mekanism.api.chemical.ChemicalStack;
//? if <1.20.5
/*import mekanism.api.chemical.gas.GasStack;*/
//? if <1.20.5
/*import mekanism.api.heat.HeatAPI;*/
import mekanism.common.capabilities.Capabilities;
import mekanism.common.tile.TileEntityChemicalTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.platform.Storages;
import pl.geesio.patchbay.probe.EnergyAdapter;
import pl.geesio.patchbay.probe.Probes;

import static pl.geesio.patchbay.gametest.TestKit.entity;
import static pl.geesio.patchbay.gametest.TestKit.equal;

/** Rejestruje je MekanismCompat. */
public final class MekanismTests {
    private MekanismTests() {}

    private static final BlockPos MACHINE = new BlockPos(3, 1, 3);
    private static final ResourceLocation HYDROGEN = ResourceLocation.tryParse("mekanism:hydrogen");
    private static final Metric HYDROGEN_METRIC = CompatTests.metric("chemicals", HYDROGEN.toString());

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
}
