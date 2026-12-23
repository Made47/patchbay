package pl.geesio.patchbay.compat.viewer;

import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.client.LinkedScreen;

/** Wspólna część wtyczek JEI, REI i EMI: przeciąganie z listy przedmiotów na wartość w oknie szafy lub monitora. */
final class DropTargets {
    private DropTargets() {}

    /** Miejsce w oknie, które przyjmie ten składnik, albo null. */
    @Nullable
    static Rect2i area(LinkedScreen<?> screen, Object ingredient) {
        return screen.dropArea(content(ingredient));
    }

    static boolean drop(LinkedScreen<?> screen, Object ingredient, double x, double y) {
        Rect2i area = area(screen, ingredient);
        return area != null && area.contains((int) x, (int) y) && accept(screen, ingredient);
    }

    static boolean accept(LinkedScreen<?> screen, Object ingredient) {
        return screen.drop(content(ingredient));
    }

    /** Składniki innych modów trafiają do adapterów bez zmian. */
    private static Object content(Object ingredient) {
        return switch (ingredient) {
            case ItemStack stack -> stack.getItem();
            case FluidStack stack -> stack.getFluid();
            default -> ingredient;
        };
    }
}
