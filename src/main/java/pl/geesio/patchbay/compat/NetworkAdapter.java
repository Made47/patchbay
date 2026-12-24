package pl.geesio.patchbay.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeAdapter;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.platform.Platform;
import pl.geesio.patchbay.probe.FluidAdapter;
import pl.geesio.patchbay.probe.ItemAdapter;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ObjLongConsumer;
import java.util.stream.Stream;

/**
 * Wspólna część adapterów sieci magazynowych: zawartość całej sieci, zapełnienie dysków i energia.
 * Warianty tego samego przedmiotu (np. różnie zaklęte) liczą się razem.
 *
 * @param <N> sieć
 */
public abstract class NetworkAdapter<N> implements ProbeAdapter {
    private static final String ENERGY = "energy";
    private static final String ITEM_DISKS = "disks:item";
    private static final String FLUID_DISKS = "disks:fluid";
    private static final String ITEM = "item:";
    private static final String FLUID = "fluid:";
    /** Lista dla gracza zaczyna się od największych zapasów; resztę znajdzie wyszukiwarka. */
    private static final int MAX_LISTED = 200;

    private final ResourceLocation id;

    // Kilka reguł i monitorów czyta zwykle tę samą sieć w jednym ticku. Tylko wątek serwera.
    private WeakReference<N> cachedNetwork = new WeakReference<>(null);
    private long cachedTime;
    private Map<Object, Long> cachedContents = Map.of();

    protected NetworkAdapter(String name) {
        this.id = Patchbay.id(name);
    }

    /** Sieć, do której należy blok z sondą, albo null. */
    @Nullable
    protected abstract N network(ProbeContext context);

    /** Wyłączona sieć nie pokazuje zawartości, a to nie to samo co pusty magazyn. */
    protected abstract boolean isOnline(ProbeContext context);

    protected abstract Reading.Value energy(N network);

    /**
     * Łączne zapełnienie dysków i bloków magazynowych: osobno na przedmioty i na płyny, bo pełne dyski jednego rodzaju
     * nie mają nic wspólnego z miejscem na drugi. Magazyny bez limitu się nie liczą; pojemność 0 oznacza brak dysków.
     */
    protected abstract Reading.Value disks(N network, boolean fluids);

    /** Podaje każdy {@link Item} i {@link Fluid} (w mB) z sieci; powtórzenia się sumują. */
    protected abstract void contents(N network, ObjLongConsumer<Object> output);

    @Override
    public final ResourceLocation id() {
        return id;
    }

    @Override
    public final boolean supports(ProbeContext context) {
        return network(context) != null;
    }

    @Override
    public final List<Metric> metrics(ProbeContext context) {
        List<Metric> result = new ArrayList<>();
        result.add(new Metric(id, ENERGY));
        N network = network(context);
        if (network != null && isOnline(context)) {
            Stream.of(ITEM_DISKS, FLUID_DISKS)
                    .filter(key -> disks(network, key.equals(FLUID_DISKS)).capacity() > 0)
                    .forEach(key -> result.add(new Metric(id, key)));
            contents(context, network).entrySet().stream()
                    .sorted(Map.Entry.<Object, Long>comparingByValue().reversed())
                    .limit(MAX_LISTED)
                    .map(entry -> metricFor(entry.getKey()))
                    .forEach(result::add);
        }
        return result;
    }

    @Override
    public final Reading read(ProbeContext context, Metric metric) {
        N network = network(context);
        if (network != null && metric.key().equals(ENERGY)) {
            return energy(network);
        }
        boolean disks = isDisks(metric);
        Object content = content(metric.key());
        if (network == null || content == null && !disks) {
            return new Reading.Unavailable(Component.translatable("status.patchbay.unknown_metric", metric.key()));
        }
        if (!isOnline(context)) {
            return new Reading.Unavailable(Component.translatable("status.patchbay.network_offline"));
        }
        if (disks) {
            Reading.Value value = disks(network, metric.key().equals(FLUID_DISKS));
            return value.capacity() > 0 ? value : new Reading.Unavailable(Component.translatable("status.patchbay.no_disks"));
        }
        return new Reading.Value(contents(context, network).getOrDefault(content, 0L), 0);
    }

    private static boolean isDisks(Metric metric) {
        return metric.key().equals(ITEM_DISKS) || metric.key().equals(FLUID_DISKS);
    }

    private Map<Object, Long> contents(ProbeContext context, N network) {
        long time = context.level().getGameTime();
        if (cachedNetwork.get() != network || cachedTime != time) {
            Map<Object, Long> contents = new HashMap<>();
            contents(network, (content, amount) -> contents.merge(content, amount, Long::sum));
            cachedNetwork = new WeakReference<>(network);
            cachedTime = time;
            cachedContents = contents;
        }
        return cachedContents;
    }

    @Nullable
    private static Object content(String key) {
        if (key.startsWith(ITEM)) {
            return ItemAdapter.item(key.substring(ITEM.length()));
        }
        return key.startsWith(FLUID) ? FluidAdapter.fluid(key.substring(FLUID.length())) : null;
    }

    @Nullable
    @Override
    public final Metric metricFor(Object content) {
        if (content instanceof Item item) {
            return new Metric(id, ITEM + BuiltInRegistries.ITEM.getKey(item));
        }
        return content instanceof Fluid fluid ? new Metric(id, FLUID + BuiltInRegistries.FLUID.getKey(fluid)) : null;
    }

    @Override
    public final Component name(Metric metric) {
        if (metric.key().equals(ENERGY)) {
            return Component.translatable("metric.patchbay.network_energy");
        }
        if (isDisks(metric)) {
            return Component.translatable(metric.key().equals(FLUID_DISKS) ? "metric.patchbay.fluid_disks" : "metric.patchbay.item_disks");
        }
        Object content = content(metric.key());
        if (content instanceof Item item) {
            return Component.translatable("metric.patchbay.in_network", new ItemStack(item).getHoverName());
        }
        return content instanceof Fluid fluid ? Component.translatable("metric.patchbay.in_network", Platform.fluidName(fluid))
                : Component.literal(metric.key());
    }

    @Override
    public final ItemStack icon(Metric metric) {
        Object content = content(metric.key());
        if (content instanceof Item item) {
            return new ItemStack(item);
        }
        return content instanceof Fluid fluid ? Platform.bucket(fluid) : ItemStack.EMPTY;
    }

    @Override
    public final List<Metric> knownMetrics() {
        return Stream.concat(ItemAdapter.knownItems().map(this::metricFor), FluidAdapter.knownFluids().map(this::metricFor))
                .toList();
    }
}
