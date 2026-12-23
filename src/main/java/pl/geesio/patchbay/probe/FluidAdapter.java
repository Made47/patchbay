package pl.geesio.patchbay.probe;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Reading;

import java.util.LinkedHashSet;
import java.util.Set;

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
            ResourceLocation id = ResourceLocation.tryParse(key);
            wanted = id == null ? null : BuiltInRegistries.FLUID.getOptional(id).orElse(null);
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
}
