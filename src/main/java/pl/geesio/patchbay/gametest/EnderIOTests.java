package pl.geesio.patchbay.gametest;

//? if >=1.20.5 {
import com.enderio.enderio.content.machines.capacitor_bank.CapacitorBankBlockEntity;
import com.enderio.enderio.content.machines.stirling_generator.StirlingGeneratorBlockEntity;
//?} else {
/*import com.enderio.machines.common.blockentity.StirlingGeneratorBlockEntity;
import com.enderio.machines.common.blockentity.capacitorbank.CapacitorBankBlockEntity;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
//? if >=26.1
/*import net.neoforged.neoforge.transfer.transaction.Transaction;*/
import pl.geesio.patchbay.api.Metric;

import static pl.geesio.patchbay.gametest.TestKit.entity;

/** Rejestruje je EnderIOCompat. */
public final class EnderIOTests {
    private EnderIOTests() {}

    private static final BlockPos MACHINE = new BlockPos(3, 1, 3);
    private static final Metric PRODUCTION = CompatTests.metric("enderio_energy_production", "rate");
    private static final Metric BANK = CompatTests.metric("capacitor_bank", "stored");
    private static final Metric STORED = CompatTests.metric("energy", "stored");
    private static final String PANEL = "enderio:energetic_photovoltaic_module";
    private static final int BANK_CAPACITY = 500_000;

    /** Bez kondensatora generator nic nie wytwarza, nawet gdy ma paliwo. */
    @ModTest(timeoutTicks = 200)
    public static void readsProduction(GameTestHelper helper) {
        CompatTests.placeWithCoal(helper, MACHINE, "enderio:stirling_generator");
        helper.runAfterDelay(20, () -> {
            CompatTests.assertAmount(helper, MACHINE, PRODUCTION, 0);
            ItemStack capacitor = CompatTests.stack("enderio:basic_capacitor");
            BlockPos pos = helper.absolutePos(MACHINE);
            entity(helper, MACHINE, StirlingGeneratorBlockEntity.class).tryItemInstall(capacitor, new UseOnContext(
                    helper.getLevel(), null, InteractionHand.MAIN_HAND, capacitor,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false)));
            helper.assertTrue(capacitor.isEmpty(), "generator nie przyjął kondensatora");
        });
        CompatTests.assertProduces(helper, MACHINE, PRODUCTION, 50, 40);
    }

    /** Światło liczy osobny wątek gry, więc panel zauważa niebo i dach dopiero po chwili. */
    @ModTest(timeoutTicks = 400)
    public static void readsSolarPanel(GameTestHelper helper) {
        // w południe moc paneli przez dłuższy czas się nie zmienia
        var server = helper.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set noon");
        CompatTests.placeWithProbe(helper, MACHINE, PANEL);
        double[] before = new double[2];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(CompatTests.amount(helper, MACHINE, PRODUCTION) > 0,
                        "panel nie pracuje, światło nieba: "
                                + helper.getLevel().getBrightness(LightLayer.SKY, helper.absolutePos(MACHINE.above()))))
                .thenIdle(5)
                .thenExecute(() -> {
                    before[0] = CompatTests.amount(helper, MACHINE, PRODUCTION);
                    before[1] = CompatTests.amount(helper, MACHINE, STORED);
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    CompatTests.assertAmount(helper, MACHINE, STORED, before[1] + 20 * before[0]);
                    helper.setBlock(MACHINE.above(3), Blocks.STONE);
                })
                .thenWaitUntil(() -> CompatTests.assertAmount(helper, MACHINE, PRODUCTION, 0))
                .thenSucceed();
    }

    /** Energia trafia do drugiego banku, a sonda wisi na pierwszym. */
    @ModTest
    public static void readsJoinedCapacitorBanks(GameTestHelper helper) {
        BlockPos second = MACHINE.east();
        CompatTests.placeWithProbe(helper, MACHINE, "enderio:basic_capacitor_bank");
        helper.setBlock(second, CompatTests.block("enderio:basic_capacitor_bank"));
        helper.runAfterDelay(5, () -> {
            CompatTests.assertFill(helper, MACHINE, BANK, 0, 2 * BANK_CAPACITY);
            charge(entity(helper, second, CapacitorBankBlockEntity.class), 1234);
        });
        helper.runAfterDelay(10, () -> {
            CompatTests.assertFill(helper, MACHINE, BANK, 1234, 2 * BANK_CAPACITY);
            helper.succeed();
        });
    }

    private static void charge(CapacitorBankBlockEntity bank, int energy) {
        //? if >=26.1 {
        /*try (Transaction transaction = Transaction.openRoot()) {
            bank.getNetwork().receiveEnergy(bank.getBlockPos(), null, energy, transaction);
            transaction.commit();
        }
        *///?} else if >=1.20.5 {
        bank.getNetwork().receiveEnergy(bank.getBlockPos(), null, energy, false);
        //?} else {
        /*bank.getExposedEnergyStorage().addEnergy(energy);
        *///?}
    }
}
