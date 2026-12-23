package pl.geesio.patchbay.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.device.MonitorBlockEntity;
import pl.geesio.patchbay.device.MonitorContent;
import pl.geesio.patchbay.device.ScreenPart;

/** Rysuje treść ekranu, także połączonego z kilku monitorów. Świeci w ciemności. */
public class MonitorRenderer implements BlockEntityRenderer<MonitorBlockEntity> {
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

    private final Font font;

    public MonitorRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    @Override
    public void render(MonitorBlockEntity monitor, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        ScreenPart screen = monitor.getScreen();
        if (!screen.isCorner()) {
            return;
        }
        MonitorContent content = monitor.getContent();
        int count = content.lines().size();
        Layout layout = Layout.of(screen, count);
        float width = (screen.width() * BLOCK - FRAME) / layout.scale();
        float height = (screen.height() * BLOCK - FRAME) / layout.scale();
        float scale = layout.scale() / BLOCK;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        Direction facing = monitor.getBlockState().getValue(DeviceBlock.FACING);
        pose.mulPose(switch (facing) {
            case UP -> Axis.XP.rotationDegrees(-90);
            case DOWN -> Axis.XP.rotationDegrees(90);
            default -> Axis.YP.rotationDegrees(-facing.toYRot());
        });
        pose.translate(-7 / 16f, 7 / 16f, -6 / 16f + 0.002f); // lewy górny róg ekranu, tuż nad płytką
        pose.scale(scale, -scale, scale);
        Matrix4f matrix = pose.last().pose();

        if (monitor.getCabinet() == null || content.lines().isEmpty() && content.errors() == 0) {
            Component message = Component.translatable(monitor.getCabinet() == null
                    ? "monitor.patchbay.not_linked" : "monitor.patchbay.empty");
            String fitted = RuleText.fit(font, message, (int) width - 2 * PADDING);
            text(matrix, buffers, fitted, (width - font.width(fitted)) / 2f, height / 2f - 4, DIM);
        }
        float columnWidth = width / layout.columns();
        for (int i = 0; i < count; i++) {
            renderLine(matrix, buffers, content.lines().get(i), i / layout.rows() * columnWidth + PADDING,
                    PADDING + i % layout.rows() * LINE_HEIGHT, (int) columnWidth - 2 * PADDING);
        }
        if (content.errors() > 0) {
            text(matrix, buffers, RuleText.fit(font, Component.translatable("monitor.patchbay.errors", content.errors()),
                    (int) width - 2 * PADDING), PADDING, height - 11, RED);
        }
        pose.popPose();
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

    /** Ekran wystaje poza blok, więc nie może znikać razem z fragmentem świata, w którym jest jego róg. */
    @Override
    public boolean shouldRenderOffScreen(MonitorBlockEntity monitor) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(MonitorBlockEntity monitor) {
        ScreenPart screen = monitor.getScreen();
        BlockPos pos = monitor.getBlockPos();
        return AABB.encapsulatingFullBlocks(pos, ScreenPart.offset(pos, monitor.getBlockState().getValue(DeviceBlock.FACING),
                screen.width() - 1, screen.height() - 1));
    }

    private void renderLine(Matrix4f matrix, MultiBufferSource buffers, MonitorContent.Line line, float x, int y, int width) {
        text(matrix, buffers, RuleText.fit(font, ProbeAdapters.name(line.metric()), width), x, y, NAME);

        int color = line.amount().isEmpty() ? RED : line.active() ? GREEN : TEAL;
        String value = RuleText.fit(font, line.amount().<Component>map(amount -> Component.literal(RuleText.compact(amount)))
                .orElseGet(() -> Component.translatable("monitor.patchbay.no_data")), width);
        text(matrix, buffers, value, x, y + 10, color);
        if (line.machine() != Blocks.AIR) {
            String machine = RuleText.fit(font, line.machine().getName(), width - font.width(value) - 6);
            text(matrix, buffers, machine, x + width - font.width(machine), y + 10, DIM);
        }
        if (line.amount().isPresent() && line.capacity() > 0) {
            float filled = (float) Mth.clamp(line.amount().get() / line.capacity(), 0, 1) * width;
            VertexConsumer buffer = buffers.getBuffer(RenderType.textBackground());
            rect(matrix, buffer, x + filled, y + 19, x + width, y + 21, BAR);
            rect(matrix, buffer, x, y + 19, x + filled, y + 21, color);
        }
    }

    private void text(Matrix4f matrix, MultiBufferSource buffers, String text, float x, float y, int color) {
        font.drawInBatch(text, x, y, color, false, matrix, buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
    }

    private static void rect(Matrix4f matrix, VertexConsumer buffer, float x1, float y1, float x2, float y2, int color) {
        buffer.addVertex(matrix, x1, y1, 0).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        buffer.addVertex(matrix, x1, y2, 0).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        buffer.addVertex(matrix, x2, y2, 0).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        buffer.addVertex(matrix, x2, y1, 0).setColor(color).setLight(LightTexture.FULL_BRIGHT);
    }
}
