package pl.geesio.patchbay.gametest;

//? if >=1.20.5 {
import com.enderio.enderio.api.soul.Soul;
import com.enderio.enderio.content.machines.capacitor_bank.CapacitorBankBlockEntity;
import com.enderio.enderio.content.machines.sag_mill.SagMillBlockEntity;
import com.enderio.enderio.content.machines.soul_engine.SoulEngineBlockEntity;
import com.enderio.enderio.foundation.block.entity.PoweredMachineBlockEntity;
//?} else {
/*import com.enderio.machines.common.blockentity.SagMillBlockEntity;
import com.enderio.machines.common.blockentity.SoulEngineBlockEntity;
import com.enderio.machines.common.blockentity.base.PoweredMachineBlockEntity;
import com.enderio.machines.common.blockentity.capacitorbank.CapacitorBankBlockEntity;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
//? if >=26.1 {
/*import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
*///?} else if >=1.20.5 {
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
//?} else {
/*import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
*///?}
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
            installCapacitor(helper);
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

    /** Blaze pali lawę i daje 800 FE co kilkanaście ticków, więc porównanie z buforem jest z dokładnością do jednej porcji. */
    @ModTest(timeoutTicks = 400)
    public static void readsSoulEngine(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, MACHINE, "enderio:soul_engine");
        double[] before = new double[1];
        helper.runAfterDelay(2, () -> {
            CompatTests.assertAmount(helper, MACHINE, PRODUCTION, 0);
            installCapacitor(helper);
            SoulEngineBlockEntity engine = entity(helper, MACHINE, SoulEngineBlockEntity.class);
            //? if >=1.20.5 {
            engine.bindSoul(Soul.of(EntityType.BLAZE));
            //?} else
            /*engine.setEntityType(EntityType.getKey(EntityType.BLAZE));*/
        });
        // paliwo dopiero po ticku, w którym silnik rozpozna duszę
        helper.runAfterDelay(5, () -> addLava(helper));
        helper.runAfterDelay(20, () -> before[0] = CompatTests.amount(helper, MACHINE, STORED));
        helper.runAfterDelay(220, () -> {
            double rate = CompatTests.amount(helper, MACHINE, PRODUCTION);
            double real = CompatTests.amount(helper, MACHINE, STORED) - before[0];
            helper.assertTrue(rate > 0 && Math.abs(real - 200 * rate) <= 800, "produkcja " + rate + ", a przybyło " + real);
            helper.succeed();
        });
    }

    private static void addLava(GameTestHelper helper) {
        //? if >=26.1 {
        /*var tank = helper.getLevel().getCapability(Capabilities.Fluid.BLOCK, helper.absolutePos(MACHINE), Direction.NORTH);
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertTrue(tank.insert(FluidResource.of(Fluids.LAVA), 1000, transaction) > 0, "silnik nie przyjął lawy");
            transaction.commit();
        }
        *///?} else {
        var engine = entity(helper, MACHINE, SoulEngineBlockEntity.class);
        int filled = engine./*? if >=1.20.5 {*/getFluidHandler()/*?} else {*//*getFluidTank()*//*?}*/
                .fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(filled > 0, "silnik nie przyjął lawy");
        //?}
    }

    /** Młyn najpierw nie ma kondensatora, potem energii, a na końcu mieli bruk z leja. */
    @ModTest(timeoutTicks = 400)
    public static void readsMachineStates(GameTestHelper helper) {
        CompatTests.placeWithProbe(helper, MACHINE, "enderio:sag_mill");
        helper.startSequence()
                .thenWaitUntil(() -> CompatTests.assertAmount(helper, MACHINE, state("no_capacitor"), 1))
                .thenExecute(() -> {
                    CompatTests.assertFill(helper, MACHINE, state("progress"), 0, 100);
                    CompatTests.assertUnavailable(helper, MACHINE, state("full_power"));
                    CompatTests.assertUnavailable(helper, MACHINE, state("empty_input"));
                    installCapacitor(helper);
                })
                .thenWaitUntil(() -> CompatTests.assertAmount(helper, MACHINE, state("no_capacitor"), 0))
                .thenExecute(() -> {
                    CompatTests.assertAmount(helper, MACHINE, state("no_power"), 1);
                    CompatTests.assertAmount(helper, MACHINE, state("active"), 0);
                    CompatTests.assertAmount(helper, MACHINE, state("redstone"), 0);
                    var energy = entity(helper, MACHINE, SagMillBlockEntity.class).getEnergyStorage();
                    energy./*? if >=26.1 {*//*add(20_000, null)*//*?} else {*/addEnergy(20_000)/*?}*/;
                    BlockPos hopper = MACHINE.west();
                    helper.setBlock(hopper, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
                    entity(helper, hopper, HopperBlockEntity.class).setItem(0, new ItemStack(Items.COBBLESTONE, 4));
                })
                .thenWaitUntil(() -> {
                    CompatTests.assertAmount(helper, MACHINE, state("active"), 1);
                    double progress = CompatTests.amount(helper, MACHINE, state("progress"));
                    helper.assertTrue(progress > 5 && progress < 100, "postęp: " + progress);
                    CompatTests.assertAmount(helper, MACHINE, state("no_power"), 0);
                    CompatTests.assertAmount(helper, MACHINE, state("full_output"), 0);
                })
                .thenSucceed();
    }

    private static Metric state(String key) {
        return CompatTests.metric("enderio_machine", key);
    }

    private static void installCapacitor(GameTestHelper helper) {
        ItemStack capacitor = CompatTests.stack("enderio:basic_capacitor");
        BlockPos pos = helper.absolutePos(MACHINE);
        entity(helper, MACHINE, PoweredMachineBlockEntity.class).tryItemInstall(capacitor, new UseOnContext(
                helper.getLevel(), null, InteractionHand.MAIN_HAND, capacitor,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false)));
        helper.assertTrue(capacitor.isEmpty(), "maszyna nie przyjęła kondensatora");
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
