package pl.geesio.patchbay;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import pl.geesio.patchbay.gametest.TestRegistry;
import pl.geesio.patchbay.network.ModNetwork;
import pl.geesio.patchbay.platform.Network;
import pl.geesio.patchbay.platform.Platform;
import pl.geesio.patchbay.platform.Registrar;
import pl.geesio.patchbay.platform.ToolItem;
import pl.geesio.patchbay.probe.Probes;
import pl.geesio.patchbay.registry.ModBlockEntities;
import pl.geesio.patchbay.registry.ModBlocks;
import pl.geesio.patchbay.registry.ModDataComponents;
import pl.geesio.patchbay.registry.ModItems;
import pl.geesio.patchbay.registry.ModMenus;
import pl.geesio.patchbay.registry.ModTabs;
//? if create
import pl.geesio.patchbay.compat.create.CreateCompat;
//? if mekanism
import pl.geesio.patchbay.compat.mekanism.MekanismCompat;
//? if mekanismgenerators
import pl.geesio.patchbay.compat.mekanismgenerators.MekanismGeneratorsCompat;
//? if powah
import pl.geesio.patchbay.compat.powah.PowahCompat;
//? if generatorgalore
import pl.geesio.patchbay.compat.generatorgalore.GeneratorGaloreCompat;
//? if bigreactors
import pl.geesio.patchbay.compat.bigreactors.ExtremeReactorsCompat;
//? if enderio
import pl.geesio.patchbay.compat.enderio.EnderIOCompat;
//? if tconstruct
import pl.geesio.patchbay.compat.tconstruct.TinkersCompat;
//? if industrialforegoing
import pl.geesio.patchbay.compat.industrialforegoing.IndustrialForegoingCompat;
//? if dysoncubeproject
import pl.geesio.patchbay.compat.dysoncubeproject.DysonCubeCompat;
//? if ae2
import pl.geesio.patchbay.compat.ae2.Ae2Compat;
//? if refinedstorage
import pl.geesio.patchbay.compat.refinedstorage.RefinedStorageCompat;
//? if refinedstorage1
/*import pl.geesio.patchbay.compat.refinedstorage1.RefinedStorage1Compat;*/
//? if kubejs
import pl.geesio.patchbay.gametest.KubeJSTests;
//? if neoforge {
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
//?}
//? if forge {
/*import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
*///?}
//? if fabric
/*import net.fabricmc.api.ModInitializer;*/

/** Patchbay - sondy, przekaźniki i szafa sterownicza spinające maszyny z różnych modów. */
//? if !fabric
@Mod(Patchbay.MODID)
public class Patchbay /*? if fabric {*//*implements ModInitializer *//*?}*/{
    public static final String MODID = "patchbay";
    public static final Logger LOGGER = LogUtils.getLogger();

    //? if neoforge {
    public Patchbay(IEventBus modBus) {
        init();
        Registrar.attach(modBus);
        modBus.addListener(Network::attach);
        TestRegistry.attach(modBus);
    }
    //?}

    //? if forge {
    /*public Patchbay() {
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        init();
        Registrar.attach(modBus);
        Network.attach();
        TestRegistry.attach(modBus);
    }
    *///?}

    //? if fabric {
    /*@Override
    public void onInitialize() {
        init();
        Network.attach();
        ToolItem.attach();
        TestRegistry.attach();
    }
    *///?}

    private static void init() {
        ModBlocks.init();
        ModItems.init();
        ModDataComponents.init();
        ModBlockEntities.init();
        ModMenus.init();
        ModTabs.init();
        ModNetwork.init();
        Probes.registerBuiltIn();
        // lambdy, a nie referencje do metod: klasy integracji ładują się dopiero przy wywołaniu
        //? if create
        ifLoaded("create", () -> CreateCompat.init());
        //? if mekanism
        ifLoaded("mekanism", () -> MekanismCompat.init());
        //? if mekanismgenerators
        ifLoaded("mekanismgenerators", () -> MekanismGeneratorsCompat.init());
        //? if powah
        ifLoaded("powah", () -> PowahCompat.init());
        //? if generatorgalore
        ifLoaded("generatorgalore", () -> GeneratorGaloreCompat.init());
        //? if bigreactors
        ifLoaded("bigreactors", () -> ExtremeReactorsCompat.init());
        //? if industrialforegoing
        ifLoaded("industrialforegoing", () -> IndustrialForegoingCompat.init());
        //? if dysoncubeproject
        ifLoaded("dysoncubeproject", () -> DysonCubeCompat.init());
        //? if enderio
        ifLoaded("enderio", () -> EnderIOCompat.init());
        //? if tconstruct
        ifLoaded("tconstruct", () -> TinkersCompat.init());
        //? if ae2
        ifLoaded("ae2", () -> Ae2Compat.init());
        //? if refinedstorage
        ifLoaded("refinedstorage", () -> RefinedStorageCompat.init());
        //? if refinedstorage1
        /*ifLoaded("refinedstorage", () -> RefinedStorage1Compat.init());*/
        // sama integracja z KubeJS zaczyna się w kubejs.plugins.txt
        //? if kubejs
        ifLoaded("kubejs", () -> TestRegistry.add(KubeJSTests.class));
        TestRegistry.init();
    }

    private static void ifLoaded(String modId, Runnable init) {
        if (Platform.isLoaded(modId)) {
            init.run();
        }
    }

    public static ResourceLocation id(String path) {
        //? if >=1.20.5
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
        //? if <1.20.5
        /*return new ResourceLocation(MODID, path);*/
    }
}
