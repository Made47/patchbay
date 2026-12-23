package pl.geesio.patchbay.probe;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.device.ProbeBlock;

import java.util.List;

/** Odczyt przez sondę stojącą w świecie. Nigdy nie ładuje chunków. */
public final class Probes {
    private Probes() {}

    public static void registerBuiltIn() {
        ProbeAdapters.register(ItemAdapter.INSTANCE);
        ProbeAdapters.register(FluidAdapter.INSTANCE);
        ProbeAdapters.register(EnergyAdapter.INSTANCE);
    }

    public static Reading read(ServerLevel level, BlockPos probePos, Metric metric) {
        if (!level.isLoaded(probePos)) {
            return unavailable("not_loaded");
        }
        if (!(level.getBlockState(probePos).getBlock() instanceof ProbeBlock)) {
            return unavailable("probe_missing");
        }
        ProbeContext context = context(level, probePos);
        return context == null ? unavailable("not_loaded") : ProbeAdapters.read(context, metric);
    }

    /** Wszystko, co sonda teraz widzi. Pusta lista, gdy sondy nie ma lub chunk nie jest załadowany. */
    public static List<Metric> metrics(ServerLevel level, BlockPos probePos) {
        ProbeContext context = context(level, probePos);
        return context == null ? List.of() : ProbeAdapters.metrics(context);
    }

    @Nullable
    private static ProbeContext context(ServerLevel level, BlockPos probePos) {
        if (!level.isLoaded(probePos)) {
            return null;
        }
        BlockState state = level.getBlockState(probePos);
        if (!(state.getBlock() instanceof ProbeBlock)) {
            return null;
        }
        BlockPos machine = DeviceBlock.supportPos(probePos, state);
        return level.isLoaded(machine) ? new ProbeContext(level, machine, state.getValue(DeviceBlock.FACING)) : null;
    }

    private static Reading unavailable(String key) {
        return new Reading.Unavailable(Component.translatable("status.patchbay." + key));
    }
}
