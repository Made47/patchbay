package pl.geesio.patchbay.client;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.rule.Rule;
import pl.geesio.patchbay.rule.Rule.Comparison;
import pl.geesio.patchbay.rule.Rule.Unit;

/** Reguła w trakcie edycji: może być niepełna, a liczby są jeszcze tekstem. */
final class RuleDraft {
    /** Reguła, którą zastąpi zapis, albo null dla nowej. */
    @Nullable
    final Rule original;

    @Nullable
    BlockPos probe;
    @Nullable
    Metric metric;
    Comparison comparison = Comparison.LESS;
    Unit unit = Unit.AMOUNT;
    String threshold = "";
    /** Puste oznacza ten sam próg. */
    String stop = "";
    @Nullable
    BlockPos relay;
    boolean turnOn = true;

    RuleDraft(@Nullable Rule original) {
        this.original = original;
        if (original != null) {
            probe = original.probe();
            metric = original.metric();
            comparison = original.comparison();
            unit = original.unit();
            threshold = RuleText.number(original.threshold());
            stop = original.stop() == original.threshold() ? "" : RuleText.number(original.stop());
            relay = original.relay();
            turnOn = original.turnOn();
        }
    }

    /** Czego brakuje, żeby zapisać regułę, albo null, jeśli jest kompletna. */
    @Nullable
    Component problem() {
        if (probe == null) {
            return Component.translatable("gui.patchbay.choose_probe");
        }
        if (metric == null) {
            return Component.translatable("gui.patchbay.choose_metric");
        }
        Double limit = parse(threshold);
        if (limit == null) {
            return Component.translatable("gui.patchbay.enter_threshold");
        }
        double end = stopOr(limit);
        if (comparison == Comparison.LESS ? end < limit : end > limit) {
            return Component.translatable(comparison == Comparison.LESS
                    ? "gui.patchbay.bad_stop.less" : "gui.patchbay.bad_stop.greater");
        }
        return relay == null ? Component.translatable("gui.patchbay.choose_relay") : null;
    }

    /** Wywołuj tylko, gdy {@link #problem} zwraca null. */
    Rule toRule() {
        double limit = parse(threshold);
        return new Rule(original == null || original.enabled(), probe, metric, comparison, unit,
                limit, stopOr(limit), relay, turnOn);
    }

    private double stopOr(double limit) {
        Double value = parse(stop);
        return value == null ? limit : value;
    }

    /** Czy tekst może być liczbą, także niedokończoną. Przecinek działa jak kropka. */
    static boolean isNumberInput(String text) {
        return text.matches("\\d{0,12}([.,]\\d{0,2})?");
    }

    @Nullable
    private static Double parse(String text) {
        try {
            return Double.valueOf(text.replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
