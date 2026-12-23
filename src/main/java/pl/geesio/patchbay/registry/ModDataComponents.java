package pl.geesio.patchbay.registry;

import net.minecraft.core.GlobalPos;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import pl.geesio.patchbay.platform.Registrar;
import java.util.function.Supplier;
//?} else {
/*import net.minecraft.nbt.NbtOps;
*///?}

/** Dane w przedmiotach. Przed 1.20.5 gra trzymała je w NBT. */
public final class ModDataComponents {
    private ModDataComponents() {}

    //? if >=1.20.5 {
    private static final Supplier<DataComponentType<GlobalPos>> SELECTED_CABINET = Registrar.register(
            Registries.DATA_COMPONENT_TYPE, "selected_cabinet", key -> DataComponentType.<GlobalPos>builder()
                    .persistent(GlobalPos.CODEC)
                    .networkSynchronized(GlobalPos.STREAM_CODEC)
                    .build());
    //?} else {
    /*private static final String SELECTED_CABINET = "selected_cabinet";
    *///?}

    /** Szafa wybrana łącznikiem. */
    @Nullable
    public static GlobalPos getSelectedCabinet(ItemStack stack) {
        //? if >=1.20.5
        return stack.get(SELECTED_CABINET.get());
        //? if <1.20.5 {
        /*return stack.getTag() == null || !stack.getTag().contains(SELECTED_CABINET) ? null
                : GlobalPos.CODEC.parse(NbtOps.INSTANCE, stack.getTag().get(SELECTED_CABINET)).result().orElse(null);
        *///?}
    }

    public static void setSelectedCabinet(ItemStack stack, @Nullable GlobalPos cabinet) {
        //? if >=1.20.5
        stack.set(SELECTED_CABINET.get(), cabinet);
        //? if <1.20.5 {
        /*stack.removeTagKey(SELECTED_CABINET);
        if (cabinet != null) {
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, cabinet).result()
                    .ifPresent(tag -> stack.getOrCreateTag().put(SELECTED_CABINET, tag));
        }
        *///?}
    }

    public static void init() {}
}
