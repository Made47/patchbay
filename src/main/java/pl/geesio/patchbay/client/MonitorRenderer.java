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
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix4f;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.device.MonitorBlockEntity;
import pl.geesio.patchbay.device.MonitorContent;

/** Rysuje treść ekranu monitora. Świeci w ciemności. */
public class MonitorRenderer implements BlockEntityRenderer<MonitorBlockEntity> {
    /** Układ ekranu w pikselach czcionki; ramka zabiera po jednym pikselu tekstury z każdej strony. */
    private static final int SIZE = 112;
    private static final float SCALE = 14 / 16f / SIZE;
    private static final int PADDING = 4;
    private static final int WIDTH = SIZE - 2 * PADDING;
    private static final int LINE_HEIGHT = 24;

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
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        Direction facing = monitor.getBlockState().getValue(DeviceBlock.FACING);
        pose.mulPose(switch (facing) {
            case UP -> Axis.XP.rotationDegrees(-90);
            case DOWN -> Axis.XP.rotationDegrees(90);
            default -> Axis.YP.rotationDegrees(-facing.toYRot());
        });
        pose.translate(-7 / 16f, 7 / 16f, -6 / 16f + 0.002f); // lewy górny róg ekranu, tuż nad płytką
        pose.scale(SCALE, -SCALE, SCALE);
        Matrix4f matrix = pose.last().pose();

        MonitorContent content = monitor.getContent();
        if (monitor.getCabinet() == null || content.lines().isEmpty() && content.errors() == 0) {
            Component message = Component.translatable(monitor.getCabinet() == null
                    ? "monitor.patchbay.not_linked" : "monitor.patchbay.empty");
            String fitted = RuleText.fit(font, message, WIDTH);
            text(matrix, buffers, fitted, (SIZE - font.width(fitted)) / 2f, SIZE / 2f - 4, DIM);
        }
        for (int i = 0; i < content.lines().size(); i++) {
            renderLine(matrix, buffers, content.lines().get(i), PADDING + i * LINE_HEIGHT);
        }
        if (content.errors() > 0) {
            text(matrix, buffers, RuleText.fit(font, Component.translatable("monitor.patchbay.errors", content.errors()), WIDTH),
                    PADDING, SIZE - 11, RED);
        }
        pose.popPose();
    }

    private void renderLine(Matrix4f matrix, MultiBufferSource buffers, MonitorContent.Line line, int y) {
        text(matrix, buffers, RuleText.fit(font, ProbeAdapters.name(line.metric()), WIDTH), PADDING, y, NAME);

        int color = line.amount().isEmpty() ? RED : line.active() ? GREEN : TEAL;
        String value = RuleText.fit(font, line.amount().<Component>map(amount -> Component.literal(RuleText.compact(amount)))
                .orElseGet(() -> Component.translatable("monitor.patchbay.no_data")), WIDTH);
        text(matrix, buffers, value, PADDING, y + 10, color);
        if (line.machine() != Blocks.AIR) {
            String machine = RuleText.fit(font, line.machine().getName(), WIDTH - font.width(value) - 6);
            text(matrix, buffers, machine, PADDING + WIDTH - font.width(machine), y + 10, DIM);
        }
        if (line.amount().isPresent() && line.capacity() > 0) {
            float filled = (float) Mth.clamp(line.amount().get() / line.capacity(), 0, 1) * WIDTH;
            VertexConsumer buffer = buffers.getBuffer(RenderType.textBackground());
            rect(matrix, buffer, PADDING + filled, y + 19, PADDING + WIDTH, y + 21, BAR);
            rect(matrix, buffer, PADDING, y + 19, PADDING + filled, y + 21, color);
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
