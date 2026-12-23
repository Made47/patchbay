package pl.geesio.patchbay.rule;

import net.minecraft.core.BlockPos;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.probe.Readings;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Liczy reguły od góry do dołu, bez dotykania świata. O przekaźniku decyduje pierwsza reguła, która jest spełniona
 * albo nie ma danych. Brak danych wyłącza przekaźnik, żeby maszyna nie pracowała w ciemno.
 */
public final class RuleEngine {
    private RuleEngine() {}

    /**
     * @param statuses po jednym na regułę, w tej samej kolejności
     * @param met      reguły spełnione; trzeba je podać przy następnym liczeniu
     * @param powered  przekaźniki, które mają być włączone; wszystkie inne mają być wyłączone
     */
    public record Outcome(List<RuleStatus> statuses, Set<Rule> met, Set<BlockPos> powered) {}

    /** @param relays dostępne przekaźniki */
    public static Outcome evaluate(List<Rule> rules, Set<Rule> previouslyMet, Set<BlockPos> relays,
                                   Readings readings) {
        List<RuleStatus> statuses = new ArrayList<>(rules.size());
        Set<Rule> met = new HashSet<>();
        Set<BlockPos> decided = new HashSet<>();
        Set<BlockPos> powered = new HashSet<>();

        for (Rule rule : rules) {
            boolean wasMet = previouslyMet.contains(rule);
            RuleStatus status = check(rule, wasMet, relays, readings);
            // po chwilowej utracie danych reguła wraca do stanu sprzed przerwy
            if (status.state() == RuleStatus.State.ACTIVE || status.state() == RuleStatus.State.ERROR && wasMet) {
                met.add(rule);
            }
            if (status.state() == RuleStatus.State.ACTIVE) {
                if (!decided.add(rule.relay())) {
                    status = new RuleStatus(RuleStatus.State.OVERRIDDEN, status.value(), null);
                } else if (rule.turnOn()) {
                    powered.add(rule.relay());
                }
            } else if (status.state() == RuleStatus.State.ERROR) {
                decided.add(rule.relay());
            }
            statuses.add(status);
        }
        return new Outcome(List.copyOf(statuses), Set.copyOf(met), Set.copyOf(powered));
    }

    private static RuleStatus check(Rule rule, boolean wasMet, Set<BlockPos> relays, Readings readings) {
        if (!rule.enabled()) {
            return new RuleStatus(RuleStatus.State.DISABLED, null, null);
        }
        if (!relays.contains(rule.relay())) {
            return RuleStatus.error("relay_missing");
        }
        return switch (readings.get(rule.source())) {
            case Reading.Unavailable unavailable -> RuleStatus.error(unavailable.reason());
            case Reading.Value value -> {
                double current = value.amount();
                if (rule.unit() == Rule.Unit.PERCENT) {
                    if (value.capacity() <= 0) {
                        yield RuleStatus.error("no_capacity");
                    }
                    current = 100 * current / value.capacity();
                }
                yield new RuleStatus(rule.isMet(current, wasMet) ? RuleStatus.State.ACTIVE : RuleStatus.State.IDLE,
                        current, null);
            }
        };
    }
}
