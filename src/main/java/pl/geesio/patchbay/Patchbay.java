package pl.geesio.patchbay;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import pl.geesio.patchbay.registry.ModBlockEntities;
import pl.geesio.patchbay.registry.ModBlocks;
import pl.geesio.patchbay.registry.ModDataComponents;
import pl.geesio.patchbay.registry.ModItems;
import pl.geesio.patchbay.registry.ModTabs;

/** Patchbay - sondy, przekaźniki i szafa sterownicza spinające maszyny z różnych modów. */
@Mod(Patchbay.MODID)
public class Patchbay {
    public static final String MODID = "patchbay";

    public Patchbay(IEventBus modBus) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModDataComponents.COMPONENTS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModTabs.TABS.register(modBus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
