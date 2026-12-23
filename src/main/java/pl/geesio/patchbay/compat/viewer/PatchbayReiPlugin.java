package pl.geesio.patchbay.compat.viewer;

import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.drag.DraggableStack;
import me.shedaniel.rei.api.client.gui.drag.DraggableStackVisitor;
import me.shedaniel.rei.api.client.gui.drag.DraggedAcceptorResult;
import me.shedaniel.rei.api.client.gui.drag.DraggingContext;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
//? if !fabric
import me.shedaniel.rei.forge.REIPluginClient;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import pl.geesio.patchbay.client.LinkedScreen;

import java.util.stream.Stream;

/** Klasę ładuje tylko REI. */
//? if !fabric
@REIPluginClient
public class PatchbayReiPlugin implements REIClientPlugin {
    @Override
    public void registerScreens(ScreenRegistry registry) {
        registry.registerDraggableStackVisitor(new Visitor());
    }

    private static final class Visitor implements DraggableStackVisitor<LinkedScreen<?>> {
        @Override
        public <R extends Screen> boolean isHandingScreen(R screen) {
            return screen instanceof LinkedScreen<?>;
        }

        @Override
        public DraggedAcceptorResult acceptDraggedStack(DraggingContext<LinkedScreen<?>> context, DraggableStack stack) {
            var position = context.getCurrentPosition();
            return position != null && DropTargets.drop(context.getScreen(), ingredient(stack), position.x, position.y)
                    ? DraggedAcceptorResult.CONSUMED : DraggedAcceptorResult.PASS;
        }

        @Override
        public Stream<BoundsProvider> getDraggableAcceptingBounds(DraggingContext<LinkedScreen<?>> context,
                                                                  DraggableStack stack) {
            Rect2i area = DropTargets.area(context.getScreen(), ingredient(stack));
            return area == null ? Stream.empty() : Stream.of(BoundsProvider.ofRectangle(
                    new Rectangle(area.getX(), area.getY(), area.getWidth(), area.getHeight())));
        }

        /** REI trzyma płyny w klasie z Architectury, a nie w tej z NeoForge. */
        private static Object ingredient(DraggableStack stack) {
            Object value = stack.getStack().getValue();
            return value instanceof dev.architectury.fluid.FluidStack fluid ? fluid.getFluid() : value;
        }
    }
}
