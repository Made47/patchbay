package pl.geesio.patchbay.client;

import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.registry.ModBlockEntities;
import pl.geesio.patchbay.registry.ModMenus;
//? if neoforge {
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
//?}
//? if neoforge && >=26.4 {
/*import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.neoforged.neoforge.registries.DeferredRegister;
import pl.geesio.patchbay.cabinet.CabinetMenu;
import pl.geesio.patchbay.device.MonitorBlockEntity;
import pl.geesio.patchbay.device.MonitorMenu;
import pl.geesio.patchbay.platform.client.PlateRenderer;
*///?}
//? if neoforge && <26.4 {
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
//?}
//? if forge {
/*import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
*///?}
//? if fabric {
/*import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;
import pl.geesio.patchbay.platform.client.ClientNetwork;
*///?}
//? if fabric && <26.4
/*import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;*/
//? if fabric && >=26.4 {
/*import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Registry;
import pl.geesio.patchbay.cabinet.CabinetMenu;
import pl.geesio.patchbay.device.MonitorBlockEntity;
import pl.geesio.patchbay.device.MonitorMenu;
import pl.geesio.patchbay.platform.client.PlateRenderer;
*///?}

/** Kod tylko po stronie klienta. */
//? if neoforge
@Mod(value = Patchbay.MODID, dist = Dist.CLIENT)
//? if forge
/*@Mod.EventBusSubscriber(modid = Patchbay.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)*/
public class PatchbayClient /*? if fabric {*//*implements ClientModInitializer *//*?}*/{
    //? if fabric {
    /*@Override
    public void onInitializeClient() {
        ClientNetwork.attach();
        //? if <26.4 {
        /^MenuScreens.register(ModMenus.CABINET.get(), CabinetScreen::new);
        MenuScreens.register(ModMenus.MONITOR.get(), MonitorScreen::new);
        BlockEntityRenderers.register(ModBlockEntities.MONITOR.get(), MonitorRenderer::new);
        ^///?} else {
        // gra łączy je z rejestrami okien i bloków po nazwie
        MenuScreens.ScreenConstructor<CabinetMenu, CabinetScreen> cabinet = CabinetScreen::new;
        MenuScreens.ScreenConstructor<MonitorMenu, MonitorScreen> monitor = MonitorScreen::new;
        BlockEntityRendererProvider<MonitorBlockEntity, PlateRenderer.State> renderer = MonitorRenderer::new;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, Patchbay.id("cabinet"), cabinet);
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, Patchbay.id("monitor"), monitor);
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, Patchbay.id("monitor"), renderer);
        //?}
    }
    *///?}

    //? if neoforge && >=26.4 {
    /*public PatchbayClient(IEventBus modBus) {
        // gra łączy je z rejestrami okien i bloków po nazwie
        MenuScreens.ScreenConstructor<CabinetMenu, CabinetScreen> cabinet = CabinetScreen::new;
        MenuScreens.ScreenConstructor<MonitorMenu, MonitorScreen> monitor = MonitorScreen::new;
        var screens = DeferredRegister.create(ClientRegistries.MENU_SCREEN, Patchbay.MODID);
        screens.register("cabinet", () -> cabinet);
        screens.register("monitor", () -> monitor);
        screens.register(modBus);

        BlockEntityRendererProvider<MonitorBlockEntity, PlateRenderer.State> renderer = MonitorRenderer::new;
        var renderers = DeferredRegister.create(ClientRegistries.BLOCK_ENTITY_RENDERER, Patchbay.MODID);
        renderers.register("monitor", () -> renderer);
        renderers.register(modBus);
    }
    *///?}

    //? if neoforge && <26.4 {
    public PatchbayClient(IEventBus modBus) {
        modBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(ModMenus.CABINET.get(), CabinetScreen::new);
            event.register(ModMenus.MONITOR.get(), MonitorScreen::new);
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(ModBlockEntities.MONITOR.get(), MonitorRenderer::new));
    }
    //?}

    //? if forge {
    /*@SubscribeEvent
    public static void registerScreens(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.CABINET.get(), CabinetScreen::new);
            MenuScreens.register(ModMenus.MONITOR.get(), MonitorScreen::new);
        });
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.MONITOR.get(), MonitorRenderer::new);
    }
    *///?}
}
