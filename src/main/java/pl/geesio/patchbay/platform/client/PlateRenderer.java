package pl.geesio.patchbay.platform.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
//? if >=26.1 {
/*import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
*///?} else {
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
//?}

import java.util.ArrayList;
import java.util.List;

/** Rysuje świecące teksty i prostokąty na płytce przyczepionej do ściany. */
public abstract class PlateRenderer<T extends BlockEntity> implements BlockEntityRenderer<T/*? if >=26.1 {*//*, PlateRenderer.State*//*?}*/> {
    protected final Font font;

    protected PlateRenderer(BlockEntityRendererProvider.Context context) {
        font = /*? if >=26.1 {*//*context.font()*//*?} else {*/context.getFont()/*?}*/;
    }

    private record Shape(@Nullable String text, float x1, float y1, float x2, float y2, int color) {}

    /** Treść jednego ekranu. Współrzędne liczą się od jego lewego górnego rogu. */
    public static final class Drawing {
        private final Direction facing;
        private final float scale;
        private final List<Shape> shapes = new ArrayList<>();

        /** @param scale wielkość jednego piksela czcionki w blokach */
        public Drawing(Direction facing, float scale) {
            this.facing = facing;
            this.scale = scale;
        }

        public void text(String text, float x, float y, int color) {
            shapes.add(new Shape(text, x, y, 0, 0, color));
        }

        public void rect(float x1, float y1, float x2, float y2, int color) {
            if (x2 > x1) {
                shapes.add(new Shape(null, x1, y1, x2, y2, color));
            }
        }

        private void place(PoseStack pose) {
            pose.translate(0.5, 0.5, 0.5);
            boolean vertical = facing.getAxis() == Direction.Axis.Y;
            Axis axis = vertical ? Axis.XP : Axis.YP;
            float angle = vertical ? -90 * facing.getStepY() : -facing.toYRot();
            //? if >=26.3
            /*pose.rotateDegrees(axis, angle);*/
            //? if <26.3
            pose.mulPose(axis.rotationDegrees(angle));
            pose.translate(-7 / 16f, 7 / 16f, -6 / 16f + 0.002f); // lewy górny róg ekranu, tuż nad płytką
            pose.scale(scale, -scale, scale);
        }
    }

    /** Null, gdy ten blok niczego nie rysuje. */
    @Nullable
    protected abstract Drawing draw(T entity);

    protected abstract AABB bounds(T entity);

    //? if !fabric && >=1.20.5 {
    @Override
    public AABB getRenderBoundingBox(T entity) {
        return bounds(entity);
    }
    //?}

    /** Ekran wystaje poza blok, więc nie może znikać razem z fragmentem świata, w którym jest jego róg. */
    @Override
    public boolean shouldRenderOffScreen(/*? if <26.1 {*/T entity/*?}*/) {
        return true;
    }

    //? if >=26.1 {
    /*public static final class State extends BlockEntityRenderState {
        @Nullable
        private Drawing drawing;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T entity, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(entity, state, partialTick, camera, breaking);
        state.drawing = draw(entity);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.drawing == null) {
            return;
        }
        int light = LightCoordsUtil.FULL_BRIGHT;
        pose.pushPose();
        state.drawing.place(pose);
        for (Shape shape : state.drawing.shapes) {
            if (shape.text() != null) {
                collector.submitText(pose, shape.x1(), shape.y1(), Component.literal(shape.text()).getVisualOrderText(),
                        false, Font.DisplayMode.NORMAL, light, shape.color(), 0, 0);
                continue;
            }
            //? if >=26.3
            /^collector.submitTextBackground(pose, shape.x1(), shape.y1(), shape.x2(), shape.y2(), shape.color(), Font.DisplayMode.NORMAL, light);^/
            //? if <26.3 {
            collector.submitCustomGeometry(pose, net.minecraft.client.renderer.rendertype.RenderTypes.textBackground(), (last, buffer) -> {
                buffer.addVertex(last, shape.x1(), shape.y1(), 0).setColor(shape.color()).setLight(light);
                buffer.addVertex(last, shape.x1(), shape.y2(), 0).setColor(shape.color()).setLight(light);
                buffer.addVertex(last, shape.x2(), shape.y2(), 0).setColor(shape.color()).setLight(light);
                buffer.addVertex(last, shape.x2(), shape.y1(), 0).setColor(shape.color()).setLight(light);
            });
            //?}
        }
        pose.popPose();
    }
    *///?} else {
    @Override
    public void render(T entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Drawing drawing = draw(entity);
        if (drawing == null) {
            return;
        }
        pose.pushPose();
        drawing.place(pose);
        Matrix4f matrix = pose.last().pose();
        for (Shape shape : drawing.shapes) {
            if (shape.text() != null) {
                font.drawInBatch(shape.text(), shape.x1(), shape.y1(), shape.color(), false, matrix, buffers,
                        Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            } else {
                VertexConsumer buffer = buffers.getBuffer(RenderType.textBackground());
                vertex(buffer, matrix, shape.x1(), shape.y1(), shape.color());
                vertex(buffer, matrix, shape.x1(), shape.y2(), shape.color());
                vertex(buffer, matrix, shape.x2(), shape.y2(), shape.color());
                vertex(buffer, matrix, shape.x2(), shape.y1(), shape.color());
            }
        }
        pose.popPose();
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, float x, float y, int color) {
        //? if >=1.20.5
        buffer.addVertex(matrix, x, y, 0).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        //? if <1.20.5
        /*buffer.vertex(matrix, x, y, 0).color(color).uv2(LightTexture.FULL_BRIGHT).endVertex();*/
    }
    //?}
}
