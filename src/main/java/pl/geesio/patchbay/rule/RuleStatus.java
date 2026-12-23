package pl.geesio.patchbay.rule;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Wyjaśnia, co reguła teraz robi.
 *
 * @param value  ostatni odczyt w jednostce reguły albo null
 * @param reason powód błędu, tylko dla {@link State#ERROR}
 */
public record RuleStatus(State state, @Nullable Double value, @Nullable Component reason) {
    public enum State {
        /** Wyłączona przez gracza. */
        DISABLED,
        /** Warunek niespełniony. */
        IDLE,
        /** Spełniona i decyduje o przekaźniku. */
        ACTIVE,
        /** Spełniona, ale o przekaźniku decyduje wyższa reguła. */
        OVERRIDDEN,
        /** Brak danych. */
        ERROR
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, RuleStatus> STREAM_CODEC = StreamCodec.composite(
            NeoForgeStreamCodecs.enumCodec(State.class), RuleStatus::state,
            ByteBufCodecs.optional(ByteBufCodecs.DOUBLE), status -> Optional.ofNullable(status.value()),
            ComponentSerialization.OPTIONAL_STREAM_CODEC, status -> Optional.ofNullable(status.reason()),
            (state, value, reason) -> new RuleStatus(state, value.orElse(null), reason.orElse(null)));

    static RuleStatus error(String key) {
        return error(Component.translatable("status.patchbay." + key));
    }

    static RuleStatus error(Component reason) {
        return new RuleStatus(State.ERROR, null, reason);
    }
}
