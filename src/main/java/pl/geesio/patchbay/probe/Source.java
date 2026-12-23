package pl.geesio.patchbay.probe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import pl.geesio.patchbay.api.Metric;

/** Skąd pochodzi wartość: sonda i to, co ma odczytać. */
public record Source(BlockPos probe, Metric metric) {
    public static final Codec<Source> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.fieldOf("probe").forGetter(Source::probe),
            Metric.CODEC.fieldOf("metric").forGetter(Source::metric)
    ).apply(i, Source::new));

    public static final StreamCodec<ByteBuf, Source> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, Source::probe,
            Metric.STREAM_CODEC, Source::metric,
            Source::new);

    public Source {
        probe = probe.immutable();
    }
}
