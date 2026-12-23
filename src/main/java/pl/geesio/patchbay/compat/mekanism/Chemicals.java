package pl.geesio.patchbay.compat.mekanism;

import mekanism.api.MekanismAPI;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.platform.Storages;
//? if <1.20.5 {
/*import net.minecraftforge.registries.IForgeRegistry;
import java.util.Objects;
*///?}

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Chemikalia Mekanism. Do 1.20.1 gazy, wlewy, barwniki i zawiesiny były osobnymi rodzajami z osobnymi rejestrami. */
final class Chemicals {
    private Chemicals() {}

    /** @param content null, gdy zbiornik jest pusty */
    record Tank(@Nullable ResourceLocation content, long amount, long capacity) {}

    //? if >=1.20.5 {
    @Nullable
    static List<Tank> tanks(ProbeContext context, @Nullable Direction side) {
        IChemicalHandler handler = Storages.find(context, Capabilities.CHEMICAL.block(), side);
        if (handler == null) {
            return null;
        }
        List<Tank> tanks = new ArrayList<>();
        for (int i = 0; i < handler.getChemicalTanks(); i++) {
            ChemicalStack stack = handler.getChemicalInTank(i);
            tanks.add(new Tank(id(stack), stack.getAmount(), handler.getChemicalTankCapacity(i)));
        }
        return tanks;
    }

    /** Id substancji albo null, jeśli to nie jest substancja. */
    @Nullable
    static ResourceLocation id(Object content) {
        if (content instanceof ChemicalStack stack) {
            return stack.isEmpty() ? null : id(stack.getChemical());
        }
        return content instanceof Chemical chemical ? MekanismAPI.CHEMICAL_REGISTRY.getKey(chemical) : null;
    }

    @Nullable
    static Component name(ResourceLocation id) {
        return MekanismAPI.CHEMICAL_REGISTRY.getOptional(id).map(Chemical::getTextComponent).orElse(null);
    }

    static Stream<ResourceLocation> all() {
        return MekanismAPI.CHEMICAL_REGISTRY.keySet().stream()
                .filter(id -> !id.equals(MekanismAPI.EMPTY_CHEMICAL_KEY.location()));
    }
    //?} else {
    /*@Nullable
    static List<Tank> tanks(ProbeContext context, @Nullable Direction side) {
        List<IChemicalHandler<?, ?>> handlers = Stream.<IChemicalHandler<?, ?>>of(
                Storages.find(context, Capabilities.GAS_HANDLER, side), Storages.find(context, Capabilities.INFUSION_HANDLER, side),
                Storages.find(context, Capabilities.PIGMENT_HANDLER, side), Storages.find(context, Capabilities.SLURRY_HANDLER, side))
                .filter(Objects::nonNull).toList();
        if (handlers.isEmpty()) {
            return null;
        }
        List<Tank> tanks = new ArrayList<>();
        for (IChemicalHandler<?, ?> handler : handlers) {
            for (int i = 0; i < handler.getTanks(); i++) {
                ChemicalStack<?> stack = handler.getChemicalInTank(i);
                tanks.add(new Tank(id(stack), stack.getAmount(), handler.getTankCapacity(i)));
            }
        }
        return tanks;
    }

    /^* Id substancji albo null, jeśli to nie jest substancja. ^/
    @Nullable
    static ResourceLocation id(Object content) {
        if (content instanceof ChemicalStack<?> stack) {
            return stack.isEmpty() ? null : stack.getTypeRegistryName();
        }
        return content instanceof Chemical<?> chemical ? chemical.getRegistryName() : null;
    }

    @Nullable
    static Component name(ResourceLocation id) {
        return registries().filter(registry -> registry.containsKey(id)).findFirst()
                .<Component>map(registry -> registry.getValue(id).getTextComponent()).orElse(null);
    }

    static Stream<ResourceLocation> all() {
        return registries().flatMap(registry -> registry.getValues().stream())
                .filter(chemical -> !chemical.isEmptyType()).map(Chemical::getRegistryName);
    }

    private static Stream<IForgeRegistry<? extends Chemical<?>>> registries() {
        return Stream.of(MekanismAPI.gasRegistry(), MekanismAPI.infuseTypeRegistry(),
                MekanismAPI.pigmentRegistry(), MekanismAPI.slurryRegistry());
    }
    *///?}
}
