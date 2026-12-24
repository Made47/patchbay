package pl.geesio.patchbay.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.cabinet.CabinetView;
import pl.geesio.patchbay.rule.Rule;
import pl.geesio.patchbay.rule.RuleStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** Opisy reguł i urządzeń dla gracza. */
final class RuleText {
    private RuleText() {}

    /** Do dwóch miejsc po przecinku, bez zbędnych zer i zapisu wykładniczego. */
    static String number(double value) {
        BigDecimal rounded = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
        return rounded.signum() == 0 ? "0" : rounded.stripTrailingZeros().toPlainString();
    }

    /** Skrót dla ciasnych miejsc, np. 12.3k. Ucina zamiast zaokrąglać, żeby nie zawyżać stanu. */
    static String compact(double value) {
        if (Math.abs(value) < 10_000) {
            return number(value);
        }
        String[] suffixes = {"k", "M", "G", "T", "P", "E"};
        double scaled = value / 1000;
        int suffix = 0;
        while (Math.abs(scaled) >= 1000 && suffix < suffixes.length - 1) {
            scaled /= 1000;
            suffix++;
        }
        return BigDecimal.valueOf(scaled).setScale(1, RoundingMode.DOWN).stripTrailingZeros().toPlainString()
                + suffixes[suffix];
    }

    private static String withUnit(double value, Rule.Unit unit) {
        return number(value) + (unit == Rule.Unit.PERCENT ? "%" : "");
    }

    /** Tekst przycięty wielokropkiem do podanej szerokości. */
    static String fit(Font font, Component text, int width) {
        String full = text.getString();
        return font.width(full) <= width ? full
                : font.plainSubstrByWidth(full, width - font.width("...")) + "...";
    }

    static Component machine(@Nullable CabinetView.Device device) {
        return device == null || device.machine() == Blocks.AIR
                ? Component.translatable("gui.patchbay.unknown_device") : device.machine().getName();
    }

    static ItemStack machineIcon(@Nullable CabinetView.Device device) {
        return device == null ? ItemStack.EMPTY : new ItemStack(device.machine());
    }

    static Component position(BlockPos pos) {
        return Component.literal(pos.toShortString());
    }

    /** Np. „Skrzynia: Sztabka żelaza < 1000”. */
    static Component condition(Rule rule, CabinetView view) {
        return Component.empty().append(machine(view.device(rule.probe()))).append(": ")
                .append(ProbeAdapters.name(rule.metric()))
                .append(rule.comparison() == Rule.Comparison.LESS ? " < " : " > ")
                .append(withUnit(rule.threshold(), rule.unit()));
    }

    /** Np. „→ Piec: włącz (stop 1500)”. */
    static Component action(Rule rule, CabinetView view) {
        var text = Component.literal("→ ").append(machine(view.device(rule.relay()))).append(": ")
                .append(Component.translatable(rule.turnOn() ? "gui.patchbay.turn_on" : "gui.patchbay.turn_off"));
        return rule.stop() == rule.threshold() ? text
                : text.append(" (stop " + withUnit(rule.stop(), rule.unit()) + ")");
    }

    static Component status(Rule rule, @Nullable RuleStatus status) {
        if (status == null) {
            return Component.literal("...").withStyle(ChatFormatting.DARK_GRAY);
        }
        Object detail = status.state() == RuleStatus.State.ERROR ? status.reason()
                : status.value() == null ? "" : withUnit(status.value(), rule.unit());
        String key = "gui.patchbay.state." + status.state().name().toLowerCase(Locale.ROOT);
        return Component.translatable(key, detail);
    }

    static int statusColor(@Nullable RuleStatus status) {
        if (status == null) {
            return 0xFF707070;
        }
        return switch (status.state()) {
            case ACTIVE -> 0xFF1E7B34;
            case ERROR -> 0xFFB3261E;
            case OVERRIDDEN -> 0xFF8A5A00;
            case IDLE, DISABLED -> 0xFF606060;
        };
    }
}
