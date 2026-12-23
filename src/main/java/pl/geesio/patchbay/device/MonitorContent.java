package pl.geesio.patchbay.device;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import pl.geesio.patchbay.api.Metric;

import java.util.List;
import java.util.Optional;

/**
 * To, co widać na ekranie monitora.
 *
 * @param errors liczba reguł szafy bez danych
 */
public record MonitorContent(List<Line> lines, int errors) {
    public static final MonitorContent EMPTY = new MonitorContent(List.of(), 0);

    /**
     * @param amount pusty, gdy nie ma danych
     * @param active czy działa reguła oparta na tej wartości
     */
    public record Line(Metric metric, Block machine, Optional<Double> amount, double capacity, boolean active) {
        public static final Codec<Line> CODEC = RecordCodecBuilder.create(i -> i.group(
                Metric.CODEC.fieldOf("metric").forGetter(Line::metric),
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("machine").forGetter(Line::machine),
                Codec.DOUBLE.optionalFieldOf("amount").forGetter(Line::amount),
                Codec.DOUBLE.fieldOf("capacity").forGetter(Line::capacity),
                Codec.BOOL.fieldOf("active").forGetter(Line::active)
        ).apply(i, Line::new));
    }

    public static final Codec<MonitorContent> CODEC = RecordCodecBuilder.create(i -> i.group(
            Line.CODEC.listOf().fieldOf("lines").forGetter(MonitorContent::lines),
            Codec.INT.fieldOf("errors").forGetter(MonitorContent::errors)
    ).apply(i, MonitorContent::new));
}
