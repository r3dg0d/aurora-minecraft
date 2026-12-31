package dev.vincentchambers.aurora.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
//#if MC >= 26.2
import com.mojang.renderpearl.api.GpuFormat;
//#endif
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
//#if MC >= 26.2
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
//#endif
import dev.vincentchambers.aurora.Aurora;
import net.minecraft.client.gui.GuiPipeline;
//#if MC >= 26.2
import net.minecraft.client.renderer.BindGroupLayouts;
//#endif
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Pipeline definitions. Compiled lazily by the game's own cache, which also recompiles them on resource reload. */
public final class AuroraPipelines {
    //#if MC >= 26.2
    static final VertexFormat SHAPE_FORMAT = VertexFormat.builder(0)
        .addAttribute(DefaultVertexFormat.POSITION_SEMANTIC_NAME, GpuFormat.RGB32_FLOAT)
        .addAttribute(DefaultVertexFormat.COLOR_SEMANTIC_NAME, GpuFormat.RGBA8_UNORM)
        .addAttribute(DefaultVertexFormat.UV0_SEMANTIC_NAME, GpuFormat.RG32_FLOAT)
        .addAttribute(DefaultVertexFormat.UV1_SEMANTIC_NAME, GpuFormat.RG16_SINT)
        .addAttribute(DefaultVertexFormat.UV2_SEMANTIC_NAME, GpuFormat.RG16_SINT)
        .addAttribute(DefaultVertexFormat.LINE_WIDTH_SEMANTIC_NAME, GpuFormat.R32_FLOAT)
        .build();
    //#else
    //$$ static final VertexFormat SHAPE_FORMAT = VertexFormat.builder()
    //$$     .add("Position", com.mojang.blaze3d.vertex.VertexFormatElement.POSITION).add("Color", com.mojang.blaze3d.vertex.VertexFormatElement.COLOR)
    //$$     .add("UV0", com.mojang.blaze3d.vertex.VertexFormatElement.UV0).add("UV1", com.mojang.blaze3d.vertex.VertexFormatElement.UV1)
    //$$     .add("UV2", com.mojang.blaze3d.vertex.VertexFormatElement.UV2).add("LineWidth", com.mojang.blaze3d.vertex.VertexFormatElement.LINE_WIDTH)
    //$$     .build();
    //#endif

    //#if MC >= 26.4
    static final GuiPipeline SHAPE = GuiPipeline.of(() -> shape("shape").build());
    static final GuiPipeline GLASS = GuiPipeline.of(() -> textures(shape("glass"), "Sampler0", "Sampler1").build());
    //#else
    //$$ static final RenderPipeline SHAPE = shape("shape").build();
    //$$ static final RenderPipeline GLASS = textures(shape("glass"), "Sampler0", "Sampler1").build();
    //#endif

    static final RenderPipeline BLUR_DOWN = textures(fullscreen("blur_down"), "InSampler").build();
    static final RenderPipeline BLUR_UP = textures(fullscreen("blur_up"), "InSampler").build();
    static final RenderPipeline MENU_SKY = fullscreen("menu_sky").build();
    static final RenderPipeline SCENE_MAP = fullscreen("scene_map").build();
    static final RenderPipeline SCENE_COARSE = textures(fullscreen("scene_coarse"), "InSampler").build();
    static final RenderPipeline SCENE = textures(fullscreen("scene"), "Sampler0", "Sampler1").build();
    static final RenderPipeline SCENE_FINISH = textures(fullscreen("scene_finish"), "Sampler0", "Sampler1").build();
    static final RenderPipeline SKY_AURORA = fullscreen("sky_aurora").build();
    static final RenderPipeline SKY_AURORA_COMPOSITE = textures(fullscreen("sky_aurora_composite"), "InSampler").withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE)).build();
    static final RenderPipeline BLOOM_BRIGHT = textures(fullscreen("bloom_bright"), "InSampler").build();
    static final RenderPipeline GRADE = textures(fullscreen("grade"), "Sampler0", "Sampler1").build();
    static final RenderPipeline PHOTO_FOCUS = textures(fullscreen("photo_focus"), "Sampler0", "Sampler1").build();
    static final RenderPipeline PHOTO_GRADE = textures(fullscreen("photo_grade"), "Sampler0", "Sampler1").build();

    private AuroraPipelines() {
    }

    //#if MC < 26.3
    //$$ public static RenderPipeline loadingBar() {
    //$$     return SHAPE;
    //$$ }
    //#endif

    private static RenderPipeline.Builder shape(String fragment) {
        return RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(id("pipeline/" + fragment))
            .withVertexShader(id("core/shape"))
            .withFragmentShader(id("core/" + fragment))
            //#if MC >= 26.2
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withVertexBinding(0, SHAPE_FORMAT)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            //#else
            //$$ .withUniform("Projection", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
            //$$ .withUniform("DynamicTransforms", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
            //$$ .withVertexFormat(SHAPE_FORMAT, VertexFormat.Mode.QUADS)
            //#endif
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
    }

    private static RenderPipeline.Builder fullscreen(String fragment) {
        return RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(id("pipeline/" + fragment))
            //#if MC >= 26.4
            .withVertexShader("core/screentriangle")
            //#else
            //$$ .withVertexShader("core/screenquad")
            //#endif
            .withFragmentShader(id("core/" + fragment))
            //#if MC >= 26.2
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            //#else
            //$$ .withUniform("DynamicTransforms", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
            //$$ .withVertexFormat(com.mojang.blaze3d.vertex.DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
            //#endif
            .withColorTargetState(ColorTargetState.DEFAULT);
    }

    private static RenderPipeline.Builder textures(RenderPipeline.Builder builder, String... names) {
        //#if MC >= 26.2
        return builder.withBindGroupLayout(names.length == 1 ? BindGroupLayouts.IN_SAMPLER : BindGroupLayouts.SAMPLER0_SAMPLER1);
        //#else
        //$$ for (String name : names) {
        //$$     builder.withSampler(name);
        //$$ }
        //$$ return builder;
        //#endif
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Aurora.MOD_ID, path);
    }
}
