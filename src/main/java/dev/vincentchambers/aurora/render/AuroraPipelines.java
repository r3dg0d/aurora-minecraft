package dev.vincentchambers.aurora.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.vincentchambers.aurora.Aurora;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Pipeline definitions. Compiled lazily by the game's own cache, which also recompiles them on resource reload. */
public final class AuroraPipelines {
    static final VertexFormat SHAPE_FORMAT = VertexFormat.builder(0)
        .addAttribute(DefaultVertexFormat.POSITION_SEMANTIC_NAME, GpuFormat.RGB32_FLOAT)
        .addAttribute(DefaultVertexFormat.COLOR_SEMANTIC_NAME, GpuFormat.RGBA8_UNORM)
        .addAttribute(DefaultVertexFormat.UV0_SEMANTIC_NAME, GpuFormat.RG32_FLOAT)
        .addAttribute(DefaultVertexFormat.UV1_SEMANTIC_NAME, GpuFormat.RG16_SINT)
        .addAttribute(DefaultVertexFormat.UV2_SEMANTIC_NAME, GpuFormat.RG16_SINT)
        .addAttribute(DefaultVertexFormat.LINE_WIDTH_SEMANTIC_NAME, GpuFormat.R32_FLOAT)
        .build();

    static final GuiPipeline SHAPE = GuiPipeline.of(() -> shape("shape").build());
    static final GuiPipeline GLASS = GuiPipeline.of(() -> shape("glass").withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1).build());

    static final RenderPipeline BLUR_DOWN = fullscreen("blur_down").withBindGroupLayout(BindGroupLayouts.IN_SAMPLER).build();
    static final RenderPipeline BLUR_UP = fullscreen("blur_up").withBindGroupLayout(BindGroupLayouts.IN_SAMPLER).build();
    static final RenderPipeline MENU_SKY = fullscreen("menu_sky").build();
    static final RenderPipeline SKY_AURORA = fullscreen("sky_aurora").withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE)).build();
    static final RenderPipeline BLOOM_BRIGHT = fullscreen("bloom_bright").withBindGroupLayout(BindGroupLayouts.IN_SAMPLER).build();
    static final RenderPipeline GRADE = fullscreen("grade").withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1).build();

    private AuroraPipelines() {
    }

    private static RenderPipeline.Builder shape(String fragment) {
        return RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(id("pipeline/" + fragment))
            .withVertexShader(id("core/shape"))
            .withFragmentShader(id("core/" + fragment))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withVertexBinding(0, SHAPE_FORMAT)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
    }

    private static RenderPipeline.Builder fullscreen(String fragment) {
        return RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(id("pipeline/" + fragment))
            .withVertexShader("core/screentriangle")
            .withFragmentShader(id("core/" + fragment))
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withColorTargetState(ColorTargetState.DEFAULT);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Aurora.MOD_ID, path);
    }
}
