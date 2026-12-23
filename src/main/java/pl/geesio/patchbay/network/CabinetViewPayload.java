package pl.geesio.patchbay.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.cabinet.CabinetView;

/** Serwer -> klient: aktualny stan szafy, z której korzysta otwarte okno. {@code reset} cofa zmiany, których serwer nie przyjął. */
public record CabinetViewPayload(int containerId, boolean reset, CabinetView view) implements CustomPacketPayload {
    public static final Type<CabinetViewPayload> TYPE = new Type<>(Patchbay.id("cabinet_view"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CabinetViewPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CabinetViewPayload::containerId,
            ByteBufCodecs.BOOL, CabinetViewPayload::reset,
            CabinetView.STREAM_CODEC, CabinetViewPayload::view,
            CabinetViewPayload::new);

    @Override
    public Type<CabinetViewPayload> type() {
        return TYPE;
    }
}
