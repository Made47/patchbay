package pl.geesio.patchbay.gametest;

import mekanism.api.MekanismAPI;
import mekanism.api.chemical.ChemicalStack;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.tile.TileEntityChemicalTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.probe.EnergyAdapter;
import pl.geesio.patchbay.probe.Probes;

/** Rejestruje je MekanismCompat. */
@PrefixGameTestTemplate(false)
public final class MekanismTests {
    private MekanismTests() {}

    private static final BlockPos MACHINE = new BlockPos(3, 1, 3);
    private static final ResourceLocation HYDROGEN = ResourceLocation.parse("mekanism:hydrogen");
    private static final Metric HYDROGEN_METRIC = CompatTests.metric("chemicals", HYDROGEN.toString());

    @GameTest(template = "empty", templateNamespace = Patchbay.MODID)
    public static void readsChemicals(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, MACHINE, "mekanism:basic_chemical_tank");
        helper.runAfterDelay(5, () -> {
            var hydrogen = MekanismAPI.CHEMICAL_REGISTRY.get(HYDROGEN);
            // góra zbiornika, na której wisi sonda, jest zamknięta, a odczyt i tak ma działać
            var level = helper.getLevel();
            var pos = helper.absolutePos(MACHINE);
            helper.assertTrue(level.getCapability(Capabilities.CHEMICAL.block(), pos, Direction.UP) == null, "góra jest otwarta");
            TileEntityChemicalTank tank = helper.getBlockEntity(MACHINE);
            tank.getChemicalTank().setStack(new ChemicalStack(hydrogen, 500));
            CompatTests.assertAmount(helper, MACHINE, HYDROGEN_METRIC, 500);
            CompatTests.assertAmount(helper, MACHINE, CompatTests.metric("chemicals", "total"), 500);
            CompatTests.assertAmount(helper, MACHINE, CompatTests.metric("chemicals", "mekanism:oxygen"), 0);
            Reading.Value value = (Reading.Value) CompatTests.read(helper, MACHINE, HYDROGEN_METRIC);
            helper.assertTrue(value.capacity() > 500, "pojemność: " + value);
            helper.assertTrue(Probes.metrics(helper.getLevel(), helper.absolutePos(MACHINE.above())).contains(HYDROGEN_METRIC),
                    "wodoru nie ma na liście");
            helper.assertValueEqual(ProbeAdapters.metricFor(Patchbay.id("chemicals"), new ChemicalStack(hydrogen, 1)),
                    HYDROGEN_METRIC, "wartość dla przeciągniętego wodoru");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", templateNamespace = Patchbay.MODID)
    public static void readsTemperatureAndEnergy(GameTestHelper helper) {
        BlockPos cube = MACHINE.east(2);
        CompatTests.placeWithProbe(helper, MACHINE, "mekanism:fuelwood_heater");
        CompatTests.placeWithProbe(helper, cube, "mekanism:basic_energy_cube");
        helper.runAfterDelay(5, () -> {
            CompatTests.assertAmount(helper, MACHINE, CompatTests.metric("mekanism_heat", "temperature"), 300);
            Reading energy = CompatTests.read(helper, cube, EnergyAdapter.INSTANCE.metric(EnergyAdapter.STORED));
            helper.assertTrue(energy instanceof Reading.Value value && value.capacity() > 0, "energia: " + energy);
            helper.succeed();
        });
    }
}
