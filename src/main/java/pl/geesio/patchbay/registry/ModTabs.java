package pl.geesio.patchbay.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import pl.geesio.patchbay.platform.Registrar;

import java.util.function.Supplier;

public final class ModTabs {
    private ModTabs() {}

    public static final Supplier<CreativeModeTab> MAIN = Registrar.register(Registries.CREATIVE_MODE_TAB, "main", key -> builder()
            .title(Component.translatable("itemGroup.patchbay"))
            .icon(() -> ModItems.CABINET.get().getDefaultInstance())
            .displayItems((params, output) -> {
                output.accept(ModItems.CABINET.get());
                output.accept(ModItems.PROBE.get());
                output.accept(ModItems.RELAY.get());
                output.accept(ModItems.MONITOR.get());
                output.accept(ModItems.LINKER.get());
            })
            .build());

    private static CreativeModeTab.Builder builder() {
        //? if !fabric
        return CreativeModeTab.builder();
        //? if fabric && >=26.1
        /*return net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab.builder();*/
        //? if fabric && <26.1
        /*return net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup.builder();*/
    }

    public static void init() {}
}
