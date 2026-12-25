package pl.geesio.patchbay.compat.enderio;

//? if >=1.20.5 {
import com.enderio.enderio.content.machines.soul_engine.SoulEngineBlockEntity;
import com.enderio.enderio.content.machines.stirling_generator.StirlingGeneratorBlockEntity;
import com.enderio.enderio.foundation.block.entity.MachineBlockEntity;
import com.enderio.enderio.foundation.block.entity.PoweredMachineBlockEntity;
import com.enderio.enderio.foundation.state.MachineState;
//?} else {
/*import com.enderio.machines.common.block.ProgressMachineBlock;
import com.enderio.machines.common.blockentity.CreativePowerBlockEntity;
import com.enderio.machines.common.blockentity.MachineState;
import com.enderio.machines.common.blockentity.PrimitiveAlloySmelterBlockEntity;
import com.enderio.machines.common.blockentity.SoulEngineBlockEntity;
import com.enderio.machines.common.blockentity.StirlingGeneratorBlockEntity;
import com.enderio.machines.common.blockentity.base.MachineBlockEntity;
import com.enderio.machines.common.blockentity.base.PoweredMachineBlockEntity;
import com.enderio.machines.common.blockentity.capacitorbank.CapacitorBankBlockEntity;
import com.enderio.machines.common.blockentity.solar.SolarPanelBlockEntity;
*///?}
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.probe.CapabilityAdapter;

import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Postęp pracy maszyn Ender IO i ich stany, te same, które maszyna pokazuje w swoim oknie. Stan to 1 (tak) albo 0 (nie). */
final class MachineAdapter extends CapabilityAdapter<MachineBlockEntity> {
    private static final String PROGRESS = "progress";
    private static final String ACTIVE = "active";
    private static final String NO_POWER = "no_power";
    private static final String NO_CAPACITOR = "no_capacitor";
    private static final String EMPTY_INPUT = "empty_input";
    private static final String FULL_OUTPUT = "full_output";
    private static final String FULL_POWER = "full_power";
    private static final String REDSTONE = "redstone";

    private static final Map<String, MachineState> STATES = Map.of(
            ACTIVE, MachineState.ACTIVE,
            NO_POWER, MachineState.NO_POWER,
            NO_CAPACITOR, MachineState.NO_CAPACITOR,
            EMPTY_INPUT, MachineState.EMPTY_INPUT,
            FULL_OUTPUT, MachineState.FULL_OUTPUT,
            FULL_POWER, MachineState.FULL_POWER,
            REDSTONE, MachineState.REDSTONE);

    /** Maszyny nie mają wspólnego typu z postępem, a tylko metody o tej samej nazwie. */
    private static final ClassValue<Method> CRAFTING = progressMethod("getCraftingProgress");
    private static final ClassValue<Method> SPAWNING = progressMethod("getSpawnProgress");

    MachineAdapter() {
        super("enderio_machine");
    }

    private static ClassValue<Method> progressMethod(String name) {
        return new ClassValue<>() {
            @Nullable
            @Override
            protected Method computeValue(Class<?> type) {
                try {
                    return type.getMethod(name);
                } catch (NoSuchMethodException e) {
                    return null;
                }
            }
        };
    }

    @Nullable
    private static Method progress(MachineBlockEntity machine) {
        Method crafting = CRAFTING.get(machine.getClass());
        return crafting != null ? crafting : SPAWNING.get(machine.getClass());
    }

    @Nullable
    @Override
    protected MachineBlockEntity find(ProbeContext context, @Nullable Direction side) {
        if (!(context.level().getBlockEntity(context.pos()) instanceof MachineBlockEntity machine)) {
            return null;
        }
        //? if <1.20.5 {
        /*if (machine instanceof SolarPanelBlockEntity || machine instanceof CapacitorBankBlockEntity
                || machine instanceof CreativePowerBlockEntity) {
            return null; // tu to też maszyny, ale nie mają stanów
        }
        *///?}
        return machine instanceof PoweredMachineBlockEntity || progress(machine) != null ? machine : null;
    }

    /**
     * Tylko stany, które dana maszyna naprawdę ustawia; pozostałe pokazywałyby zawsze 0.
     * Brak wsadu jest pewny tylko w generatorze: maszyny z przepisami nie zgłaszają go, gdy wsad się po prostu skończy.
     */
    @Override
    protected Set<String> keys(MachineBlockEntity machine) {
        Set<String> keys = new LinkedHashSet<>();
        boolean stirling = machine instanceof StirlingGeneratorBlockEntity;
        boolean generator = stirling || machine instanceof SoulEngineBlockEntity;
        if (progress(machine) != null) {
            keys.add(PROGRESS);
        }
        //? if <1.20.5
        /*if (machine.getBlockState().hasProperty(ProgressMachineBlock.POWERED))*/
        keys.add(ACTIVE);
        if (machine instanceof PoweredMachineBlockEntity powered) {
            if (!generator/*? if <1.20.5 {*//* && !(machine instanceof PrimitiveAlloySmelterBlockEntity)*//*?}*/) {
                keys.add(NO_POWER);
            }
            if (powered./*? if >=1.20.5 {*/supportsCapacitor()/*?} else {*//*requiresCapacitor()*//*?}*/) {
                keys.add(NO_CAPACITOR);
            }
        }
        if (stirling) {
            keys.add(EMPTY_INPUT);
        }
        if (CRAFTING.get(machine.getClass()) != null) {
            keys.add(FULL_OUTPUT);
        }
        if (generator) {
            keys.add(FULL_POWER);
        }
        keys.add(REDSTONE);
        return keys;
    }

    @Nullable
    @Override
    public Reading.Value read(MachineBlockEntity machine, String key) {
        if (!keys(machine).contains(key)) {
            return null;
        }
        if (key.equals(PROGRESS)) {
            return new Reading.Value(percent(machine), 100);
        }
        boolean state = machine.getMachineStates().contains(STATES.get(key));
        if (key.equals(FULL_OUTPUT)) {
            state &= percent(machine) > 0; // maszyna nie kasuje tego stanu, gdy ktoś wyjmie wsad
        }
        return new Reading.Value(state ? 1 : 0, 0);
    }

    private static double percent(MachineBlockEntity machine) {
        try {
            float progress = (float) progress(machine).invoke(machine);
            return progress > 0 ? 100.0 * Math.min(progress, 1) : 0; // świeże zadanie ma 0/0, czyli NaN
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Nieznana wersja Ender IO", e);
        }
    }

    @Override
    public Component name(Metric metric) {
        return Component.translatable("metric.patchbay.enderio_machine." + metric.key());
    }
}
