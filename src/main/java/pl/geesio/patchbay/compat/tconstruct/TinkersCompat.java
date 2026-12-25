package pl.geesio.patchbay.compat.tconstruct;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.gametest.TestRegistry;
import pl.geesio.patchbay.gametest.TinkersTests;
import pl.geesio.patchbay.platform.Storages;
import pl.geesio.patchbay.probe.FluidAdapter;
import slimeknights.tconstruct.smeltery.block.entity.component.DuctBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.component.SmelteryComponentBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.component.SmelteryInputOutputBlockEntity.SmelteryFluidIO;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Integracja z Tinkers' Construct i jego portem Neo Tinkers', które mają te same klasy.
 * Tej klasy wolno dotknąć tylko wtedy, gdy ten mod jest zainstalowany.
 */
public final class TinkersCompat {
    private TinkersCompat() {}

    public static void init() {
        ProbeAdapters.register(new SmelteryAdapter());
        FluidAdapter.addSource(TinkersCompat::fluids);
        TestRegistry.add(TinkersTests.class);
    }

    /** Piec, do którego należy kontroler albo inny blok ukończonej konstrukcji. */
    @Nullable
    static HeatingStructureBlockEntity structure(ProbeContext context) {
        BlockEntity entity = context.level().getBlockEntity(context.pos());
        if (entity instanceof HeatingStructureBlockEntity controller) {
            return controller;
        }
        BlockPos master = entity instanceof SmelteryComponentBlockEntity part ? part.getMasterPos() : null;
        return master != null && context.level().isLoaded(master)
                && context.level().getBlockEntity(master) instanceof HeatingStructureBlockEntity controller
                && controller.getStructure() != null ? controller : null;
    }

    /**
     * Zbiornik pieca z prawdziwą pojemnością: standardowe API dolicza wolne miejsce osobno do każdego płynu.
     * Kontroler w ogóle nie udostępnia płynów przez to API.
     */
    @Nullable
    private static List<Storages.Tank> fluids(ProbeContext context) {
        BlockEntity entity = context.level().getBlockEntity(context.pos());
        if (!(entity instanceof HeatingStructureBlockEntity) && !(entity instanceof SmelteryFluidIO)) {
            return null;
        }
        HeatingStructureBlockEntity controller = structure(context);
        if (controller == null) {
            return null;
        }
        var tank = controller.getTank();
        List<Storages.Tank> tanks = new ArrayList<>();
        tanks.add(new Storages.Tank(null, 0, tank.getCapacity()));
        for (var stack : tank.getFluids()) {
            // duct przepuszcza tylko płyn wybrany w swoim oknie
            if (!(entity instanceof DuctBlockEntity duct) || duct.getItemHandler().getFluid().getFluid() == stack.getFluid()) {
                tanks.add(new Storages.Tank(stack.getFluid(), stack.getAmount(), 0));
            }
        }
        return tanks;
    }
}
