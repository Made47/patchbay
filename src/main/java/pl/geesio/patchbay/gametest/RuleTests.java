package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeAdapter;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.device.RelayBlock;
import pl.geesio.patchbay.link.Links;
import pl.geesio.patchbay.probe.EnergyAdapter;
import pl.geesio.patchbay.probe.FluidAdapter;
import pl.geesio.patchbay.probe.ItemAdapter;
import pl.geesio.patchbay.probe.Probes;
import pl.geesio.patchbay.probe.Readings;
import pl.geesio.patchbay.registry.ModBlocks;
import pl.geesio.patchbay.rule.Rule;
import pl.geesio.patchbay.rule.Rule.Comparison;
import pl.geesio.patchbay.rule.Rule.Unit;
import pl.geesio.patchbay.rule.RuleEngine;
import pl.geesio.patchbay.rule.RuleStatus;
import pl.geesio.patchbay.rule.RuleStatus.State;

import java.util.List;
import java.util.Set;

/** Testy odczytów i reguł: {@code ./gradlew runGameTestServer}. */
@GameTestHolder(Patchbay.MODID)
@PrefixGameTestTemplate(false)
public final class RuleTests {
    private RuleTests() {}

    private static final Metric IRON = ItemAdapter.INSTANCE.metric("minecraft:iron_ingot");
    private static final Metric ENERGY = EnergyAdapter.INSTANCE.metric(EnergyAdapter.STORED);

    // Pozycje umowne dla testów samej logiki, bez świata
    private static final BlockPos P = new BlockPos(0, 0, 0);
    private static final BlockPos R = new BlockPos(1, 0, 0);

    // ---------- logika reguł ----------

