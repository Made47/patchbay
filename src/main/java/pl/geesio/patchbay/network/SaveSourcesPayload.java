package pl.geesio.patchbay.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.device.MonitorMenu;
import pl.geesio.patchbay.probe.Source;

import java.util.List;

/** Klient -> serwer: wartości, które ma pokazywać monitor. */
public record SaveSourcesPayload(int containerId, List<Source> sources) implements CustomPacketPayload {
    public static final Type<SaveSourcesPayload> TYPE = new Type<>(Patchbay.id("save_sources"));
    public static final StreamCodec<ByteBuf, SaveSourcesPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SaveSourcesPayload::containerId,
            MonitorMenu.SOURCES_CODEC, SaveSourcesPayload::sources,
            SaveSourcesPayload::new);

    @Override
    public Type<SaveSourcesPayload> type() {
        return TYPE;
    }
}
