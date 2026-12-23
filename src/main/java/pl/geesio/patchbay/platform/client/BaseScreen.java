package pl.geesio.patchbay.platform.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.Nullable;
//? if >=26.1 {
/*import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
*///?}

import java.util.function.Consumer;
import java.util.function.Predicate;

/** Okno z własnym rysowaniem i obsługą wejścia, takie samo dla wszystkich wersji gry. */
public abstract class BaseScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {
    /** Co zrobić z naciśniętym klawiszem. */
    protected enum Key {
        /** Okno już zareagowało. */
        HANDLED,
        /** Należy do pola tekstowego i nie może wywołać skrótu, np. zamknięcia okna klawiszem ekwipunku. */
        TYPED,
        DEFAULT
    }

    protected BaseScreen(M menu, Inventory inventory, Component title, int width, int height) {
        //? if >=26.1
        /*super(menu, inventory, title, width, height);*/
        //? if <26.1 {
        super(menu, inventory, title);
        imageWidth = width;
        imageHeight = height;
        //?}
    }

    /** Miejsce okna na ekranie. */
    public final Rect2i area() {
        return new Rect2i(leftPos, topPos, imageWidth, imageHeight);
    }

    /** Współrzędne ekranu; przyciski rysują się potem na wierzchu. */
    protected abstract void drawBackground(Canvas canvas, int mouseX, int mouseY);

    /** Współrzędne względem rogu okna, na przyciskach. */
    protected abstract void drawContent(Canvas canvas, int mouseX, int mouseY);

    protected void drawTooltip(Canvas canvas, int mouseX, int mouseY) {}

    protected Key onKey(int key) {
        return Key.DEFAULT;
    }

    /** Klik poza przyciskami i polami. */
    protected void onClick(double mouseX, double mouseY, int button) {}

    protected void onScroll(int step) {}

    /** Co ma zostać zaznaczone, gdy zaznaczony przycisk zniknie razem z poprzednim widokiem. */
    @Nullable
    protected GuiEventListener defaultFocus() {
        return null;
    }

    /** Pole, które przyjmuje tylko pasujący tekst. */
    protected final EditBox editBox(int x, int y, int width, int height, Component name, @Nullable Component hint,
                                    String value, Predicate<String> filter, Consumer<String> onChange) {
        EditBox box = new EditBox(font, x, y, width, height, name);
        if (hint != null) {
            box.setHint(hint.copy().withStyle(ChatFormatting.DARK_GRAY));
        }
        box.setValue(value);
        String[] last = {value};
        box.setResponder(text -> {
            if (!filter.test(text)) {
                box.setValue(last[0]);
            } else if (!text.equals(last[0])) {
                last[0] = text;
                onChange.accept(text);
            }
        });
        return addRenderableWidget(box);
    }

    private boolean click(double mouseX, double mouseY, int button, Runnable widgets) {
        // sprawdzane przed kliknięciem, bo przycisk może przełączyć widok na listę leżącą pod kursorem
        boolean onWidget = getChildAt(mouseX, mouseY).isPresent();
        widgets.run();
        if (getFocused() != null && !children().contains(getFocused())) {
            setFocused(defaultFocus());
        }
        if (!onWidget) {
            onClick(mouseX, mouseY, button);
        }
        return true;
    }

    //? if >=26.1 {
    /*@Override
    public boolean keyPressed(KeyEvent event) {
        return switch (onKey(event.key())) {
            case HANDLED -> true;
            case TYPED -> {
                getFocused().keyPressed(event);
                yield true;
            }
            case DEFAULT -> super.keyPressed(event);
        };
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return click(event.x(), event.y(), event.button(), () -> super.mouseClicked(event, doubleClick));
    }
    *///?} else {
    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        return switch (onKey(key)) {
            case HANDLED -> true;
            case TYPED -> {
                getFocused().keyPressed(key, scanCode, modifiers);
                yield true;
            }
            case DEFAULT -> super.keyPressed(key, scanCode, modifiers);
        };
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return click(mouseX, mouseY, button, () -> super.mouseClicked(mouseX, mouseY, button));
    }
    //?}

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, /*? if >=1.20.5 {*/double scrollX, /*?}*/double scrollY) {
        onScroll((int) -Math.signum(scrollY));
        return true;
    }

    //? if >=26.4 {
    /*@Override
    public void extractBackground(GuiGraphics graphics) {
        super.extractBackground(graphics);
        drawBackground(canvas(graphics), graphics.mouseX(), graphics.mouseY());
    }

    @Override
    protected void extractLabels(GuiGraphics graphics) {
        drawContent(canvas(graphics), graphics.mouseX(), graphics.mouseY());
    }

    @Override
    public void extractRenderState(GuiGraphics graphics) {
        super.extractRenderState(graphics);
        drawTooltip(canvas(graphics), graphics.mouseX(), graphics.mouseY());
    }
    *///?} elif >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        drawBackground(canvas(graphics), mouseX, mouseY);
    }

    @Override
    protected void extractLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        drawContent(canvas(graphics), mouseX, mouseY);
    }

    @Override
    public void extractRenderState(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        drawTooltip(canvas(graphics), mouseX, mouseY);
    }
    *///?} else {
    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawBackground(canvas(graphics), mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        drawContent(canvas(graphics), mouseX, mouseY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        //? if <1.20.5
        /*renderBackground(graphics);*/
        super.render(graphics, mouseX, mouseY, partialTick);
        drawTooltip(canvas(graphics), mouseX, mouseY);
    }
    //?}

    private Canvas canvas(GuiGraphics graphics) {
        return new Canvas(graphics, font);
    }

    /** Wymiary okna dla przeglądarek receptur. */
    public final int[] bounds() {
        return new int[]{leftPos, topPos, imageWidth, imageHeight};
    }
}
