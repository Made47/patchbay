package pl.geesio.patchbay.platform;

import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
//? if neoforge && >=26.1 {
/*import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
*///?}
//? if neoforge
import net.neoforged.neoforge.capabilities.BlockCapability;
//? if fabric || <26.1
import net.minecraft.world.item.ItemStack;
//? if neoforge && <26.1 {
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
//?}
//? if forge {
/*import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
*///?}
//? if fabric {
/*import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import team.reborn.energy.api.EnergyStorage;
*///?}

import java.util.ArrayList;
import java.util.List;

/** Zawartość maszyn przez standardowe API loadera. Metody zwracają null, gdy maszyna go nie udostępnia. */
public final class Storages {
    private Storages() {}

    /** @param content null, gdy miejsce jest puste, @param limit ile sztuk przyjmie, niezależnie od wielkości stosu */
    public record ItemSlot(@Nullable Item content, long amount, long limit) {}

    /** Ilości w mB. */
    public record Tank(@Nullable Fluid content, long amount, long capacity) {}

    /** Przelicza ilość płynu z jednostek loadera na mB. Fabric liczy płyny w kroplach: 81 na 1 mB. */
    public static long milliBuckets(long amount) {
        //? if fabric
        /*return amount / (FluidConstants.BUCKET / 1000);*/
        //? if !fabric
        return amount;
    }

    //? if neoforge {
    /** Dowolne API udostępniane przez blok, także z innego moda. */
    @Nullable
    public static <T> T find(ProbeContext context, BlockCapability<T, Direction> capability, @Nullable Direction side) {
        return context.level().getCapability(capability, context.pos(), side);
    }
    //?}

    //? if forge {
    /*/^* Dowolne API udostępniane przez blok, także z innego moda. ^/
    @Nullable
    public static <T> T find(ProbeContext context, Capability<T> capability, @Nullable Direction side) {
        var entity = context.level().getBlockEntity(context.pos());
        return entity == null ? null : entity.getCapability(capability, side).resolve().orElse(null);
    }
    *///?}

    //? if fabric {
    /*/^* Dowolne API udostępniane przez blok, także z innego moda. ^/
    @Nullable
    public static <T> T find(ProbeContext context, BlockApiLookup<T, Direction> lookup, @Nullable Direction side) {
        return lookup.find(context.level(), context.pos(), side);
    }

    @Nullable
    public static List<ItemSlot> items(ProbeContext context, @Nullable Direction side) {
        var storage = find(context, ItemStorage.SIDED, side);
        if (storage == null) {
            return null;
        }
        List<ItemSlot> slots = new ArrayList<>();
        for (StorageView<ItemVariant> view : storage) {
            if (view.isResourceBlank()) {
                slots.add(new ItemSlot(null, 0, view.getCapacity()));
                continue;
            }
            Item item = view.getResource().getItem();
            // zwykły slot podaje tu wielkość stosu tego, co w nim leży, a nie własny limit
            long stackSize = new ItemStack(item).getMaxStackSize();
            slots.add(new ItemSlot(item, view.getAmount(), view.getCapacity() == stackSize ? Math.max(stackSize, 64) : view.getCapacity()));
        }
        return slots;
    }

    @Nullable
    public static List<Tank> fluids(ProbeContext context, @Nullable Direction side) {
        var storage = find(context, FluidStorage.SIDED, side);
        if (storage == null) {
            return null;
        }
        List<Tank> tanks = new ArrayList<>();
        for (StorageView<FluidVariant> view : storage) {
            tanks.add(new Tank(view.isResourceBlank() ? null : view.getResource().getFluid(),
                    milliBuckets(view.getAmount()), milliBuckets(view.getCapacity())));
        }
        return tanks;
    }

    @Nullable
    public static Reading.Value energy(ProbeContext context, @Nullable Direction side) {
        EnergyStorage storage = find(context, EnergyStorage.SIDED, side);
        return storage == null ? null : new Reading.Value(storage.getAmount(), storage.getCapacity());
    }
    *///?}

