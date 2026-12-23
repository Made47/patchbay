package pl.geesio.patchbay.api;

import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.function.Function;

/**
 * Lista adapterów. Adapter, który rzuci wyjątek, zostaje wyłączony do restartu gry, a pozostałe działają dalej.
 */
public final class ProbeAdapters {
    private ProbeAdapters() {}

    private static final Logger LOGGER = LogUtils.getLogger();
    // mody ładują się równolegle, stąd kolekcje współbieżne
    private static final Map<ResourceLocation, ProbeAdapter> ADAPTERS = new ConcurrentSkipListMap<>();
    private static final Set<ResourceLocation> BROKEN = ConcurrentHashMap.newKeySet();

    public static void register(ProbeAdapter adapter) {
        if (ADAPTERS.putIfAbsent(adapter.id(), adapter) != null) {
            throw new IllegalStateException("Adapter " + adapter.id() + " jest już zarejestrowany");
        }
    }

    /** Wszystko, co da się odczytać z maszyny. */
    public static List<Metric> metrics(ProbeContext context) {
        List<Metric> result = new ArrayList<>();
        for (ProbeAdapter adapter : ADAPTERS.values()) {
            if (BROKEN.contains(adapter.id())) {
                continue;
            }
            try {
                if (adapter.supports(context)) {
                    result.addAll(adapter.metrics(context));
                }
            } catch (RuntimeException | LinkageError e) {
                disable(adapter, e);
            }
        }
        return result;
    }

    public static Reading read(ProbeContext context, Metric metric) {
        ProbeAdapter adapter = ADAPTERS.get(metric.adapter());
        if (adapter == null) {
            return unavailable("adapter_missing", metric.adapter().toString());
        }
        if (!BROKEN.contains(adapter.id())) {
            try {
                return adapter.supports(context) ? adapter.read(context, metric) : unavailable("not_supported");
            } catch (RuntimeException | LinkageError e) {
                disable(adapter, e);
            }
        }
        return unavailable("adapter_broken", metric.adapter().toString());
    }

    public static Component name(Metric metric) {
        return ask(metric.adapter(), adapter -> adapter.name(metric), Component.literal(metric.key()));
    }

    public static ItemStack icon(Metric metric) {
        return ask(metric.adapter(), adapter -> adapter.icon(metric), ItemStack.EMPTY);
    }

    public static List<Metric> knownMetrics(ResourceLocation adapterId) {
        return ask(adapterId, ProbeAdapter::knownMetrics, List.of());
    }

    /** Wartość danego adaptera dla przeciągniętego składnika, patrz {@link ProbeAdapter#metricFor}. */
    @Nullable
    public static Metric metricFor(ResourceLocation adapterId, Object content) {
        return ask(adapterId, adapter -> adapter.metricFor(content), null);
    }

    private static <T> T ask(ResourceLocation id, Function<ProbeAdapter, T> question, T fallback) {
        ProbeAdapter adapter = ADAPTERS.get(id);
        if (adapter != null && !BROKEN.contains(id)) {
            try {
                return question.apply(adapter);
            } catch (RuntimeException | LinkageError e) {
                disable(adapter, e);
            }
        }
        return fallback;
    }

    private static void disable(ProbeAdapter adapter, Throwable error) {
        BROKEN.add(adapter.id());
        LOGGER.error("Adapter sondy {} zgłosił błąd i zostaje wyłączony do restartu gry", adapter.id(), error);
    }

    private static Reading unavailable(String key, Object... args) {
        return new Reading.Unavailable(Component.translatable("status.patchbay." + key, args));
    }
}
