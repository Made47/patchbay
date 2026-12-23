package pl.geesio.patchbay.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import pl.geesio.patchbay.Patchbay;

/** Klient -> serwer: prośba o wartości widziane przez sondę. */
public record RequestMetricsPayload(int containerId, BlockPos probe) implements CustomPacketPayload {
    public static final Type<RequestMetricsPayload> TYPE = new Type<>(Patchbay.id("request_metrics"));
    public static final StreamCodec<ByteBuf, RequestMetricsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RequestMetricsPayload::containerId,
            BlockPos.STREAM_CODEC, RequestMetricsPayload::probe,
            RequestMetricsPayload::new);

    @Override
    public Type<RequestMetricsPayload> type() {
        return TYPE;
    }
}
