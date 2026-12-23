package pl.geesio.patchbay.rule;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import pl.geesio.patchbay.platform.Wire;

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

    public static RuleStatus read(FriendlyByteBuf buffer) {
        return new RuleStatus(buffer.readEnum(State.class), buffer.readBoolean() ? buffer.readDouble() : null,
                buffer.readBoolean() ? Wire.readText(buffer) : null);
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(state);
        buffer.writeBoolean(value != null);
        if (value != null) {
            buffer.writeDouble(value);
        }
        buffer.writeBoolean(reason != null);
        if (reason != null) {
            Wire.writeText(buffer, reason);
        }
    }

    static RuleStatus error(String key) {
        return error(Component.translatable("status.patchbay." + key));
    }

    static RuleStatus error(Component reason) {
        return new RuleStatus(State.ERROR, null, reason);
    }
}
