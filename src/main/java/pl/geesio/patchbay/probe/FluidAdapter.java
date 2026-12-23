package pl.geesio.patchbay.probe;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Płyny w mB: łącznie ({@link #TOTAL}) albo jednego rodzaju (klucz to id płynu). */
public final class FluidAdapter extends CapabilityAdapter<IFluidHandler> {
    public static final String TOTAL = "total";
    public static final FluidAdapter INSTANCE = new FluidAdapter();

    private FluidAdapter() {
        super("fluids", Capabilities.FluidHandler.BLOCK);
    }

    @Override
    protected Set<String> keys(IFluidHandler handler) {
        Set<String> keys = new LinkedHashSet<>();
        keys.add(TOTAL);
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            FluidStack stack = handler.getFluidInTank(tank);
            if (!stack.isEmpty()) {
                keys.add(BuiltInRegistries.FLUID.getKey(stack.getFluid()).toString());
            }
        }
        return keys;
    }

    @Nullable
    @Override
    public Reading.Value read(IFluidHandler handler, String key) {
        Fluid wanted = null;
        if (!key.equals(TOTAL)) {
            wanted = fluid(key);
            if (wanted == null) {
                return null;
            }
        }
        long amount = 0;
        long capacity = 0;
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            FluidStack stack = handler.getFluidInTank(tank);
            if (wanted == null || stack.is(wanted)) {
                amount += stack.getAmount();
            }
            capacity += handler.getTankCapacity(tank);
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
        return fluid == null ? super.name(metric) : fluid.getFluidType().getDescription();
    }

    @Override
    public ItemStack icon(Metric metric) {
        Fluid fluid = fluid(metric.key());
        return fluid == null ? ItemStack.EMPTY : new ItemStack(fluid.getBucket());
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
