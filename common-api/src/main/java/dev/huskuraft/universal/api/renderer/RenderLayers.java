package dev.huskuraft.universal.api.renderer;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.renderer.programs.RenderState;
import dev.huskuraft.universal.api.texture.TextureFactory;

public abstract class RenderLayers {

    protected static final ResourceLocation BLOCK_ATLAS_LOCATION = TextureFactory.getInstance().getBlockAtlasTexture().resource();

    protected static final RenderState.TextureState NO_TEXTURE = RenderState.TextureState.create("no_texture", null, false, false);
    protected static final RenderState.TextureState BLOCK_SHEET_MIPPED_TEXTURE = RenderState.TextureState.create("block_sheet_mipped", BLOCK_ATLAS_LOCATION, false, true);
    protected static final RenderState.TextureState BLOCK_SHEET_TEXTURE = RenderState.TextureState.create("block_sheet_mipped", BLOCK_ATLAS_LOCATION, false, false);

    protected static final RenderState.TransparencyState NO_TRANSPARENCY = RenderState.TransparencyState.create("no_transparency", BlendFunction.NO);
    protected static final RenderState.TransparencyState ADDITIVE_TRANSPARENCY = RenderState.TransparencyState.create("additive_transparency", BlendFunction.ADDITIVE);
    protected static final RenderState.TransparencyState LIGHTNING_TRANSPARENCY = RenderState.TransparencyState.create("lightning_transparency", BlendFunction.LIGHTNING);
    protected static final RenderState.TransparencyState GLINT_TRANSPARENCY = RenderState.TransparencyState.create("glint_transparency", BlendFunction.GLINT);
    protected static final RenderState.TransparencyState TRANSLUCENT_TRANSPARENCY = RenderState.TransparencyState.create("translucent_transparency", BlendFunction.TRANSLUCENT);

    protected static final RenderState.ShaderState NO_SHADER_STATE = RenderState.ShaderState.create("none", null);
//    protected static final RenderState.ShaderState POSITION_COLOR_LIGHTMAP_SHADER_STATE = RenderState.ShaderState.create("position_color_lightmap", Shaders.POSITION_COLOR_LIGHTMAP);
//    protected static final RenderState.ShaderState POSITION_SHADER_STATE = RenderState.ShaderState.create("position", Shaders.POSITION);
//    protected static final RenderState.ShaderState POSITION_COLOR_TEX_SHADER_STATE = RenderState.ShaderState.create("position_color_tex", Shaders.POSITION_COLOR_TEX);
    protected static final RenderState.ShaderState POSITION_TEX_SHADER_STATE = RenderState.ShaderState.create("position_tex", Shaders.POSITION_TEX);
    protected static final RenderState.ShaderState POSITION_COLOR_TEX_LIGHTMAP_SHADER_STATE = RenderState.ShaderState.create("position_color_tex_lightmap", Shaders.POSITION_COLOR_TEX_LIGHTMAP);
    protected static final RenderState.ShaderState POSITION_COLOR_SHADER_STATE = RenderState.ShaderState.create("position_color", Shaders.POSITION_COLOR);
    protected static final RenderState.ShaderState SOLID_SHADER_STATE = RenderState.ShaderState.create("solid", Shaders.SOLID);
    protected static final RenderState.ShaderState ENTITY_SOLID_SHADER_STATE = RenderState.ShaderState.create("entity_solid", Shaders.ENTITY_SOLID);
    protected static final RenderState.ShaderState ENTITY_TRANSLUCENT_CULL_SHADER_STATE = RenderState.ShaderState.create("entity_translucent_cull", Shaders.ENTITY_TRANSLUCENT_CULL);
    protected static final RenderState.ShaderState ENTITY_TRANSLUCENT_SHADER_STATE = RenderState.ShaderState.create("entity_translucent", Shaders.ENTITY_TRANSLUCENT);
    protected static final RenderState.ShaderState LINES_SHADER_STATE = RenderState.ShaderState.create("lines", Shaders.LINES);
    public static final RenderState.ShaderState GUI_SHADER_STATE = RenderState.ShaderState.create("gui", Shaders.GUI);
    public static final RenderState.ShaderState GUI_OVERLAY_SHADER_STATE = RenderState.ShaderState.create("gui_overlay", Shaders.GUI_OVERLAY);
    public static final RenderState.ShaderState GUI_TEXT_HIGHLIGHT_SHADER_STATE = RenderState.ShaderState.create("gui_text_highlight", Shaders.GUI_TEXT_HIGHLIGHT);

    protected static final RenderState.DepthTestState NEVER_DEPTH_TEST = RenderState.DepthTestState.create("never", DepthTestFunction.GL_NEVER);
    protected static final RenderState.DepthTestState LESS_DEPTH_TEST = RenderState.DepthTestState.create("less", DepthTestFunction.GL_LESS);
    protected static final RenderState.DepthTestState EQUAL_DEPTH_TEST = RenderState.DepthTestState.create("equal", DepthTestFunction.GL_EQUAL);
    protected static final RenderState.DepthTestState LEQUAL_DEPTH_TEST = RenderState.DepthTestState.create("lequal", DepthTestFunction.GL_LEQUAL);
    protected static final RenderState.DepthTestState GREATER_DEPTH_TEST = RenderState.DepthTestState.create("greater", DepthTestFunction.GL_GREATER);
    protected static final RenderState.DepthTestState NOTEQUAL_DEPTH_TEST = RenderState.DepthTestState.create("notequal", DepthTestFunction.GL_NOTEQUAL);
    protected static final RenderState.DepthTestState GEQUAL_DEPTH_TEST = RenderState.DepthTestState.create("gequal", DepthTestFunction.GL_GEQUAL);
    protected static final RenderState.DepthTestState ALWAYS_DEPTH_TEST = RenderState.DepthTestState.create("always", DepthTestFunction.GL_ALWAYS);

