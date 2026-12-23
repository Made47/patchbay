package pl.geesio.patchbay.rule;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.StringRepresentable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.platform.Wire;
import pl.geesio.patchbay.probe.Source;

import java.util.List;
import java.util.Locale;

/**
 * Reguła: GDY wartość z sondy przekroczy próg, TO ustaw przekaźnik, STOP przy drugim progu.
 *
 * @param threshold próg włączenia reguły
 * @param stop      próg wyłączenia; nie może leżeć „przed" progiem włączenia, więc w razie potrzeby jest z nim równany
 * @param turnOn    true = włącz przekaźnik, false = trzymaj go wyłączonym mimo niższych reguł
 */
public record Rule(boolean enabled, BlockPos probe, Metric metric, Comparison comparison, Unit unit,
                   double threshold, double stop, BlockPos relay, boolean turnOn) {

    public enum Comparison implements StringRepresentable {
        LESS, GREATER;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Unit implements StringRepresentable {
        AMOUNT, PERCENT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final Codec<Rule> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.fieldOf("enabled").forGetter(Rule::enabled),
            BlockPos.CODEC.fieldOf("probe").forGetter(Rule::probe),
            Metric.CODEC.fieldOf("metric").forGetter(Rule::metric),
            StringRepresentable.fromEnum(Comparison::values).fieldOf("comparison").forGetter(Rule::comparison),
            StringRepresentable.fromEnum(Unit::values).fieldOf("unit").forGetter(Rule::unit),
            Codec.DOUBLE.fieldOf("threshold").forGetter(Rule::threshold),
            Codec.DOUBLE.fieldOf("stop").forGetter(Rule::stop),
            BlockPos.CODEC.fieldOf("relay").forGetter(Rule::relay),
            Codec.BOOL.fieldOf("turn_on").forGetter(Rule::turnOn)
    ).apply(i, Rule::new));

    public static void writeList(FriendlyByteBuf buffer, List<Rule> rules) {
        Wire.writeList(buffer, rules, (b, rule) -> rule.write(b));
    }

    public static List<Rule> readList(FriendlyByteBuf buffer) {
        return Wire.readList(buffer, CabinetBlockEntity.MAX_RULES, Rule::read);
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(enabled);
        source().write(buffer);
        buffer.writeEnum(comparison);
        buffer.writeEnum(unit);
        buffer.writeDouble(threshold);
        buffer.writeDouble(stop);
        buffer.writeBlockPos(relay);
        buffer.writeBoolean(turnOn);
    }

    private static Rule read(FriendlyByteBuf buffer) {
        boolean enabled = buffer.readBoolean();
        Source source = Source.read(buffer);
        return new Rule(enabled, source.probe(), source.metric(), buffer.readEnum(Comparison.class), buffer.readEnum(Unit.class),
                buffer.readDouble(), buffer.readDouble(), buffer.readBlockPos(), buffer.readBoolean());
    }

    public Rule {
        probe = probe.immutable();
        relay = relay.immutable();
        stop = comparison == Comparison.LESS ? Math.max(stop, threshold) : Math.min(stop, threshold);
    }

    public Source source() {
        return new Source(probe, metric);
    }

    public Rule withEnabled(boolean value) {
        return new Rule(value, probe, metric, comparison, unit, threshold, stop, relay, turnOn);
    }

    /** Czy progi są liczbami, z którymi da się coś porównać. */
    public boolean isValid() {
        return Double.isFinite(threshold) && Double.isFinite(stop);
    }

    /** Czy reguła jest spełniona, biorąc pod uwagę, czy była spełniona poprzednio. */
    public boolean isMet(double value, boolean wasMet) {
        if (comparison == Comparison.LESS) {
            return value < threshold || wasMet && value < stop;
        }
        return value > threshold || wasMet && value > stop;
    }
}
