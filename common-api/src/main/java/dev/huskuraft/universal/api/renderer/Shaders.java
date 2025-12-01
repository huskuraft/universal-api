package dev.huskuraft.universal.api.renderer;

import dev.huskuraft.universal.api.core.ResourceLocation;

public class Shaders {

    //    @Deprecated(since = "1.21.5")
//    POSITION_COLOR_LIGHTMAP,
//    @Deprecated(since = "1.21.5")
//    POSITION,
//    public static final Shader POSITION_COLOR_TEX =
//            Shader.builder()
//                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
//                    .withUniform("ProjMat", UniformType.MATRIX4X4)
//                    .withUniform("ColorModulator", UniformType.VEC4)
//                    .withSampler("Sampler0")
//                    .withVertexFormat(VertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS)
//                    .withLocation(ResourceLocation.vanilla("position_color_tex"))
//                    .withVertexShader(ResourceLocation.vanilla("core/position_color_tex"))
//                    .withFragmentShader(ResourceLocation.vanilla("core/position_color_tex"))
//                    .build();

    public static final Shader POSITION_TEX =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ColorModulator", UniformType.VEC4)
                    .withSampler("Sampler0")
                    .withVertexFormat(VertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS)
                    .withLocation(ResourceLocation.vanilla("position_tex"))
                    .withVertexShader(ResourceLocation.vanilla("core/position_tex"))
                    .withFragmentShader(ResourceLocation.vanilla("core/position_tex"))
                    .build();
    public static final Shader POSITION_COLOR_TEX_LIGHTMAP =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ColorModulator", UniformType.VEC4)
                    .withSampler("Sampler0")
                    .withVertexFormat(VertexFormat.POSITION_COLOR_TEX_LIGHTMAP, VertexFormat.Mode.QUADS)
                    .withLocation(ResourceLocation.vanilla("position_color_tex_lightmap"))
                    .withVertexShader(ResourceLocation.vanilla("core/position_color_tex_lightmap"))
                    .withFragmentShader(ResourceLocation.vanilla("core/position_color_tex_lightmap"))
                    .build();

