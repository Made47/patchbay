package pl.geesio.patchbay.probe;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeAdapter;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;

import java.util.List;
import java.util.Set;

/** Adapter jednego rodzaju zawartości: działa z każdym modem, który udostępnia ją na ściance z sondą. */
public abstract class CapabilityAdapter<T> implements ProbeAdapter {
    private final ResourceLocation id;

    protected CapabilityAdapter(String name) {
        this.id = Patchbay.id(name);
    }

    /** Zawartość maszyny z danej strony albo null, jeśli maszyna jej nie udostępnia. */
    @Nullable
    protected abstract T find(ProbeContext context, @Nullable Direction side);

    protected abstract Set<String> keys(T handler);

    /** Zwraca null, jeśli klucz niczego nie oznacza, np. po usunięciu moda z przedmiotem. */
    @Nullable
    public abstract Reading.Value read(T handler, String key);

    public final Metric metric(String key) {
        return new Metric(id, key);
    }

    @Override
    public final ResourceLocation id() {
        return id;
    }

    @Override
    public final boolean supports(ProbeContext context) {
        return handler(context) != null;
    }

    @Override
    public final List<Metric> metrics(ProbeContext context) {
        T handler = handler(context);
        return handler == null ? List.of() : keys(handler).stream().map(this::metric).toList();
    }

    @Override
    public final Reading read(ProbeContext context, Metric metric) {
        T handler = handler(context);
        Reading.Value value = handler == null ? null : read(handler, metric.key());
        return value != null ? value
                : new Reading.Unavailable(Component.translatable("status.patchbay.unknown_metric", metric.key()));
    }

    /** Gdy ścianka z sondą jest zamknięta (np. w ustawieniach stron maszyny), wystarczy dostęp bez podanej strony. */
    @Nullable
    private T handler(ProbeContext context) {
        T handler = find(context, context.side());
        if (handler != null) {
            return handler;
        }
        try {
            return find(context, null);
        } catch (RuntimeException e) {
            return null; // mod nie obsługuje braku strony; to nie powód, żeby wyłączyć cały adapter
        }
    }
}
