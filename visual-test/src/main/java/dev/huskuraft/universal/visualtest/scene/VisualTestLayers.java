package dev.huskuraft.universal.visualtest.scene;

import java.util.HashMap;
import java.util.Map;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.RenderLayers;
import dev.huskuraft.universal.api.renderer.Shaders;
import dev.huskuraft.universal.api.renderer.VertexFormat;
import dev.huskuraft.universal.api.renderer.programs.RenderState;

// copies of effortless's layers (BlockRenderLayers, OutlineRenderLayers), the ones ports have broken
public abstract class VisualTestLayers extends RenderLayers {

    public static final ResourceLocation BLANK_TEXTURE = ResourceLocation.universal("textures/visual_test/blank.png");
    public static final ResourceLocation CHECKERBOARD_TEXTURE = ResourceLocation.universal("textures/visual_test/checkerboard.png");

    // stands in for terrain, which vanilla draws first: opaque and depth-tested on a vanilla world pipeline, as the GUI
    // pipelines vanilla draws the GUI with are no world layer
    public static final RenderLayer BACKDROP = RenderLayer.createComposite("visual_test_backdrop",
            VertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            256,
            false,
            false,
            RenderState.builder()
                    .setShaderState(RenderLayers.ENTITY_SOLID_SHADER_STATE)
                    .setTextureState(RenderState.TextureState.create("visual_test_blank", BLANK_TEXTURE, false, false))
                    .setCullState(RenderLayers.NO_CULL)
                    .setLightmapState(RenderLayers.LIGHTMAP)
                    .setOverlayState(RenderLayers.OVERLAY)
                    .create(false));

    // effortless BlockRenderLayers.EF_PLANES
    public static final RenderLayer PLANES = RenderLayer.createComposite("visual_test_planes",
            VertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            256,
            RenderState.builder()
                    .setShaderState(RenderLayers.ENTITY_TRANSLUCENT_SHADER_STATE)
                    .setTextureState(RenderState.TextureState.create("visual_test_blank", BLANK_TEXTURE, false, false))
                    .setLayeringState(RenderLayers.VIEW_OFFSET_Z_LAYERING)
                    .setTransparencyState(RenderLayers.TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(RenderLayers.COLOR_WRITE)
                    .setCullState(RenderLayers.NO_CULL)
                    .setLightmapState(RenderLayers.LIGHTMAP)
                    .setOverlayState(RenderLayers.OVERLAY)
                    .create(false));

    // effortless OutlineRenderLayers.OUTLINE_SOLID
    public static final RenderLayer OUTLINE_SOLID = RenderLayer.createComposite("visual_test_outline_solid",
            VertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            256,
            false,
            false,
            RenderState.builder()
                    .setShaderState(RenderLayers.ENTITY_SOLID_SHADER_STATE)
                    .setTextureState(RenderState.TextureState.create("visual_test_blank", BLANK_TEXTURE, false, false))
                    .setCullState(RenderLayers.CULL)
                    .setLightmapState(RenderLayers.LIGHTMAP)
                    .setOverlayState(RenderLayers.OVERLAY)
                    .create(true));

    // effortless OutlineRenderLayers.OUTLINE_SOLID_OVERLAP
    public static final RenderLayer OUTLINE_SOLID_OVERLAP = RenderLayer.createComposite("visual_test_outline_solid_overlap",
            VertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            256,
            false,
            false,
            RenderState.builder()
                    .setShaderState(RenderLayers.ENTITY_SOLID_SHADER_STATE)
                    .setTransparencyState(RenderLayers.NO_TRANSPARENCY)
                    .setDepthTestState(RenderLayers.ALWAYS_DEPTH_TEST)
                    .setWriteMaskState(RenderLayers.COLOR_WRITE)
                    .setTextureState(RenderState.TextureState.create("visual_test_blank", BLANK_TEXTURE, false, false))
                    .setCullState(RenderLayers.CULL)
                    .setLightmapState(RenderLayers.LIGHTMAP)
                    .setOverlayState(RenderLayers.OVERLAY)
                    .create(true));

    // effortless OutlineRenderLayers.outlineTranslucent(texture, false)
    public static final RenderLayer OUTLINE_TRANSLUCENT = RenderLayer.createComposite("visual_test_outline_translucent",
            VertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            256,
            false,
            true,
            RenderState.builder()
                    .setShaderState(RenderLayers.ENTITY_TRANSLUCENT_SHADER_STATE)
                    .setTextureState(RenderState.TextureState.create("visual_test_checkerboard", CHECKERBOARD_TEXTURE, false, false))
                    .setTransparencyState(RenderLayers.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderLayers.NO_CULL)
                    .setLightmapState(RenderLayers.LIGHTMAP)
                    .setOverlayState(RenderLayers.OVERLAY)
                    .setWriteMaskState(RenderLayers.COLOR_WRITE)
                    .create(false));

    private static final RenderState.ShaderState TINTED_SHADER = RenderState.ShaderState.create("visual_test_tinted", Shaders.TINTED_OUTLINE);
    private static final Map<Integer, RenderLayer> TINTED = new HashMap<>();

    // effortless BlockRenderLayers.block(color)
    public static RenderLayer tinted(int color) {
        return TINTED.computeIfAbsent(color, key -> {
            return RenderLayer.createComposite("visual_test_tinted_" + Integer.toHexString(color),
                    VertexFormat.BLOCK,
                    VertexFormat.Mode.QUADS,
                    2097152,
                    true,
                    false,
                    RenderState.builder()
                            .setShaderState(TINTED_SHADER)
                            .setTintState(RenderState.TintState.create("visual_test_tint_" + Integer.toHexString(color), color))
                            .setTransparencyState(RenderLayers.TRANSLUCENT_TRANSPARENCY)
                            .setTextureState(RenderLayers.BLOCK_SHEET_MIPPED_TEXTURE)
                            .setLightmapState(RenderLayers.LIGHTMAP)
                            .setCullState(RenderLayers.NO_CULL)
                            .create(false));
        });
    }

}
