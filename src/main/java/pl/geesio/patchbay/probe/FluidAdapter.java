package pl.geesio.patchbay.probe;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.platform.Platform;
import pl.geesio.patchbay.platform.Storages;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.stream.Stream;

/** Płyny w mB: łącznie ({@link #TOTAL}) albo jednego rodzaju (klucz to id płynu). */
public final class FluidAdapter extends CapabilityAdapter<List<Storages.Tank>> {
    public static final String TOTAL = "total";
    public static final FluidAdapter INSTANCE = new FluidAdapter();

    private static final List<Function<ProbeContext, List<Storages.Tank>>> SOURCES = new CopyOnWriteArrayList<>();

    /** Dla maszyn, które przez standardowe API podają złe dane; null znaczy, że to nie ta maszyna. */
    public static void addSource(Function<ProbeContext, List<Storages.Tank>> source) {
        SOURCES.add(source);
    }

    private FluidAdapter() {
        super("fluids");
    }

    @Nullable
    @Override
    protected List<Storages.Tank> find(ProbeContext context, @Nullable Direction side) {
        for (Function<ProbeContext, List<Storages.Tank>> source : SOURCES) {
            try {
                List<Storages.Tank> tanks = source.apply(context);
                if (tanks != null) {
                    return tanks;
                }
            } catch (RuntimeException | LinkageError e) {
                SOURCES.remove(source);
                Patchbay.LOGGER.error("Własny odczyt płynów nie działa z tą wersją moda, wracam do standardowego", e);
            }
        }
        return Storages.fluids(context, side);
    }

    @Override
    protected Set<String> keys(List<Storages.Tank> tanks) {
        Set<String> keys = new LinkedHashSet<>();
        keys.add(TOTAL);
        for (Storages.Tank tank : tanks) {
            if (tank.content() != null) {
                keys.add(BuiltInRegistries.FLUID.getKey(tank.content()).toString());
            }
        }
        return keys;
    }

    @Nullable
    @Override
    public Reading.Value read(List<Storages.Tank> tanks, String key) {
        Fluid wanted = null;
        if (!key.equals(TOTAL)) {
            wanted = fluid(key);
            if (wanted == null) {
                return null;
            }
        }
        long amount = 0;
        long capacity = 0;
        for (Storages.Tank tank : tanks) {
            if (wanted == null || tank.content() == wanted) {
                amount += tank.amount();
            }
            capacity += tank.capacity();
        }
        return new Reading.Value(amount, capacity);
    }

    @Nullable
    public static Fluid fluid(String key) {
        ResourceLocation id = ResourceLocation.tryParse(key);
        return id == null ? null : BuiltInRegistries.FLUID.getOptional(id).orElse(null);
    }

    @Override
    public Component name(Metric metric) {
        if (metric.key().equals(TOTAL)) {
            return Component.translatable("metric.patchbay.fluids_total");
        }
        Fluid fluid = fluid(metric.key());
        return fluid == null ? super.name(metric) : Platform.fluidName(fluid);
    }

    @Override
    public ItemStack icon(Metric metric) {
        Fluid fluid = fluid(metric.key());
        return fluid == null ? ItemStack.EMPTY : Platform.bucket(fluid);
    }

    @Override
    public List<Metric> knownMetrics() {
        return knownFluids().map(this::metricFor).toList();
    }

    @Nullable
    @Override
    public Metric metricFor(Object content) {
        return content instanceof Fluid fluid ? metric(BuiltInRegistries.FLUID.getKey(fluid).toString()) : null;
    }

    /** Bez odmian płynących, bo zbiorniki trzymają tylko źródła. */
    public static Stream<Fluid> knownFluids() {
        return BuiltInRegistries.FLUID.stream().filter(fluid -> fluid.isSource(fluid.defaultFluidState()));
    }
}
