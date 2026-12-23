package pl.geesio.patchbay.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.rule.Rule;

import java.util.List;

/** Klient -> serwer: nowa lista reguł. {@code revision} to wersja, na podstawie której powstała. */
public record SaveRulesPayload(int containerId, int revision, List<Rule> rules) implements CustomPacketPayload {
    public static final Type<SaveRulesPayload> TYPE = new Type<>(Patchbay.id("save_rules"));
    public static final StreamCodec<ByteBuf, SaveRulesPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SaveRulesPayload::containerId,
            ByteBufCodecs.VAR_INT, SaveRulesPayload::revision,
            Rule.LIST_STREAM_CODEC, SaveRulesPayload::rules,
            SaveRulesPayload::new);

    @Override
    public Type<SaveRulesPayload> type() {
        return TYPE;
    }
}
