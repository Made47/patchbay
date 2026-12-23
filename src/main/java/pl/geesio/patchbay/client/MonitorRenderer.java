package pl.geesio.patchbay.client;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.device.MonitorBlockEntity;
import pl.geesio.patchbay.device.MonitorContent;
import pl.geesio.patchbay.device.ScreenPart;
import pl.geesio.patchbay.platform.client.PlateRenderer;

/** Rysuje treść ekranu, także połączonego z kilku monitorów. Świeci w ciemności. */
public class MonitorRenderer extends PlateRenderer<MonitorBlockEntity> {
    /** Układ ekranu w pikselach czcionki; ramka zabiera po jednym pikselu tekstury z każdej strony. */
    private static final int BLOCK = 128;
    private static final int FRAME = 16;
    /** Ekran jednego monitora i zarazem najmniejsza szerokość kolumny. */
    private static final int SIZE = BLOCK - FRAME;
    private static final int PADDING = 4;
    private static final int LINE_HEIGHT = 24;
    private static final int FOOTER = 12;

    private static final int NAME = 0xFFE6EAF0;
    private static final int DIM = 0xFF8A93A3;
    private static final int TEAL = 0xFF35D0BA;
    private static final int GREEN = 0xFF6BE06B;
    private static final int RED = 0xFFFF6B5E;
    private static final int BAR = 0xFF3A404C;

    public MonitorRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected Drawing draw(MonitorBlockEntity monitor) {
        ScreenPart screen = monitor.getScreen();
        if (!screen.isCorner()) {
            return null;
        }
        MonitorContent content = monitor.getContent();
        int count = content.lines().size();
        Layout layout = Layout.of(screen, count);
        float width = (screen.width() * BLOCK - FRAME) / layout.scale();
        float height = (screen.height() * BLOCK - FRAME) / layout.scale();
        Drawing drawing = new Drawing(monitor.getBlockState().getValue(DeviceBlock.FACING), layout.scale() / BLOCK);

        if (monitor.getCabinet() == null || content.lines().isEmpty() && content.errors() == 0) {
            Component message = Component.translatable(monitor.getCabinet() == null
                    ? "monitor.patchbay.not_linked" : "monitor.patchbay.empty");
            String fitted = RuleText.fit(font, message, (int) width - 2 * PADDING);
            drawing.text(fitted, (width - font.width(fitted)) / 2f, height / 2f - 4, DIM);
        }
        float columnWidth = width / layout.columns();
        for (int i = 0; i < count; i++) {
            renderLine(drawing, content.lines().get(i), i / layout.rows() * columnWidth + PADDING,
                    PADDING + i % layout.rows() * LINE_HEIGHT, (int) columnWidth - 2 * PADDING);
        }
        if (content.errors() > 0) {
            drawing.text(RuleText.fit(font, Component.translatable("monitor.patchbay.errors", content.errors()),
                    (int) width - 2 * PADDING), PADDING, height - 11, RED);
        }
        return drawing;
    }

    /** Wartości idą kolumnami w dół. Liczba kolumn jest taka, żeby tekst był jak największy. */
    private record Layout(int columns, int rows, float scale) {
        static Layout of(ScreenPart screen, int lines) {
            float width = screen.width() * BLOCK - FRAME;
            float height = screen.height() * BLOCK - FRAME;
            if (lines == 0) {
                return new Layout(1, 1, Math.min(width, height) / SIZE);
            }
            Layout best = null;
            for (int columns = 1; columns <= Math.min(screen.width(), lines); columns++) {
                int rows = Mth.positiveCeilDiv(lines, columns);
                float scale = Math.min(width / (columns * SIZE), height / (rows * LINE_HEIGHT + PADDING + FOOTER));
                if (best == null || scale > best.scale()) {
                    best = new Layout(columns, rows, scale);
                }
            }
            return best;
        }
    }

    @Override
    protected AABB bounds(MonitorBlockEntity monitor) {
        return monitor.getScreenBox();
    }

    private void renderLine(Drawing drawing, MonitorContent.Line line, float x, int y, int width) {
        drawing.text(RuleText.fit(font, ProbeAdapters.name(line.metric()), width), x, y, NAME);

        int color = line.amount().isEmpty() ? RED : line.active() ? GREEN : TEAL;
        String value = RuleText.fit(font, line.amount().<Component>map(amount -> Component.literal(RuleText.compact(amount)))
                .orElseGet(() -> Component.translatable("monitor.patchbay.no_data")), width);
        drawing.text(value, x, y + 10, color);
        if (line.machine() != Blocks.AIR) {
            String machine = RuleText.fit(font, line.machine().getName(), width - font.width(value) - 6);
            drawing.text(machine, x + width - font.width(machine), y + 10, DIM);
        }
        if (line.amount().isPresent() && line.capacity() > 0) {
            float filled = (float) Mth.clamp(line.amount().get() / line.capacity(), 0, 1) * width;
            drawing.rect(x + filled, y + 19, x + width, y + 21, BAR);
            drawing.rect(x, y + 19, x + filled, y + 21, color);
        }
    }
}
