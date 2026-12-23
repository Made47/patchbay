package pl.geesio.patchbay.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import pl.geesio.patchbay.Patchbay;

public final class ModTabs {
    private ModTabs() {}

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Patchbay.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN =
            TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.patchbay"))
                    .icon(() -> ModItems.CABINET.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(ModItems.CABINET);
                        output.accept(ModItems.PROBE);
                        output.accept(ModItems.RELAY);
                        output.accept(ModItems.MONITOR);
                        output.accept(ModItems.LINKER);
                    })
                    .build());
}
