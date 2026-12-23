package pl.geesio.patchbay.compat.kubejs;

import dev.latvian.mods.kubejs.core.LevelKJS;
import dev.latvian.mods.kubejs.level.LevelBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeAdapter;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Adapter napisany w skrypcie: bloki, których dotyczy, i funkcje czytające ich wartości. */
public class ScriptAdapter implements ProbeAdapter {
    /** Zwraca liczbę, parę [ilość, pojemność] albo null, gdy nie ma danych. */
    @FunctionalInterface
    public interface Reader {
        @Nullable
        Object read(LevelBlock block);
    }

    private record Entry(Component name, Reader reader) {}

    private final ResourceLocation id;
    private final Set<ResourceLocation> blocks = new HashSet<>();
    private final Map<String, Entry> entries = new LinkedHashMap<>();

    ScriptAdapter(ResourceLocation id) {
        this.id = id;
    }

    public ScriptAdapter block(ResourceLocation block) {
        blocks.add(block);
        return this;
    }

    public ScriptAdapter metric(String key, Component name, Reader reader) {
        entries.put(key, new Entry(name, reader));
        return this;
    }

    @Override
    public ResourceLocation id() {
        return id;
    }

    @Override
    public boolean supports(ProbeContext context) {
        return blocks.contains(BuiltInRegistries.BLOCK.getKey(context.level().getBlockState(context.pos()).getBlock()));
    }

    @Override
    public List<Metric> metrics(ProbeContext context) {
        return entries.keySet().stream().map(key -> new Metric(id, key)).toList();
    }

    @Override
    public Reading read(ProbeContext context, Metric metric) {
        Entry entry = entries.get(metric.key());
        if (entry == null) {
            return new Reading.Unavailable(Component.translatable("status.patchbay.unknown_metric", metric.key()));
        }
        Object result = entry.reader().read(((LevelKJS) context.level()).kjs$getBlock(context.pos()));
        return switch (result) {
            case null -> new Reading.Unavailable(Component.translatable("status.patchbay.script_no_data"));
            case Number amount -> new Reading.Value(amount.doubleValue(), 0);
            case List<?> pair when pair.size() == 2 && pair.get(0) instanceof Number amount
                    && pair.get(1) instanceof Number capacity ->
                    new Reading.Value(amount.doubleValue(), capacity.doubleValue());
            default -> throw new IllegalArgumentException("Funkcja wartości " + metric.key()
                    + " ma zwrócić liczbę, [ilość, pojemność] albo null, a zwróciła " + result);
        };
    }

    @Override
    public Component name(Metric metric) {
        Entry entry = entries.get(metric.key());
        return entry == null ? Component.literal(metric.key()) : entry.name();
    }
}
