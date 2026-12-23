package pl.geesio.patchbay.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import pl.geesio.patchbay.Patchbay;
//? if neoforge {
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
//?}
//? if forge {
/*import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
*///?}
//? if fabric
/*import net.minecraft.core.registries.BuiltInRegistries;*/

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

/** Rejestracja obiektów moda. Zwraca dostawców, bo NeoForge tworzy obiekty dopiero podczas swojego zdarzenia;
 * Fabric tworzy je od razu. */
public final class Registrar {
    private Registrar() {}

    //? if !fabric {
    private static final Map<ResourceKey<?>, DeferredRegister<?>> REGISTERS = new LinkedHashMap<>();

    /** Wywoływać po załadowaniu wszystkich klas z rejestracjami. */
    public static void attach(IEventBus modBus) {
        REGISTERS.values().forEach(register -> register.register(modBus));
    }
    //?}

    @SuppressWarnings("unchecked")
    public static <T, V extends T> Supplier<V> register(ResourceKey<Registry<T>> registry, String name,
                                                        Function<ResourceKey<T>, V> factory) {
        ResourceKey<T> key = ResourceKey.create(registry, Patchbay.id(name));
        //? if !fabric {
        var register = (DeferredRegister<T>) REGISTERS.computeIfAbsent(registry,
                r -> DeferredRegister.create(registry, Patchbay.MODID));
        return register.register(name, () -> factory.apply(key));
        //?}
        //? if fabric {
        /*var target = (Registry<T>) BuiltInRegistries.REGISTRY./^? if >=26.1 {^//^getValue(registry.identifier())^//^?} else {^/get(registry.location())/^?}^/;
        V value = Registry.register(target, key, factory.apply(key));
        return () -> value;
        *///?}
    }

    public static <B extends Block> Supplier<B> block(String name, Function<BlockBehaviour.Properties, B> factory,
                                                      Supplier<BlockBehaviour.Properties> properties) {
        return register(Registries.BLOCK, name, key -> factory.apply(properties.get()/*? if >=26.1 {*//*.setId(key)*//*?}*/));
    }

    public static <I extends Item> Supplier<I> item(String name, Function<Item.Properties, I> factory) {
        return register(Registries.ITEM, name, key -> factory.apply(new Item.Properties()/*? if >=26.1 {*//*.setId(key)*//*?}*/));
    }

    public static Supplier<BlockItem> blockItem(String name, Supplier<? extends Block> block) {
        return item(name, properties -> new BlockItem(block.get(), properties/*? if >=26.1 {*//*.useBlockDescriptionPrefix()*//*?}*/));
    }

    @SafeVarargs
    @SuppressWarnings("DataFlowIssue")
    public static <E extends BlockEntity> Supplier<BlockEntityType<E>> blockEntity(
            String name, BiFunction<BlockPos, BlockState, E> factory, Supplier<? extends Block>... blocks) {
        return register(Registries.BLOCK_ENTITY_TYPE, name, key -> {
            Block[] valid = Arrays.stream(blocks).map(Supplier::get).toArray(Block[]::new);
            //? if fabric && >=26.1
            /*return net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.<E>create(factory::apply, valid).build();*/
            //? if !fabric && >=26.1
            /*return new BlockEntityType<>(factory::apply, java.util.Set.of(valid));*/
            //? if <26.1
            return BlockEntityType.Builder.<E>of(factory::apply, valid).build(null);
        });
    }

    public static <M extends AbstractContainerMenu> Supplier<MenuType<M>> menu(String name, BiFunction<Integer, Inventory, M> factory) {
        return register(Registries.MENU, name, key -> new MenuType<>(factory::apply, FeatureFlags.DEFAULT_FLAGS));
    }
}