    protected static final RenderState.CullState CULL = RenderState.CullState.create("cull", true);
    protected static final RenderState.CullState NO_CULL = RenderState.CullState.create("no_cull", false);

    protected static final RenderState.LightmapState LIGHTMAP = RenderState.LightmapState.create("lightmap", true);
    protected static final RenderState.LightmapState NO_LIGHTMAP = RenderState.LightmapState.create("no_lightmap", false);

    protected static final RenderState.OverlayState OVERLAY = RenderState.OverlayState.create("overlay", true);
    protected static final RenderState.OverlayState NO_OVERLAY = RenderState.OverlayState.create("no_overlay", false);

    protected static final RenderState.LayeringState NO_LAYERING = RenderState.LayeringState.create("none", LayeringType.NO);
//    protected static final RenderState.LayeringState POLYGON_OFFSET_LAYERING = RenderState.LayeringState.create("polygon_offset", LayeringType.POLYGON_OFFSET);
    protected static final RenderState.LayeringState VIEW_OFFSET_Z_LAYERING = RenderState.LayeringState.create("view_offset_z", LayeringType.VIEW_OFFSET_Z);

    protected static final RenderState.OutputState NO_TARGET = RenderState.OutputState.create("no_target", OutputTarget.NO);
    protected static final RenderState.OutputState OUTLINE_TARGET = RenderState.OutputState.create("outline_target", OutputTarget.OUTLINE);
    protected static final RenderState.OutputState TRANSLUCENT_TARGET = RenderState.OutputState.create("translucent_target", OutputTarget.TRANSLUCENT);
    protected static final RenderState.OutputState PARTICLES_TARGET = RenderState.OutputState.create("particles_target", OutputTarget.PARTICLES);
    protected static final RenderState.OutputState WEATHER_TARGET = RenderState.OutputState.create("weather_target", OutputTarget.WEATHER);
    protected static final RenderState.OutputState CLOUDS_TARGET = RenderState.OutputState.create("clouds_target", OutputTarget.CLOUDS);
    protected static final RenderState.OutputState ITEM_ENTITY_TARGET = RenderState.OutputState.create("item_entity_target", OutputTarget.ITEM_ENTITY);

    protected static final RenderState.TexturingState NO_TEXTURING = RenderState.TexturingState.create("none", () -> {
    }, () -> {
    });

    protected static final RenderState.WriteMaskState COLOR_WRITE = RenderState.WriteMaskState.create("color_write", true, false);
    protected static final RenderState.WriteMaskState DEPTH_WRITE = RenderState.WriteMaskState.create("depth_write", false, true);
    protected static final RenderState.WriteMaskState COLOR_DEPTH_WRITE = RenderState.WriteMaskState.create("color_depth_write", true, true);

    protected static final RenderState.LineState NO_WIDTH = RenderState.LineState.create("no_width", null);
    protected static final RenderState.LineState DEFAULT_WIDTH = RenderState.LineState.create("default_width", 1.0d);

    protected static final RenderState.ColorLogicState NO_COLOR_LOGIC = RenderState.ColorLogicState.create("none", LogicOp.NO_LOGIC);
    protected static final RenderState.ColorLogicState OR_REVERSE_COLOR_LOGIC = RenderState.ColorLogicState.create("or_reverse", LogicOp.OR_REVERSE_LOGIC);

    public static final RenderLayer GUI = RenderLayer.createComposite("gui", VertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, RenderState.builder().setShaderState(GUI_SHADER_STATE).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setDepthTestState(LEQUAL_DEPTH_TEST).create(false));
    public static final RenderLayer GUI_OVERLAY = RenderLayer.createComposite("gui_text_highlight", VertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, RenderState.builder().setShaderState(GUI_TEXT_HIGHLIGHT_SHADER_STATE).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setDepthTestState(NEVER_DEPTH_TEST).setColorLogicState(OR_REVERSE_COLOR_LOGIC).create(false));
    public static final RenderLayer GUI_TEXT_HIGHLIGHT = RenderLayer.createComposite("gui_overlay", VertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, RenderState.builder().setShaderState(GUI_OVERLAY_SHADER_STATE).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setDepthTestState(NEVER_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).create(false));

    public static RenderLayer texture(ResourceLocation location, boolean blur, boolean mipmap) {
        return RenderLayer.createComposite("texture", VertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, 256, RenderState.builder().setTextureState(RenderState.TextureState.create("texture", location, blur, mipmap)).setShaderState(POSITION_TEX_SHADER_STATE).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setDepthTestState(LEQUAL_DEPTH_TEST).create(false));
    }

//    public static RenderLayer colorTexture(ResourceLocation location, boolean blur, boolean mipmap) {
//        return RenderLayer.createComposite("color_texture", VertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS, 256, RenderState.builder().setTextureState(RenderState.TextureState.create("color_texture", location, blur, mipmap)).setShaderState(POSITION_COLOR_TEX_SHADER_STATE).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setDepthTestState(LEQUAL_DEPTH_TEST).create(false));
//    }

}
