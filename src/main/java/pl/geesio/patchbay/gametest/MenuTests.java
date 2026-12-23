package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.cabinet.CabinetMenu;
import pl.geesio.patchbay.cabinet.CabinetView;
import pl.geesio.patchbay.network.CabinetViewPayload;
import pl.geesio.patchbay.platform.Network;
import pl.geesio.patchbay.platform.Wire;
import pl.geesio.patchbay.probe.FluidAdapter;
import pl.geesio.patchbay.probe.ItemAdapter;
import pl.geesio.patchbay.registry.ModBlocks;
import pl.geesio.patchbay.rule.Rule;
import pl.geesio.patchbay.rule.Rule.Comparison;
import pl.geesio.patchbay.rule.Rule.Unit;
import pl.geesio.patchbay.rule.RuleStatus;

import java.util.Collections;
import java.util.List;

import static pl.geesio.patchbay.gametest.TestKit.entity;
import static pl.geesio.patchbay.gametest.TestKit.equal;

/** Testy zapisu reguł z okna szafy i pakietów. */
public final class MenuTests {
    private MenuTests() {}

    private static final BlockPos CABINET = new BlockPos(3, 2, 3);

    @ModTest
    public static void savesRulesOnlyFromCurrentRevision(GameTestHelper helper) {
        CabinetBlockEntity cabinet = placeCabinet(helper);
        CabinetMenu first = open(helper, cabinet);
        CabinetMenu second = open(helper, cabinet);
        int revision = cabinet.getRevision();

        helper.assertTrue(first.saveRules(revision, List.of(rule(10))), "zapis został odrzucony");
        equal(helper, cabinet.getStatuses().size(), 1, "reguły powinny być od razu policzone");
        helper.assertFalse(second.saveRules(revision, List.of()), "przyjęto zapis oparty na starej liście");
        equal(helper, cabinet.getRules(), List.of(rule(10)), "reguły");
        helper.assertTrue(second.saveRules(cabinet.getRevision(), List.of()), "zapis z nowej wersji odrzucony");
        helper.succeed();
    }

    @ModTest
    public static void rejectsInvalidRulesAndDistantPlayers(GameTestHelper helper) {
        CabinetBlockEntity cabinet = placeCabinet(helper);
        CabinetMenu menu = open(helper, cabinet);
        int revision = cabinet.getRevision();
        helper.assertFalse(menu.saveRules(revision, List.of(rule(Double.NaN))), "przyjęto NaN");
        helper.assertFalse(menu.saveRules(revision,
                Collections.nCopies(CabinetBlockEntity.MAX_RULES + 1, rule(1))), "przyjęto za dużo reguł");

        Player visitor = player(helper);
        visitor.getAbilities().mayBuild = false;
        helper.assertFalse(new CabinetMenu(1, visitor.getInventory(), cabinet).saveRules(revision, List.of(rule(1))),
                "gracz bez prawa budowania zmienił reguły");

        Player distant = player(helper);
        distant.setPos(distant.position().add(30, 0, 0));
        helper.assertFalse(new CabinetMenu(1, distant.getInventory(), cabinet).saveRules(revision, List.of(rule(1))),
                "gracz z daleka zmienił reguły");
        helper.assertTrue(cabinet.getRules().isEmpty(), "reguły powinny być puste");
        helper.succeed();
    }

    @ModTest
    public static void viewSurvivesNetwork(GameTestHelper helper) {
        var view = new CabinetView(7,
                List.of(new CabinetView.Device(CABINET, ModBlocks.PROBE.get(), Blocks.CHEST)),
                List.of(rule(10), rule(2.5)),
                List.of(new RuleStatus(RuleStatus.State.ACTIVE, 4.0, null),
                        new RuleStatus(RuleStatus.State.ERROR, null, Component.translatable("status.patchbay.not_loaded"))));
        var sent = new CabinetViewPayload(3, true, view);
        var buffer = Wire.buffer(helper.getLevel().registryAccess());
        Network.write(buffer, sent);
        equal(helper, Network.read(buffer), sent, "pakiet");
        buffer.release();
        helper.succeed();
    }

    /** Wyszukiwarka musi znaleźć przedmiot, którego nie ma w skrzyni, ale nie płynące odmiany płynów. */
    @ModTest
    public static void knownMetricsCoverRegistries(GameTestHelper helper) {
        List<Metric> items = ItemAdapter.INSTANCE.knownMetrics();
        helper.assertTrue(items.contains(ItemAdapter.INSTANCE.metric("minecraft:iron_ingot")), "brak żelaza");
        helper.assertFalse(items.contains(ItemAdapter.INSTANCE.metric("minecraft:air")), "powietrze na liście");
        List<Metric> fluids = FluidAdapter.INSTANCE.knownMetrics();
        helper.assertTrue(fluids.contains(FluidAdapter.INSTANCE.metric("minecraft:water")), "brak wody");
        helper.assertFalse(fluids.contains(FluidAdapter.INSTANCE.metric("minecraft:flowing_water")), "płynąca woda na liście");
        helper.assertFalse(fluids.contains(FluidAdapter.INSTANCE.metric("minecraft:empty")), "pusty płyn na liście");
        helper.succeed();
    }

    // ---------- pomocnicze ----------

    private static CabinetBlockEntity placeCabinet(GameTestHelper helper) {
        helper.setBlock(CABINET, ModBlocks.CABINET.get());
        return entity(helper, CABINET, CabinetBlockEntity.class);
    }

    private static Player player(GameTestHelper helper) {
        Player player = TestKit.player(helper);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(CABINET).above()));
        return player;
    }

    private static CabinetMenu open(GameTestHelper helper, CabinetBlockEntity cabinet) {
        return new CabinetMenu(1, player(helper).getInventory(), cabinet);
    }

    private static Rule rule(double threshold) {
        return new Rule(true, BlockPos.ZERO, ItemAdapter.INSTANCE.metric(ItemAdapter.TOTAL), Comparison.LESS,
                Unit.AMOUNT, threshold, threshold, BlockPos.ZERO.above(), true);
    }
}
