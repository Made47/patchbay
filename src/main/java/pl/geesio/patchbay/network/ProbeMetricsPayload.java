package pl.geesio.patchbay.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.cabinet.CabinetMenu;

import java.util.List;
import java.util.Optional;

/** Serwer -> klient: wartości, które sonda teraz widzi. */
public record ProbeMetricsPayload(int containerId, BlockPos probe, List<Entry> entries) implements CustomPacketPayload {
    public static final Type<ProbeMetricsPayload> TYPE = new Type<>(Patchbay.id("probe_metrics"));

    public record Entry(Metric metric, Optional<Double> amount) {
        public static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                Metric.STREAM_CODEC, Entry::metric,
                ByteBufCodecs.optional(ByteBufCodecs.DOUBLE), Entry::amount,
                Entry::new);
    }

    public static final StreamCodec<ByteBuf, ProbeMetricsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ProbeMetricsPayload::containerId,
            BlockPos.STREAM_CODEC, ProbeMetricsPayload::probe,
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list(CabinetMenu.MAX_METRICS)), ProbeMetricsPayload::entries,
            ProbeMetricsPayload::new);

    @Override
    public Type<ProbeMetricsPayload> type() {
        return TYPE;
    }
}