    //? if neoforge && >=26.1 {
    /*@Nullable
    public static List<ItemSlot> items(ProbeContext context, @Nullable Direction side) {
        var handler = find(context, Capabilities.Item.BLOCK, side);
        return handler == null ? null : items(handler);
    }

    public static List<ItemSlot> items(ResourceHandler<ItemResource> handler) {
        List<ItemSlot> slots = new ArrayList<>(handler.size());
        for (int i = 0; i < handler.size(); i++) {
            ItemResource resource = handler.getResource(i);
            long limit = Math.max(handler.getCapacityAsLong(i, ItemResource.EMPTY), handler.getCapacityAsLong(i, resource));
            slots.add(resource.isEmpty() ? new ItemSlot(null, 0, limit)
                    : new ItemSlot(resource.getItem(), handler.getAmountAsLong(i), limit));
        }
        return slots;
    }

    @Nullable
    public static List<Tank> fluids(ProbeContext context, @Nullable Direction side) {
        var handler = find(context, Capabilities.Fluid.BLOCK, side);
        if (handler == null) {
            return null;
        }
        List<Tank> tanks = new ArrayList<>(handler.size());
        for (int i = 0; i < handler.size(); i++) {
            FluidResource resource = handler.getResource(i);
            tanks.add(new Tank(resource.isEmpty() ? null : resource.getFluid(), handler.getAmountAsLong(i),
                    handler.getCapacityAsLong(i, resource)));
        }
        return tanks;
    }

    @Nullable
    public static Reading.Value energy(ProbeContext context, @Nullable Direction side) {
        EnergyHandler handler = find(context, Capabilities.Energy.BLOCK, side);
        return handler == null ? null : new Reading.Value(handler.getAmountAsLong(), handler.getCapacityAsLong());
    }
    *///?}

    //? if !fabric && <26.1 {
    @Nullable
    public static List<ItemSlot> items(ProbeContext context, @Nullable Direction side) {
        var handler = find(context, /*? if forge {*//*ForgeCapabilities.ITEM_HANDLER*//*?} else {*/Capabilities.ItemHandler.BLOCK/*?}*/, side);
        return handler == null ? null : items(handler);
    }

    @Nullable
    public static List<Tank> fluids(ProbeContext context, @Nullable Direction side) {
        var handler = find(context, /*? if forge {*//*ForgeCapabilities.FLUID_HANDLER*//*?} else {*/Capabilities.FluidHandler.BLOCK/*?}*/, side);
        //? if forge {
        /*if (handler == null) {
            return cauldron(context.level().getBlockState(context.pos()));
        }
        *///?}
        return handler == null ? null : fluids(handler);
    }

    //? if forge {
    /*/^* W nowszych wersjach kocioł sam udostępnia swój płyn. ^/
    @Nullable
    private static List<Tank> cauldron(BlockState state) {
        if (state.is(Blocks.WATER_CAULDRON)) {
            return List.of(new Tank(Fluids.WATER, 1000 * state.getValue(LayeredCauldronBlock.LEVEL) / 3, 1000));
        }
        if (state.is(Blocks.LAVA_CAULDRON)) {
            return List.of(new Tank(Fluids.LAVA, 1000, 1000));
        }
        return state.is(Blocks.CAULDRON) ? List.of(new Tank(null, 0, 1000)) : null;
    }
    *///?}

    @Nullable
    public static Reading.Value energy(ProbeContext context, @Nullable Direction side) {
        IEnergyStorage handler = find(context, /*? if forge {*//*ForgeCapabilities.ENERGY*//*?} else {*/Capabilities.EnergyStorage.BLOCK/*?}*/, side);
        return handler == null ? null : new Reading.Value(handler.getEnergyStored(), handler.getMaxEnergyStored());
    }

    public static List<ItemSlot> items(IItemHandler handler) {
        List<ItemSlot> slots = new ArrayList<>(handler.getSlots());
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStackInSlot(i);
            slots.add(new ItemSlot(stack.isEmpty() ? null : stack.getItem(), stack.getCount(), handler.getSlotLimit(i)));
        }
        return slots;
    }

    private static List<Tank> fluids(IFluidHandler handler) {
        List<Tank> tanks = new ArrayList<>(handler.getTanks());
        for (int i = 0; i < handler.getTanks(); i++) {
            FluidStack stack = handler.getFluidInTank(i);
            tanks.add(new Tank(stack.isEmpty() ? null : stack.getFluid(), stack.getAmount(), handler.getTankCapacity(i)));
        }
        return tanks;
    }
    //?}
}
