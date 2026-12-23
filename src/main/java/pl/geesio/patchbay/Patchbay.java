package pl.geesio.patchbay;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import pl.geesio.patchbay.compat.create.CreateCompat;
import pl.geesio.patchbay.network.ModNetwork;
import pl.geesio.patchbay.probe.Probes;
import pl.geesio.patchbay.registry.ModBlockEntities;
import pl.geesio.patchbay.registry.ModBlocks;
import pl.geesio.patchbay.registry.ModDataComponents;
import pl.geesio.patchbay.registry.ModItems;
import pl.geesio.patchbay.registry.ModMenus;
import pl.geesio.patchbay.registry.ModTabs;

/** Patchbay - sondy, przekaźniki i szafa sterownicza spinające maszyny z różnych modów. */
@Mod(Patchbay.MODID)
public class Patchbay {
    public static final String MODID = "patchbay";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Patchbay(IEventBus modBus) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModDataComponents.COMPONENTS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModTabs.TABS.register(modBus);
        modBus.addListener(ModNetwork::register);
        Probes.registerBuiltIn();
        if (ModList.get().isLoaded("create")) {
            CreateCompat.init(modBus);
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
