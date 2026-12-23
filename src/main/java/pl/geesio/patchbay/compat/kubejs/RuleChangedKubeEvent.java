package pl.geesio.patchbay.compat.kubejs;

import dev.latvian.mods.kubejs.core.LevelKJS;
//? if >=1.20.5
import dev.latvian.mods.kubejs.level.KubeLevelEvent;
//? if <1.20.5
/*import dev.latvian.mods.kubejs.level.LevelEventJS;*/
//? if >=1.20.5
import dev.latvian.mods.kubejs.level.LevelBlock;
//? if <1.20.5
/*import dev.latvian.mods.kubejs.level.BlockContainerJS;*/
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.api.RuleChangedEvent;
import pl.geesio.patchbay.rule.RuleStatus;

import java.util.Locale;

/** Zmiana stanu reguły w skryptach. Stany: disabled, idle, active, overridden, error. */
public class RuleChangedKubeEvent /*? if >=1.20.5 {*/implements KubeLevelEvent/*?} else {*//*extends LevelEventJS*//*?}*/ {
    private final RuleChangedEvent event;

    RuleChangedKubeEvent(RuleChangedEvent event) {
        this.event = event;
    }

    @Override
    public Level getLevel() {
        return event.getLevel();
    }

    /** Szafa. */
    public /*? if >=1.20.5 {*/LevelBlock/*?} else {*//*BlockContainerJS*//*?}*/ getBlock() {
        return ((LevelKJS) event.getLevel()).kjs$getBlock(event.getCabinet());
    }

    /** Numer reguły na liście, od 1. */
    public int getNumber() {
        return event.getIndex() + 1;
    }

    public String getState() {
        return name(event.getStatus().state());
    }

    public String getOldState() {
        return name(event.getOldState());
    }

    /** Ostatni odczyt w jednostce reguły albo null. */
    @Nullable
    public Double getValue() {
        return event.getStatus().value();
    }

    /** Powód braku danych albo null. */
    @Nullable
    public Component getReason() {
        return event.getStatus().reason();
    }

    public Metric getMetric() {
        return event.getRule().metric();
    }

    public Component getMetricName() {
        return ProbeAdapters.name(getMetric());
    }

    private static String name(RuleStatus.State state) {
        return state.name().toLowerCase(Locale.ROOT);
    }
}
