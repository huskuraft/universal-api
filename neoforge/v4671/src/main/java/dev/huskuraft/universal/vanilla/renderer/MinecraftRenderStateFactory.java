package dev.huskuraft.universal.vanilla.renderer;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.RenderStateFactory;
import dev.huskuraft.universal.api.renderer.Shaders;
import dev.huskuraft.universal.api.renderer.VertexFormat;
import dev.huskuraft.universal.api.renderer.programs.CompositeRenderState;
import dev.huskuraft.universal.vanilla.core.MinecraftConvertor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

// 1.21.11 replaced CompositeState with RenderSetup; mipmap, line width and texturing callbacks are gone
@AutoService(RenderStateFactory.class)
public final class MinecraftRenderStateFactory implements RenderStateFactory {

    /** Sampler slot the mod's shaders declare for their primary texture. */
    private static final String PRIMARY_SAMPLER = "Sampler0";

    @Override
    public RenderLayer createCompositeRenderLayer(String name,
                                                  VertexFormat vertexFormat,
                                                  VertexFormat.Mode vertexFormatMode,
                                                  int bufferSize,
                                                  boolean affectsCrumbling,
                                                  boolean sortOnUpload,
                                                  CompositeRenderState state) {

        var shader = state.shaderState().shader();
        if (shader == null) {
            throw new IllegalArgumentException("Render layer '" + name + "' has no shader");
        }
        var pipeline = shader == Shaders.POSITION_TEX
                ? RenderPipelines.GUI_TEXTURED
                : MinecraftBuiltInShaders.getPipeline(shader, state, MinecraftConvertor.toPlatformRenderPipeline(name, shader, vertexFormat, vertexFormatMode, state));

        var setup = RenderSetup.builder(pipeline)
                .bufferSize(bufferSize)
                .setLayeringTransform(switch (state.layeringState().type()) {
                    case NO -> LayeringTransform.NO_LAYERING;
                    case VIEW_OFFSET_Z -> LayeringTransform.VIEW_OFFSET_Z_LAYERING;
                })
                .setOutputTarget(switch (state.outputState().target()) {
                    case NO, TRANSLUCENT, PARTICLES -> OutputTarget.MAIN_TARGET;
                    case OUTLINE -> OutputTarget.OUTLINE_TARGET;
                    case WEATHER -> OutputTarget.WEATHER_TARGET;
                    case ITEM_ENTITY -> OutputTarget.ITEM_ENTITY_TARGET;
                });

        var texture = state.textureState().location();
        if (texture != null) {
            setup.withTexture(PRIMARY_SAMPLER, texture.<Identifier>reference());
        }
        if (state.lightmapState().lightmap()) {
            setup.useLightmap();
        }
        if (state.overlayState().overlay()) {
            setup.useOverlay();
        }
        if (affectsCrumbling) {
            setup.affectsCrumbling();
        }
        if (sortOnUpload) {
            setup.sortOnUpload();
        }
        if (state.affectOutline()) {
            setup.setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE);
        }

        var layer = RenderType.create(name, setup.createRenderSetup());

        return new MinecraftRenderLayer(layer, state.textureState().location(), state.tintState().color());
    }

}
