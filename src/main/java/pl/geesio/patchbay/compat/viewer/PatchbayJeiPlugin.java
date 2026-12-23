package pl.geesio.patchbay.compat.viewer;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.client.CabinetScreen;
import pl.geesio.patchbay.client.LinkedScreen;
import pl.geesio.patchbay.client.MonitorScreen;

import java.util.List;

/** Klasę ładuje tylko JEI. */
@JeiPlugin
public class PatchbayJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Patchbay.id("jei");
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(CabinetScreen.class, new Handler<>());
        registration.addGhostIngredientHandler(MonitorScreen.class, new Handler<>());
    }

    private static final class Handler<T extends LinkedScreen<?>> implements IGhostIngredientHandler<T> {
        @Override
        public <I> List<Target<I>> getTargetsTyped(T screen, ITypedIngredient<I> ingredient, boolean doStart) {
            Rect2i area = DropTargets.area(screen, ingredient.getIngredient());
            return area == null ? List.of() : List.of(new Target<>() {
                @Override
                public Rect2i getArea() {
                    return area;
                }

                @Override
                public void accept(I dropped) {
                    DropTargets.accept(screen, dropped);
                }
            });
        }

        @Override
        public void onComplete() {}
    }
}
