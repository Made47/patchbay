package pl.geesio.patchbay.compat.viewer;

import dev.emi.emi.api.EmiDragDropHandler;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.client.CabinetScreen;
import pl.geesio.patchbay.client.LinkedScreen;
import pl.geesio.patchbay.client.MonitorScreen;

import java.util.List;

/** Klasę ładuje tylko EMI. */
@EmiEntrypoint
public class PatchbayEmiPlugin implements EmiPlugin {
    private static final int HIGHLIGHT = 0x8822BB33;

    @Override
    public void register(EmiRegistry registry) {
        register(registry, CabinetScreen.class);
        register(registry, MonitorScreen.class);
    }

    private static <T extends LinkedScreen<?>> void register(EmiRegistry registry, Class<T> type) {
        // EMI pomija ekrany bez slotów, chyba że samemu poda się wymiary okna
        registry.addScreenBoundsProvider(type, screen -> {
            Rect2i area = screen.area();
            return new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight());
        });
        registry.addDragDropHandler(type, new Handler<>());
    }

    private static final class Handler<T extends LinkedScreen<?>> implements EmiDragDropHandler<T> {
        @Override
        public boolean dropStack(T screen, EmiIngredient ingredient, int x, int y) {
            Object key = key(ingredient);
            return key != null && DropTargets.drop(screen, key, x, y);
        }

        @Override
        public void render(T screen, EmiIngredient ingredient, GuiGraphics g, int mouseX, int mouseY, float delta) {
            Object key = key(ingredient);
            Rect2i area = key == null ? null : DropTargets.area(screen, key);
            if (area != null) {
                g.fill(area.getX(), area.getY(), area.getX() + area.getWidth(), area.getY() + area.getHeight(), HIGHLIGHT);
            }
        }

        /** Klucz pierwszego składnika: Item, Fluid albo obiekt innego moda. */
        @Nullable
        private static Object key(EmiIngredient ingredient) {
            List<EmiStack> stacks = ingredient.getEmiStacks();
            return stacks.isEmpty() || stacks.get(0).isEmpty() ? null : stacks.get(0).getKey();
        }
    }
}
