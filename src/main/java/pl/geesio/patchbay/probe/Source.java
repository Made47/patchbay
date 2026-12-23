package pl.geesio.patchbay.probe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import pl.geesio.patchbay.api.Metric;

/** Skąd pochodzi wartość: sonda i to, co ma odczytać. */
public record Source(BlockPos probe, Metric metric) {
    public static final Codec<Source> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.fieldOf("probe").forGetter(Source::probe),
            Metric.CODEC.fieldOf("metric").forGetter(Source::metric)
    ).apply(i, Source::new));

    public static Source read(FriendlyByteBuf buffer) {
        return new Source(buffer.readBlockPos(), Metric.read(buffer));
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(probe);
        metric.write(buffer);
    }

    public Source {
        probe = probe.immutable();
    }
}
