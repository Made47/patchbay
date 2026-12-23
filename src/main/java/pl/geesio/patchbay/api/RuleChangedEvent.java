package pl.geesio.patchbay.api;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.Event;
import pl.geesio.patchbay.rule.Rule;
import pl.geesio.patchbay.rule.RuleStatus;

/**
 * Reguła szafy zmieniła stan, np. zaczęła działać albo straciła dane. Tylko na serwerze, na głównej szynie zdarzeń.
 * Nie dotyczy pierwszego liczenia po wczytaniu świata ani po zmianie reguł.
 */
public class RuleChangedEvent extends Event {
    private final ServerLevel level;
    private final BlockPos cabinet;
    private final int index;
    private final Rule rule;
    private final RuleStatus.State oldState;
    private final RuleStatus status;

    public RuleChangedEvent(ServerLevel level, BlockPos cabinet, int index, Rule rule,
                            RuleStatus.State oldState, RuleStatus status) {
        this.level = level;
        this.cabinet = cabinet;
        this.index = index;
        this.rule = rule;
        this.oldState = oldState;
        this.status = status;
    }

    public ServerLevel getLevel() {
        return level;
    }

    public BlockPos getCabinet() {
        return cabinet;
    }

    /** Miejsce na liście reguł, od 0. */
    public int getIndex() {
        return index;
    }

    public Rule getRule() {
        return rule;
    }

    public RuleStatus.State getOldState() {
        return oldState;
    }

    public RuleStatus getStatus() {
        return status;
    }
}
