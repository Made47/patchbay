package pl.geesio.patchbay.compat.kubejs;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.probe.Probes;

import java.util.List;

/** Obiekt {@code Patchbay} w skryptach. */
public interface PatchbayBinding {
    /** Odczyt sondy stojącej na podanej pozycji albo null, gdy nie ma danych. */
    @Nullable
    static Double read(ServerLevel level, BlockPos probe, ResourceLocation adapter, String key) {
        return Probes.read(level, probe, new Metric(adapter, key)) instanceof Reading.Value value ? value.amount() : null;
    }

    /** Wszystko, co sonda teraz widzi. */
    static List<Metric> metrics(ServerLevel level, BlockPos probe) {
        return Probes.metrics(level, probe);
    }
}
