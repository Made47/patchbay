package pl.geesio.patchbay.api;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import pl.geesio.patchbay.rule.Rule;
import pl.geesio.patchbay.rule.RuleStatus;
//? if neoforge {
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;
//?}
//? if forge {
/*import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
*///?}
//? if fabric {
/*import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
*///?}

import java.util.function.Consumer;

/**
 * Reguła szafy zmieniła stan, np. zaczęła działać albo straciła dane. Tylko na serwerze, na głównej szynie zdarzeń.
 * Nie dotyczy pierwszego liczenia po wczytaniu świata ani po zmianie reguł.
 */
public class RuleChangedEvent /*? if !fabric {*/extends Event /*?}*/{
    //? if fabric {
    /*public static final Event<Consumer<RuleChangedEvent>> EVENT = EventFactory.createArrayBacked(Consumer.class, listeners -> event -> {
        for (Consumer<RuleChangedEvent> listener : listeners) {
            listener.accept(event);
        }
    });
    *///?}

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

    /** To samo co słuchacz na szynie zdarzeń, ale niezależnie od loadera. */
    public static void listen(Consumer<RuleChangedEvent> listener) {
        //? if neoforge
        NeoForge.EVENT_BUS.addListener(RuleChangedEvent.class, listener);
        //? if forge
        /*MinecraftForge.EVENT_BUS.addListener(listener);*/
        //? if fabric
        /*EVENT.register(listener);*/
    }

    /** Używa tego szafa; inne mody tylko odbierają zdarzenie. */
    public static void post(RuleChangedEvent event) {
        //? if neoforge
        NeoForge.EVENT_BUS.post(event);
        //? if forge
        /*MinecraftForge.EVENT_BUS.post(event);*/
        //? if fabric
        /*EVENT.invoker().accept(event);*/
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
