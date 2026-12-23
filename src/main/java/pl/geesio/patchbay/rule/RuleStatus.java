package pl.geesio.patchbay.rule;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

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

    static RuleStatus error(String key) {
        return error(Component.translatable("status.patchbay." + key));
    }

    static RuleStatus error(Component reason) {
        return new RuleStatus(State.ERROR, null, reason);
    }
}
