package pl.geesio.patchbay.probe;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.device.ProbeBlock;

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
        BlockState state = level.getBlockState(probePos);
        if (!(state.getBlock() instanceof ProbeBlock)) {
            return unavailable("probe_missing");
        }
        BlockPos machine = DeviceBlock.supportPos(probePos, state);
        if (!level.isLoaded(machine)) {
            return unavailable("not_loaded");
        }
        return ProbeAdapters.read(new ProbeContext(level, machine, state.getValue(DeviceBlock.FACING)), metric);
    }

    private static Reading unavailable(String key) {
        return new Reading.Unavailable(Component.translatable("status.patchbay." + key));
    }
}
