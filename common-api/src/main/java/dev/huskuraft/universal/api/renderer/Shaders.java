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
                    .withLocation(ResourceLocation.universal("position_texture"))
                    .withVertexShader(ResourceLocation.universal("core/position_texture"))
                    .withFragmentShader(ResourceLocation.universal("core/position_texture"))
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
                    .withLocation(ResourceLocation.universal("position_color"))
                    .withVertexShader(ResourceLocation.universal("core/position_color"))
                    .withFragmentShader(ResourceLocation.universal("core/position_color"))
                    .build();

    public static final Shader SOLID =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ModelOffset", UniformType.VEC3)
                    .withUniform("ColorModulator", UniformType.VEC4)
                    .withUniform("FogStart", UniformType.FLOAT)
                    .withUniform("FogEnd", UniformType.FLOAT)
                    .withUniform("FogShape", UniformType.INT)
                    .withUniform("FogColor", UniformType.VEC4)

                    .withSampler("Sampler0")
                    .withSampler("Sampler2")
                    .withVertexFormat(VertexFormat.BLOCK, VertexFormat.Mode.QUADS)
                    .withDepthTestFunction(DepthTestFunction.GL_NEVER)
                    .withLocation(ResourceLocation.universal("block"))
                    .withVertexShader(ResourceLocation.universal("core/block"))
                    .withFragmentShader(ResourceLocation.universal("core/block"))
                    .build();

    public static final Shader ENTITY_SOLID = Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ModelOffset", UniformType.VEC3)
                    .withUniform("ColorModulator", UniformType.VEC4)
                    .withUniform("FogStart", UniformType.FLOAT)
                    .withUniform("FogEnd", UniformType.FLOAT)
                    .withUniform("FogShape", UniformType.INT)
                    .withUniform("FogColor", UniformType.VEC4)
                    .withUniform("Light0_Direction", UniformType.VEC3)
                    .withUniform("Light1_Direction", UniformType.VEC3)

                    .withSampler("Sampler0")
                    .withDepthTestFunction(DepthTestFunction.GL_NEVER)
                    .withVertexFormat(VertexFormat.BLOCK, VertexFormat.Mode.QUADS)
                    .withCull(false)
                    .withLocation(ResourceLocation.universal("block"))
                    .withVertexShader(ResourceLocation.universal("core/block"))
                    .withFragmentShader(ResourceLocation.universal("core/block"))
                    .build();


    public static final Shader ENTITY_TRANSLUCENT = Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ModelOffset", UniformType.VEC3)
                    .withUniform("ColorModulator", UniformType.VEC4)
                    .withUniform("FogStart", UniformType.FLOAT)
                    .withUniform("FogEnd", UniformType.FLOAT)
                    .withUniform("FogShape", UniformType.INT)
                    .withUniform("FogColor", UniformType.VEC4)
                    .withUniform("Light0_Direction", UniformType.VEC3)
                    .withUniform("Light1_Direction", UniformType.VEC3)

                    .withSampler("Sampler0")
                    .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthWrite(false)
                    .withCull(false)


                    .withVertexFormat(VertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS)
                    .withLocation(ResourceLocation.universal("block"))
                    .withVertexShader(ResourceLocation.universal("core/block"))
                    .withFragmentShader(ResourceLocation.universal("core/block"))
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

                    .withVertexFormat(VertexFormat.POSITION_COLOR, VertexFormat.Mode.LINES)
                    .withLocation(ResourceLocation.universal("lines"))
                    .withVertexShader(ResourceLocation.universal("core/lines"))
                    .withFragmentShader(ResourceLocation.universal("core/lines"))
                    .build();

    public static final Shader GUI =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ModelOffset", UniformType.VEC3)
                    .withUniform("ColorModulator", UniformType.VEC4)

                    .withBlend(BlendFunction.TRANSLUCENT)

                    .withVertexFormat(VertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .withLocation(ResourceLocation.universal("position_color"))
                    .withVertexShader(ResourceLocation.universal("core/position_color"))
                    .withFragmentShader(ResourceLocation.universal("core/position_color"))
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
                    .withLocation(ResourceLocation.universal("position_color"))
                    .withVertexShader(ResourceLocation.universal("core/position_color"))
                    .withFragmentShader(ResourceLocation.universal("core/position_color"))
                    .build();

    public static final Shader GUI_TEXT_HIGHLIGHT =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ModelOffset", UniformType.VEC3)
                    .withUniform("ColorModulator", UniformType.VEC4)

                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.GL_NEVER)
                    .withColorLogic(LogicOp.OR_REVERSE_LOGIC)

                    .withVertexFormat(VertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .withLocation(ResourceLocation.universal("position_color"))
                    .withVertexShader(ResourceLocation.universal("core/position_color"))
                    .withFragmentShader(ResourceLocation.universal("core/position_color"))
                    .build();


    public static Shader TINTED_OUTLINE = Shader.builder()
            .withUniform("ModelViewMat", UniformType.MATRIX4X4)
            .withUniform("ProjMat", UniformType.MATRIX4X4)
            .withUniform("ChunkOffset", UniformType.VEC3)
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
            .withLocation(ResourceLocation.universal("block_tinted"))
            .withVertexShader(ResourceLocation.universal("core/block_tinted"))
            .withFragmentShader(ResourceLocation.universal("core/block_tinted"))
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
