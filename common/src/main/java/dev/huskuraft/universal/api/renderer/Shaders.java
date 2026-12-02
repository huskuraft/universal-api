package dev.huskuraft.universal.api.renderer;

import dev.huskuraft.universal.api.core.ResourceLocation;

public class Shaders {

    public static final Shader POSITION_TEX =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ColorModulator", UniformType.VEC4)
                    .withSampler("Sampler0")
                    .withVertexFormat(VertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withId(ResourceLocation.universal("position_texture"))
                    .withShader(ResourceLocation.universal("core/position_texture"))
                    .build();

    public static final Shader POSITION_COLOR =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ColorModulator", UniformType.VEC4)
                    .withSampler("Sampler0")
                    .withCull(false)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withVertexFormat(VertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .withId(ResourceLocation.universal("position_color"))
                    .withShader(ResourceLocation.universal("core/position_color"))
                    .build();

    public static final Shader SOLID =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ModelOffset", UniformType.VEC3)
                    .withUniform("ColorModulator", UniformType.VEC4)
                    .withUniform("FogStart", UniformType.FLOAT)
                    .withUniform("FogEnd", UniformType.FLOAT)
                    .withUniform("FogColor", UniformType.VEC4)

                    .withSampler("Sampler0")
                    .withSampler("Sampler2")
                    .withVertexFormat(VertexFormat.BLOCK, VertexFormat.Mode.QUADS)
                    .withDepthWrite(false)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.GL_NEVER)
                    .withId(ResourceLocation.universal("block"))
                    .withShader(ResourceLocation.universal("core/block"))
                    .build();

    public static final Shader ENTITY_SOLID =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ModelOffset", UniformType.VEC3)
                    .withUniform("ColorModulator", UniformType.VEC4)
                    .withUniform("FogStart", UniformType.FLOAT)
                    .withUniform("FogEnd", UniformType.FLOAT)
                    .withUniform("FogColor", UniformType.VEC4)

                    .withSampler("Sampler0")
                    .withSampler("Sampler2")
                    .withDepthTestFunction(DepthTestFunction.GL_NEVER)
                    .withVertexFormat(VertexFormat.BLOCK, VertexFormat.Mode.QUADS)
                    .withDepthWrite(false)
                    .withCull(false)
                    .withId(ResourceLocation.universal("block_solid"))
                    .withShader(ResourceLocation.universal("core/block"))
                    .build();


    public static final Shader ENTITY_TRANSLUCENT =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ModelOffset", UniformType.VEC3)
                    .withUniform("ColorModulator", UniformType.VEC4)
                    .withUniform("FogStart", UniformType.FLOAT)
                    .withUniform("FogEnd", UniformType.FLOAT)
                    .withUniform("FogColor", UniformType.VEC4)

                    .withSampler("Sampler0")
                    // core/block samples the lightmap; an undeclared sampler is left unbound and
                    // reads texture unit 0 (the block atlas) on the 1.21.5+ pipeline modules.
                    .withSampler("Sampler2")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthWrite(false)
                    .withCull(false)


                    .withVertexFormat(VertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS)
                    .withId(ResourceLocation.universal("block_translucent"))
                    .withShader(ResourceLocation.universal("core/block"))
                    .build();

    public static final Shader LINES =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ModelOffset", UniformType.VEC3)
                    .withUniform("ColorModulator", UniformType.VEC4)
                    .withUniform("FogStart", UniformType.FLOAT)
                    .withUniform("FogEnd", UniformType.FLOAT)
                    .withUniform("FogShape", UniformType.INT)
                    .withUniform("FogColor", UniformType.VEC4)

                    .withUniform("LineWidth", UniformType.FLOAT)
                    .withUniform("ScreenSize", UniformType.VEC2)

                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withCull(false)

                    // core/lines reads Normal (the line's direction), as every lines.json declares and
                    // vanilla's own lines use; POSITION_COLOR left it unbound.
                    .withVertexFormat(VertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES)
                    .withId(ResourceLocation.universal("lines"))
                    .withShader(ResourceLocation.universal("core/lines"))
                    .build();

    public static final Shader GUI =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ModelOffset", UniformType.VEC3)
                    .withUniform("ColorModulator", UniformType.VEC4)

                    .withBlend(BlendFunction.TRANSLUCENT)

                    .withVertexFormat(VertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .withId(ResourceLocation.universal("gui"))
                    .withShader(ResourceLocation.universal("core/position_color"))
                    .build();

    public static final Shader GUI_OVERLAY =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ModelOffset", UniformType.VEC3)
                    .withUniform("ColorModulator", UniformType.VEC4)

                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.GL_NEVER)
                    .withDepthWrite(false)

                    .withVertexFormat(VertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .withId(ResourceLocation.universal("gui_overlay"))
                    .withShader(ResourceLocation.universal("core/position_color"))
                    .build();

    public static final Shader GUI_TEXT_HIGHLIGHT =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ModelOffset", UniformType.VEC3)
                    .withUniform("ColorModulator", UniformType.VEC4)

                    // Additive, like vanilla's own text highlight since 1.21.6; see RenderLayers.GUI_TEXT_HIGHLIGHT.
                    .withBlend(BlendFunction.ADDITIVE)
                    .withDepthTestFunction(DepthTestFunction.GL_NEVER)

                    .withVertexFormat(VertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .withId(ResourceLocation.universal("gui_text_highlight"))
                    .withShader(ResourceLocation.universal("core/position_color"))
                    .build();


    public static Shader TINTED_OUTLINE = Shader.builder()
            .withUniform("ModelViewMat", UniformType.MATRIX4X4)
            .withUniform("ProjMat", UniformType.MATRIX4X4)
            .withUniform("ColorModulator", UniformType.VEC4)
            .withUniform("FogStart", UniformType.FLOAT)
            .withUniform("FogEnd", UniformType.FLOAT)
            .withUniform("FogColor", UniformType.VEC4)
            .withUniform("FogShape", UniformType.INT)
            .withUniform("GameTime", UniformType.FLOAT)
            .withUniform("TintColor", UniformType.VEC4)
            .withSampler("Sampler0")
            .withSampler("Sampler2")

            .withDepthTestFunction(DepthTestFunction.GL_LEQUAL)
            .withBlend(BlendFunction.TRANSLUCENT)
            .withVertexFormat(VertexFormat.BLOCK, VertexFormat.Mode.QUADS)
            .withCull(false)
            .withId(ResourceLocation.universal("block_tinted"))
            .withShader(ResourceLocation.universal("core/block_tinted"))
            .build();

    public static Shader[] values() {
        return new Shader[]{
                POSITION_TEX,
                POSITION_COLOR,
                SOLID,
                ENTITY_SOLID,
                ENTITY_TRANSLUCENT,
                LINES,
                GUI,
                GUI_OVERLAY,
                GUI_TEXT_HIGHLIGHT,
                TINTED_OUTLINE
        };
    }

}
