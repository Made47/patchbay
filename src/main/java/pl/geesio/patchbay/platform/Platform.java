package pl.geesio.patchbay.platform;

//? if >=26.4
/*import net.minecraft.core.registries.BuiltInRegistries;*/
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
//? if neoforge {
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
//?}
//? if forge {
/*import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
*///?}
//? if fabric {
/*import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.loader.api.FabricLoader;
*///?}

/**
 * Drobne różnice między wersjami gry i loaderami. Cały kod zależny od wersji powinien trafiać do tego pakietu,
 * żeby reszta moda była wspólna.
 */
public final class Platform {
    private Platform() {}

    public static boolean isLoaded(String modId) {
        //? if !fabric
        return ModList.get().isLoaded(modId);
        //? if fabric
        /*return FabricLoader.getInstance().isModLoaded(modId);*/
    }

    /** Czy gra działa z kodu źródłowego; tylko wtedy rejestrujemy testy. */
    public static boolean isDevelopment() {
        //? if neoforge && >=26.1
        /*return !FMLEnvironment.isProduction();*/
        //? if !fabric && <26.1
        return !FMLEnvironment.production;
        //? if fabric
        /*return FabricLoader.getInstance().isDevelopmentEnvironment();*/
    }

    /** Krótka wiadomość nad paskiem przedmiotów. */
    public static void showMessage(Player player, Component message) {
        //? if >=26.1
        /*player.sendOverlayMessage(message);*/
        //? if <26.1
        player.displayClientMessage(message, true);
    }

    /** Wynik kliknięcia, które coś zrobiło. */
    public static InteractionResult done(Level level) {
        //? if >=26.1
        /*return InteractionResult.SUCCESS;*/
        //? if <26.1
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    public static Component fluidName(Fluid fluid) {
        //? if !fabric && >=26.4
        /*return fluid.getDescription();*/
        //? if !fabric && <26.4
        return fluid.getFluidType().getDescription();
        //? if fabric
        /*return FluidVariantAttributes.getName(FluidVariant.of(fluid));*/
    }

    /** Wiadro z płynem, używane jako jego ikona. */
    public static ItemStack bucket(Fluid fluid) {
        //? if >=26.4
        /*return BuiltInRegistries.ITEM.getOptional(fluid.getBucket().identifier()).map(ItemStack::new).orElse(ItemStack.EMPTY);*/
        //? if <26.4
        return new ItemStack(fluid.getBucket());
    }
}