    @GameTest(template = "empty")
    public static void stopThresholdPreventsFlicker(GameTestHelper helper) {
        Rule less = rule(Comparison.LESS, Unit.AMOUNT, 1000, 1500, true);
        assertSequence(helper, less, new double[]{1200, 999, 1000, 1499, 1500, 1200},
                State.IDLE, State.ACTIVE, State.ACTIVE, State.ACTIVE, State.IDLE, State.IDLE);
        Rule greater = rule(Comparison.GREATER, Unit.AMOUNT, 1000, 500, true);
        assertSequence(helper, greater, new double[]{1000, 1001, 501, 500, 800},
                State.IDLE, State.ACTIVE, State.ACTIVE, State.IDLE, State.IDLE);
        // próg STOP po złej stronie jest równany z progiem włączenia
        Rule wrongStop = rule(Comparison.LESS, Unit.AMOUNT, 1000, 10, true);
        assertSequence(helper, wrongStop, new double[]{999, 1000}, State.ACTIVE, State.IDLE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void higherRuleWins(GameTestHelper helper) {
        Rule off = rule(Comparison.LESS, Unit.AMOUNT, 100, 100, false);
        Rule on = rule(Comparison.LESS, Unit.AMOUNT, 1000, 1000, true);
        var both = evaluate(List.of(off, on), Set.of(), new Reading.Value(50, 0));
        assertStates(helper, both, State.ACTIVE, State.OVERRIDDEN);
        helper.assertTrue(both.powered().isEmpty(), "wyższa reguła miała wyłączyć przekaźnik");

        var onlyLower = evaluate(List.of(off, on), Set.of(), new Reading.Value(500, 0));
        assertStates(helper, onlyLower, State.IDLE, State.ACTIVE);
        helper.assertValueEqual(onlyLower.powered(), Set.of(R), "włączone przekaźniki");

        var reversed = evaluate(List.of(on, off), Set.of(), new Reading.Value(50, 0));
        helper.assertValueEqual(reversed.powered(), Set.of(R), "włączone przekaźniki po zamianie");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void missingDataTurnsRelayOff(GameTestHelper helper) {
        Rule iron = rule(Comparison.LESS, Unit.AMOUNT, 1000, 1500, true);
        Rule energy = new Rule(true, P, ENERGY, Comparison.LESS, Unit.AMOUNT, 1000, 1000, R, true);
        Readings ironMissing = new Readings(source -> source.metric().equals(IRON)
                ? new Reading.Unavailable(Component.literal("brak")) : new Reading.Value(1, 0));

        var errorFirst = RuleEngine.evaluate(List.of(iron, energy), Set.of(iron), Set.of(R), ironMissing);
        assertStates(helper, errorFirst, State.ERROR, State.OVERRIDDEN);
        helper.assertTrue(errorFirst.powered().isEmpty(), "brak danych nie wyłączył przekaźnika");
        // po powrocie danych między progami reguła wraca do poprzedniego stanu
        assertStates(helper, evaluate(List.of(iron), errorFirst.met(), new Reading.Value(1200, 0)), State.ACTIVE);

        var errorSecond = RuleEngine.evaluate(List.of(energy, iron), Set.of(), Set.of(R), ironMissing);
        helper.assertValueEqual(errorSecond.powered(), Set.of(R), "niższy błąd nie powinien mieć znaczenia");
        assertStates(helper, RuleEngine.evaluate(List.of(energy), Set.of(), Set.of(), ironMissing), State.ERROR);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void percentUsesCapacity(GameTestHelper helper) {
        Rule rule = rule(Comparison.LESS, Unit.PERCENT, 20, 20, true);
        var low = evaluate(List.of(rule), Set.of(), new Reading.Value(100, 1000));
        assertStates(helper, low, State.ACTIVE);
        helper.assertValueEqual(low.statuses().getFirst().value(), 10.0, "procent");
        assertStates(helper, evaluate(List.of(rule), Set.of(), new Reading.Value(200, 1000)), State.IDLE);
        assertStates(helper, evaluate(List.of(rule), Set.of(), new Reading.Value(100, 0)), State.ERROR);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sameValueIsReadOnce(GameTestHelper helper) {
        int[] reads = {0};
        Rule first = rule(Comparison.LESS, Unit.AMOUNT, 10, 10, true);
        Rule second = rule(Comparison.GREATER, Unit.AMOUNT, 90, 90, false);
        RuleEngine.evaluate(List.of(first, second), Set.of(), Set.of(R), new Readings(source -> {
            reads[0]++;
            return new Reading.Value(50, 0);
        }));
        helper.assertValueEqual(reads[0], 1, "liczba odczytów");
        helper.succeed();
    }

    // ---------- odczyty ----------

    @GameTest(template = "empty")
    public static void readsChest(GameTestHelper helper) {
        BlockPos chest = new BlockPos(3, 2, 3);
        BlockPos probe = chest.above();
        helper.setBlock(chest, Blocks.CHEST);
        setDevice(helper, probe, ModBlocks.PROBE.get());
        ChestBlockEntity inventory = helper.getBlockEntity(chest);
        inventory.setItem(0, new ItemStack(Items.IRON_INGOT, 64));
        inventory.setItem(5, new ItemStack(Items.IRON_INGOT, 10));
        inventory.setItem(6, new ItemStack(Items.ENDER_PEARL, 3));

        assertReading(helper, probe, IRON, 74, 27 * 64);
        assertReading(helper, probe, ItemAdapter.INSTANCE.metric(ItemAdapter.TOTAL), 77, 26 * 64 + 16);
        assertReading(helper, probe, ItemAdapter.INSTANCE.metric("minecraft:diamond"), 0, 27 * 64);
        assertUnavailable(helper, probe, ItemAdapter.INSTANCE.metric("usuniety_mod:sztabka"));
        assertUnavailable(helper, probe, ENERGY);

        List<Metric> metrics = ProbeAdapters.metrics(
                new ProbeContext(helper.getLevel(), helper.absolutePos(chest), Direction.UP));
        helper.assertTrue(metrics.contains(IRON) && !metrics.contains(ENERGY), "zła lista wartości: " + metrics);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void readsFluidsEnergyAndBulkStorage(GameTestHelper helper) {
        BlockPos cauldron = new BlockPos(3, 2, 3);
        helper.setBlock(cauldron, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        setDevice(helper, cauldron.above(), ModBlocks.PROBE.get());
        assertReading(helper, cauldron.above(), FluidAdapter.INSTANCE.metric("minecraft:water"), 1000, 1000);
        assertReading(helper, cauldron.above(), FluidAdapter.INSTANCE.metric("minecraft:lava"), 0, 1000);

        helper.assertValueEqual(EnergyAdapter.INSTANCE.read(new EnergyStorage(5000, 100, 100, 1200), EnergyAdapter.STORED),
                new Reading.Value(1200, 5000), "energia");

        var drawer = new ItemStackHandler(1) {
            @Override
            public int getSlotLimit(int slot) {
                return 2048;
            }
        };
        drawer.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 1500));
        helper.assertValueEqual(ItemAdapter.INSTANCE.read(drawer, IRON.key()), new Reading.Value(1500, 2048), "szuflada");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void brokenAdapterIsDisabled(GameTestHelper helper) {
        int[] calls = {0};
        ResourceLocation id = Patchbay.id("test_broken");
        ProbeAdapters.register(new ProbeAdapter() {
            @Override
            public ResourceLocation id() {
                return id;
            }

            @Override
            public boolean supports(ProbeContext context) {
                return true;
            }

            @Override
            public List<Metric> metrics(ProbeContext context) {
                return List.of();
            }

            @Override
            public Reading read(ProbeContext context, Metric metric) {
                calls[0]++;
                throw new IllegalStateException("celowy błąd testowy");
            }
        });
        BlockPos chest = new BlockPos(3, 2, 3);
        helper.setBlock(chest, Blocks.CHEST);
        setDevice(helper, chest.above(), ModBlocks.PROBE.get());
        assertUnavailable(helper, chest.above(), new Metric(id, "x"));
        assertUnavailable(helper, chest.above(), new Metric(id, "x"));
        helper.assertValueEqual(calls[0], 1, "liczba wywołań zepsutego adaptera");
        assertReading(helper, chest.above(), IRON, 0, 27 * 64);
        helper.succeed();
    }

    // ---------- całość w świecie ----------

    private static final BlockPos CABINET = new BlockPos(0, 2, 0);
    private static final BlockPos CHEST = new BlockPos(2, 2, 3);
    private static final BlockPos PROBE = CHEST.above();
    private static final BlockPos RELAY = new BlockPos(5, 3, 3);
    /** Lampa pełni rolę maszyny, na której wisi przekaźnik. */
    private static final BlockPos LAMP = RELAY.below();

    @GameTest(template = "empty")
    public static void cabinetControlsMachineByItself(GameTestHelper helper) {
        CabinetBlockEntity cabinet = buildFactory(helper);
        ChestBlockEntity chest = helper.getBlockEntity(CHEST);
        chest.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertBlockProperty(LAMP, RedstoneLampBlock.LIT, true))
                .thenExecute(() -> chest.setItem(0, new ItemStack(Items.IRON_INGOT, 15)))
                .thenExecuteAfter(CabinetBlockEntity.INTERVAL + 5, () -> {
                    helper.assertBlockProperty(LAMP, RedstoneLampBlock.LIT, true); // między progami
                    helper.assertValueEqual(cabinet.getStatuses().getFirst().value(), 15.0, "odczyt reguły");
                    chest.setItem(0, new ItemStack(Items.IRON_INGOT, 20));
                })
                .thenWaitUntil(() -> helper.assertBlockProperty(LAMP, RedstoneLampBlock.LIT, false))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void relayTurnsOffWithoutProbeRuleOrCabinet(GameTestHelper helper) {
        CabinetBlockEntity cabinet = buildFactory(helper);
        List<Rule> rules = cabinet.getRules();
        cabinet.evaluate(helper.getLevel());
        assertPowered(helper, true);

        cabinet.setRules(List.of());
        cabinet.evaluate(helper.getLevel());
        assertPowered(helper, false);

        cabinet.setRules(rules);
        cabinet.evaluate(helper.getLevel());
        assertPowered(helper, true);
        link(helper, PROBE); // ponowne kliknięcie odłącza
        cabinet.evaluate(helper.getLevel());
        assertPowered(helper, false);
        helper.assertValueEqual(cabinet.getStatuses().getFirst().state(), State.ERROR, "stan reguły");

        link(helper, PROBE);
        cabinet.evaluate(helper.getLevel());
        assertPowered(helper, true);
        helper.setBlock(CABINET, Blocks.AIR);
        assertPowered(helper, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rulesSurviveSaving(GameTestHelper helper) {
        CabinetBlockEntity cabinet = buildFactory(helper);
        cabinet.evaluate(helper.getLevel()); // 0 sztuk: reguła spełniona
        var registries = helper.getLevel().registryAccess();
        var tag = cabinet.saveWithoutMetadata(registries);
        cabinet.setRules(List.of());
        cabinet.loadWithComponents(tag, registries);
        helper.assertValueEqual(cabinet.getRules().size(), 1, "liczba reguł");

        // 15 leży między progami, więc przekaźnik zostaje włączony tylko dzięki zapisanemu stanowi
        ChestBlockEntity chest = helper.getBlockEntity(CHEST);
        chest.setItem(0, new ItemStack(Items.IRON_INGOT, 15));
        cabinet.evaluate(helper.getLevel());
        assertPowered(helper, true);
        helper.succeed();
    }

    // ---------- pomocnicze ----------

    /** Szafa z regułą: żelazo w skrzyni poniżej 10 włącza lampę, a od 20 ją wyłącza. */
    private static CabinetBlockEntity buildFactory(GameTestHelper helper) {
        helper.setBlock(CABINET, ModBlocks.CABINET.get());
        helper.setBlock(CHEST, Blocks.CHEST);
        helper.setBlock(LAMP, Blocks.REDSTONE_LAMP);
        setDevice(helper, PROBE, ModBlocks.PROBE.get());
        setDevice(helper, RELAY, ModBlocks.RELAY.get());
        link(helper, PROBE);
        link(helper, RELAY);
        CabinetBlockEntity cabinet = helper.getBlockEntity(CABINET);
        cabinet.setRules(List.of(new Rule(true, helper.absolutePos(PROBE), IRON, Comparison.LESS, Unit.AMOUNT,
                10, 20, helper.absolutePos(RELAY), true)));
        return cabinet;
    }

    private static void link(GameTestHelper helper, BlockPos device) {
        Links.toggle(helper.getLevel(), helper.absolutePos(CABINET), helper.absolutePos(device));
    }

    private static void setDevice(GameTestHelper helper, BlockPos pos, Block block) {
        helper.setBlock(pos, block.defaultBlockState().setValue(DeviceBlock.FACING, Direction.UP));
    }

    private static Rule rule(Comparison comparison, Unit unit, double threshold, double stop, boolean turnOn) {
        return new Rule(true, P, IRON, comparison, unit, threshold, stop, R, turnOn);
    }

    private static RuleEngine.Outcome evaluate(List<Rule> rules, Set<Rule> met, Reading reading) {
        return RuleEngine.evaluate(rules, met, Set.of(R), new Readings(source -> reading));
    }

    private static void assertSequence(GameTestHelper helper, Rule rule, double[] values, State... expected) {
        Set<Rule> met = Set.of();
        for (int i = 0; i < values.length; i++) {
            var outcome = evaluate(List.of(rule), met, new Reading.Value(values[i], 0));
            helper.assertValueEqual(outcome.statuses().getFirst().state(), expected[i], "stan przy " + values[i]);
            met = outcome.met();
        }
    }

    private static void assertStates(GameTestHelper helper, RuleEngine.Outcome outcome, State... expected) {
        helper.assertValueEqual(outcome.statuses().stream().map(RuleStatus::state).toList(), List.of(expected), "stany reguł");
    }

    private static void assertPowered(GameTestHelper helper, boolean powered) {
        helper.assertBlockProperty(RELAY, RelayBlock.POWERED, powered);
    }

    private static void assertReading(GameTestHelper helper, BlockPos probe, Metric metric, double amount, double capacity) {
        helper.assertValueEqual(Probes.read(helper.getLevel(), helper.absolutePos(probe), metric),
                new Reading.Value(amount, capacity), "odczyt " + metric.key());
    }

    private static void assertUnavailable(GameTestHelper helper, BlockPos probe, Metric metric) {
        helper.assertTrue(Probes.read(helper.getLevel(), helper.absolutePos(probe), metric) instanceof Reading.Unavailable,
                "odczyt " + metric.key() + " powinien być niedostępny");
    }
}