    public static final Shader POSITION_COLOR =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ColorModulator", UniformType.VEC4)
                    .withSampler("Sampler0")
                    .withVertexFormat(VertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .withLocation(ResourceLocation.vanilla("position_color"))
                    .withVertexShader(ResourceLocation.vanilla("core/position_color"))
                    .withFragmentShader(ResourceLocation.vanilla("core/position_color"))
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
                    .withLocation(ResourceLocation.vanilla("solid"))
                    .withVertexShader(ResourceLocation.vanilla("core/terrain"))
                    .withFragmentShader(ResourceLocation.vanilla("core/terrain"))
                    .build();

    public static final Shader ENTITY_SOLID =
            Shader.builder()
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
                    .withSampler("Sampler1")
                    .withSampler("Sampler2")
                    .withVertexFormat(VertexFormat.BLOCK, VertexFormat.Mode.QUADS)
                    .withLocation(ResourceLocation.vanilla("entity_solid"))
                    .withVertexShader(ResourceLocation.vanilla("core/entity"))
                    .withFragmentShader(ResourceLocation.vanilla("core/entity"))
                    .build();


    public static final Shader ENTITY_TRANSLUCENT_CULL =
            Shader.builder()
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
                    .withSampler("Sampler1")
                    .withSampler("Sampler2")
                    .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withCull(true)
                    .withColorWrite(true)
                    .withDepthWrite(false)
                    .withDepthTestFunction(DepthTestFunction.GL_LEQUAL)

                    .withVertexFormat(VertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS)
                    .withLocation(ResourceLocation.vanilla("entity_translucent"))
                    .withVertexShader(ResourceLocation.vanilla("core/entity"))
                    .withFragmentShader(ResourceLocation.vanilla("core/entity"))
                    .build();
    public static final Shader ENTITY_TRANSLUCENT =
            Shader.builder()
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
                    .withSampler("Sampler1")
                    .withSampler("Sampler2")
                    .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withCull(false)

                    .withVertexFormat(VertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS)
                    .withLocation(ResourceLocation.vanilla("entity_translucent"))
                    .withVertexShader(ResourceLocation.vanilla("core/entity"))
                    .withFragmentShader(ResourceLocation.vanilla("core/entity"))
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
                    .withLocation(ResourceLocation.vanilla("lines"))
                    .withVertexShader(ResourceLocation.vanilla("core/rendertype_lines"))
                    .withFragmentShader(ResourceLocation.vanilla("core/rendertype_lines"))
                    .build();

    public static final Shader GUI =
            Shader.builder()
                    .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                    .withUniform("ProjMat", UniformType.MATRIX4X4)
                    .withUniform("ModelOffset", UniformType.VEC3)
                    .withUniform("ColorModulator", UniformType.VEC4)

                    .withBlend(BlendFunction.TRANSLUCENT)

                    .withVertexFormat(VertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .withLocation(ResourceLocation.vanilla("gui"))
                    .withVertexShader(ResourceLocation.vanilla("core/gui"))
                    .withFragmentShader(ResourceLocation.vanilla("core/gui"))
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
                    .withLocation(ResourceLocation.vanilla("gui_overlay"))
                    .withVertexShader(ResourceLocation.vanilla("core/gui"))
                    .withFragmentShader(ResourceLocation.vanilla("core/gui"))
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
                    .withLocation(ResourceLocation.vanilla("gui_text_highlight"))
                    .withVertexShader(ResourceLocation.vanilla("core/gui"))
                    .withFragmentShader(ResourceLocation.vanilla("core/gui"))
                    .build();


//    @Deprecated(since = "1.21.5")
//    CUTOUT_MIPPED,
//    @Deprecated(since = "1.21.5")
//    CUTOUT,
//    @Deprecated(since = "1.21.5")
//    TRANSLUCENT,
//    @Deprecated(since = "1.21.5")
//    TRANSLUCENT_MOVING_BLOCK,
//    @Deprecated(since = "1.21.3")
//    TRANSLUCENT_NO_CRUMBLING,
//    @Deprecated(since = "1.21.5")
//    ARMOR_CUTOUT_NO_CULL,
//    ENTITY_SOLID,
//    @Deprecated(since = "1.21.5")
//    ENTITY_CUTOUT,
//    @Deprecated(since = "1.21.5")
//    ENTITY_CUTOUT_NO_CULL,
//    @Deprecated(since = "1.21.5")
//    ENTITY_CUTOUT_NO_CULL_Z_OFFSET,
//    @Deprecated(since = "1.21.5")
//    ITEM_ENTITY_TRANSLUCENT_CULL,
//    @Deprecated(since = "1.21.3")
//    ENTITY_TRANSLUCENT_CULL,
//    ENTITY_TRANSLUCENT,
//    @Deprecated(since = "1.21.5")
//    ENTITY_TRANSLUCENT_EMISSIVE,
//    @Deprecated(since = "1.21.5")
//    ENTITY_SMOOTH_CUTOUT,
//    @Deprecated(since = "1.21.5")
//    BEACON_BEAM,
//    @Deprecated(since = "1.21.5")
//    ENTITY_DECAL,
//    @Deprecated(since = "1.21.5")
//    ENTITY_NO_OUTLINE,
//    @Deprecated(since = "1.21.5")
//    ENTITY_SHADOW,
//    @Deprecated(since = "1.21.5")
//    ENTITY_ALPHA,
//    @Deprecated(since = "1.21.5")
//    EYES,
//    @Deprecated(since = "1.21.5")
//    ENERGY_SWIRL,
//    @Deprecated(since = "1.21.5")
//    LEASH,
//    @Deprecated(since = "1.21.5")
//    WATER_MASK,
//    @Deprecated(since = "1.21.5")
//    OUTLINE,
//    @Deprecated(since = "1.21.5")
//    ARMOR_GLINT,
//    @Deprecated(since = "1.21.3")
//    ARMOR_ENTITY_GLINT,
//    @Deprecated(since = "1.21.5")
//    GLINT_TRANSLUCENT,
//    @Deprecated(since = "1.21.5")
//    GLINT,
//    @Deprecated(since = "1.21.3")
//    GLINT_DIRECT,
//    @Deprecated(since = "1.21.5")
//    ENTITY_GLINT,
//    @Deprecated(since = "1.21.3")
//    ENTITY_GLINT_DIRECT,
//    @Deprecated(since = "1.21.5")
//    CRUMBLING,
//    @Deprecated(since = "1.21.5")
//    TEXT,
//    @Deprecated(since = "1.21.5")
//    TEXT_BACKGROUND,
//    @Deprecated(since = "1.21.5")
//    TEXT_INTENSITY,
//    @Deprecated(since = "1.21.5")
//    TEXT_SEE_THROUGH,
//    @Deprecated(since = "1.21.5")
//    TEXT_BACKGROUND_SEE_THROUGH,
//    @Deprecated(since = "1.21.5")
//    TEXT_INTENSITY_SEE_THROUGH,
//    @Deprecated(since = "1.21.5")
//    LIGHTNING,
//    @Deprecated(since = "1.21.5")
//    TRIPWIRE,
//    @Deprecated(since = "1.21.5")
//    END_PORTAL,
//    @Deprecated(since = "1.21.5")
//    END_GATEWAY,
//    LINES,
//    GUI, //("rendertype_gui", VertexFormat.POSITION_COLOR, VertexFormat.Modes.QUADS, null),
//    GUI_OVERLAY, //("rendertype_gui_overlay", VertexFormat.POSITION_COLOR, VertexFormat.Modes.QUADS, null),
//    GUI_TEXT_HIGHLIGHT, //("rendertype_gui_text_highlight", VertexFormat.POSITION_COLOR, VertexFormat.Modes.QUADS, null),
//    GUI_GHOST_RECIPE_OVERLAY,;

    public static Shader[] values() {
        return new Shader[]{
//            POSITION_COLOR_TEX,
                POSITION_TEX,
                POSITION_COLOR_TEX_LIGHTMAP,
                POSITION_COLOR,
                SOLID,
                ENTITY_SOLID,
                ENTITY_TRANSLUCENT_CULL,
                ENTITY_TRANSLUCENT,
                LINES,
                GUI,
                GUI_OVERLAY,
                GUI_TEXT_HIGHLIGHT,
        };
    }

}
