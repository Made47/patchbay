package pl.geesio.patchbay.platform.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Rysowanie w oknach; metody gry nazywają się inaczej w różnych wersjach. */
public record Canvas(GuiGraphics graphics, Font font) {
    public void fill(int x1, int y1, int x2, int y2, int color) {
        graphics.fill(x1, y1, x2, y2, color);
    }

    public void text(String text, int x, int y, int color) {
        //? if >=26.1
        /*graphics.text(font, text, x, y, color, false);*/
        //? if <26.1
        graphics.drawString(font, text, x, y, color, false);
    }

    public void text(FormattedCharSequence text, int x, int y, int color) {
        //? if >=26.1
        /*graphics.text(font, text, x, y, color, false);*/
        //? if <26.1
        graphics.drawString(font, text, x, y, color, false);
    }

    public void text(Component text, int x, int y, int color) {
        text(text.getVisualOrderText(), x, y, color);
    }

    public void item(ItemStack stack, int x, int y) {
        //? if >=26.1
        /*graphics.item(stack, x, y);*/
        //? if <26.1
        graphics.renderItem(stack, x, y);
    }

    public void tooltip(List<Component> lines, int x, int y) {
        //? if >=26.1
        /*graphics.setComponentTooltipForNextFrame(font, lines, x, y);*/
        //? if <26.1
        graphics.renderComponentTooltip(font, lines, x, y);
    }
}
