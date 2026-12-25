package pl.geesio.patchbay.compat.tconstruct;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.probe.CapabilityAdapter;
import slimeknights.tconstruct.smeltery.block.controller.ControllerBlock;
import slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.AlloyerBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.module.MeltingModuleInventory;

import java.util.LinkedHashSet;
import java.util.Set;

/** Praca pieców (Smeltery, Foundry), Meltera i Alloyera oraz stygnięcie odlewów. Stan to 1 (tak) albo 0 (nie). */
final class SmelteryAdapter extends CapabilityAdapter<BlockEntity> {
    private static final String STRUCTURE = "structure";
    private static final String HEATING = "heating";
    private static final String TEMPERATURE = "temperature";
    private static final String MELTING = "melting";
    private static final String CASTING = "casting";

    SmelteryAdapter() {
        super("smeltery");
    }

    @Nullable
    @Override
    protected BlockEntity find(ProbeContext context, @Nullable Direction side) {
        HeatingStructureBlockEntity controller = TinkersCompat.structure(context);
        if (controller != null) {
            return controller;
        }
        BlockEntity entity = context.level().getBlockEntity(context.pos());
        return entity instanceof MelterBlockEntity || entity instanceof AlloyerBlockEntity
                || entity instanceof CastingBlockEntity ? entity : null;
    }

    @Override
    protected Set<String> keys(BlockEntity machine) {
        if (machine instanceof CastingBlockEntity) {
            return Set.of(CASTING);
        }
        Set<String> keys = new LinkedHashSet<>();
        if (machine instanceof HeatingStructureBlockEntity) {
            keys.add(STRUCTURE);
        }
        keys.add(HEATING);
        keys.add(TEMPERATURE);
        if (items(machine) != null) {
            keys.add(MELTING);
        }
        return keys;
    }

    @Nullable
    @Override
    public Reading.Value read(BlockEntity machine, String key) {
        if (!keys(machine).contains(key)) {
            return null;
        }
        return switch (key) {
            case STRUCTURE -> new Reading.Value(is(machine, ControllerBlock.IN_STRUCTURE) ? 1 : 0, 0);
            case HEATING -> new Reading.Value(heating(machine) ? 1 : 0, 0);
            // po wypaleniu paliwa maszyna pamięta jego temperaturę
            case TEMPERATURE -> new Reading.Value(heating(machine) ? temperature(machine) : 0, 0);
            case MELTING -> new Reading.Value(melting(items(machine)), 100);
            default -> new Reading.Value(casting((CastingBlockEntity) machine), 100);
        };
    }

    /** Ze stanu bloku, bo licznik paliwa spada na chwilę do zera przy każdym dobieraniu paliwa. */
    private static boolean heating(BlockEntity machine) {
        return is(machine, ControllerBlock.IN_STRUCTURE) && is(machine, ControllerBlock.ACTIVE);
    }

    private static boolean is(BlockEntity machine, BooleanProperty property) {
        BlockState state = machine.getBlockState();
        return state.hasProperty(property) && state.getValue(property);
    }

    private static int temperature(BlockEntity machine) {
        if (machine instanceof HeatingStructureBlockEntity controller) {
            return controller.getFuelModule().getTemperature();
        }
        return machine instanceof MelterBlockEntity melter ? melter.getFuelModule().getTemperature()
                : ((AlloyerBlockEntity) machine).getFuelModule().getTemperature();
    }

    @Nullable
    private static MeltingModuleInventory items(BlockEntity machine) {
        if (machine instanceof HeatingStructureBlockEntity controller) {
            return controller.getMeltingInventory();
        }
        return machine instanceof MelterBlockEntity melter ? melter.getItemHandler() : null;
    }

    /** Średnia ze wszystkich topionych przedmiotów. Ujemny czas znaczy: gotowy, ale nie ma miejsca na płyn. */
    private static double melting(MeltingModuleInventory items) {
        double sum = 0;
        int count = 0;
        for (int slot = 0; slot < items.getSlots(); slot++) {
            int required = items.getRequiredTime(slot);
            if (required > 0 && !items.getStackInSlot(slot).isEmpty()) {
                int time = items.getCurrentTime(slot);
                sum += time == -1 ? 1 : Math.min(1, Math.max(0, time) / (double) required);
                count++;
            }
        }
        return count == 0 ? 0 : 100 * sum / count;
    }

    private static double casting(CastingBlockEntity table) {
        int time = table.getCoolingTime();
        return time <= 0 ? 0 : 100.0 * Math.min(table.getTimer(), time) / time;
    }

    @Override
    public Component name(Metric metric) {
        return Component.translatable("metric.patchbay.smeltery." + metric.key());
    }
}
