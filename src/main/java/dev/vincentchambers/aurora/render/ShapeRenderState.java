package dev.vincentchambers.aurora.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;
import org.jspecify.annotations.Nullable;

/** One SDF quad. Colours are per corner (top-left, top-right, bottom-right, bottom-left) so any fill can be a gradient. */
record ShapeRenderState(
    GuiPipeline pipeline,
    Matrix3x2f pose,
    int mode,
    float amount,
    float param,
    float x,
    float y,
    float w,
    float h,
    float expand,
    int radiiTop,
    int radiiBottom,
    int c0,
    int c1,
    int c2,
    int c3,
    @Nullable ScreenRectangle scissorArea,
    @Nullable ScreenRectangle bounds
) implements GuiElementRenderState {
    static final int FILL = 0;
    static final int STROKE = 1;
    static final int SHADOW = 2;
    static final int RING = 3;
    static final int GLASS = 4;
    static final int BACKDROP = 5;
    static final int LIGHT = 6;
    static final int WAVE = 7;
    static final int INSET = 8;

    static @Nullable ScreenRectangle bounds(Matrix3x2f pose, float x, float y, float w, float h, float expand, @Nullable ScreenRectangle scissor) {
        int x0 = (int) Math.floor(x - expand);
        int y0 = (int) Math.floor(y - expand);
        ScreenRectangle r = new ScreenRectangle(x0, y0, (int) Math.ceil(x + w + expand) - x0, (int) Math.ceil(y + h + expand) - y0).transformMaxBounds(pose);
        return scissor == null ? r : scissor.intersection(r);
    }

    @Override
    public TextureSetup textureSetup() {
        // Resolved when the mesh is built, after the blur targets exist for this frame's window size.
        return this.mode == GLASS || this.mode == BACKDROP ? BlurEngine.textures() : TextureSetup.noTexture();
    }

    @Override
    public void buildVertices(VertexConsumer out) {
        float hw = this.w * 0.5F;
        float hh = this.h * 0.5F;
        float ex = hw + this.expand;
        float ey = hh + this.expand;
        this.vertex(out, -ex, -ey, hw, hh, this.c0);
        this.vertex(out, -ex, ey, hw, hh, this.c3);
        this.vertex(out, ex, ey, hw, hh, this.c2);
        this.vertex(out, ex, -ey, hw, hh, this.c1);
    }

    private void vertex(VertexConsumer out, float lx, float ly, float hw, float hh, int color) {
        Vector2f p = this.pose.transformPosition(this.x + hw + lx, this.y + hh + ly, new Vector2f());
        out.addVertex(p.x, p.y, this.mode + this.amount * 0.499F)
            .setColor(color)
            .setUv(lx, ly)
            .setUv1(Math.round(hw * 16.0F), Math.round(hh * 16.0F))
            .setUv2(this.radiiTop, this.radiiBottom)
            .setLineWidth(this.param);
    }
}
