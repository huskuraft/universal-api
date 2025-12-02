package dev.huskuraft.universal.vanilla.renderer;

import java.util.OptionalDouble;

import com.google.auto.service.AutoService;

//import com.mojang.blaze3d.pipeline.RenderPipeline;
//
import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.RenderStateFactory;
import dev.huskuraft.universal.api.renderer.Shader;
import dev.huskuraft.universal.api.renderer.Shaders;
import dev.huskuraft.universal.api.renderer.VertexFormat;
import dev.huskuraft.universal.api.renderer.programs.CompositeRenderState;
//import net.minecraft.client.renderer.RenderPipelines;
import dev.huskuraft.universal.vanilla.core.MinecraftConvertor;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.TriState;

@AutoService(RenderStateFactory.class)
public final class MinecraftRenderStateFactory implements RenderStateFactory {

    @Override
    public RenderLayer createCompositeRenderLayer(String name,
                                                  VertexFormat vertexFormat,
                                                  VertexFormat.Mode vertexFormatMode,
                                                  int bufferSize,
                                                  boolean affectsCrumbling,
                                                  boolean sortOnUpload,
                                                  CompositeRenderState state) {

        var layer = RenderType.create(
                name,
                MinecraftConvertor.toPlatformVertexFormat(vertexFormat),
                MinecraftConvertor.toPlatformVertexFormatMode(vertexFormatMode),
                bufferSize,
                affectsCrumbling,
                sortOnUpload,
                RenderType.CompositeState.builder()
                        .setTextureState(state.textureState().location() == null
                                ? RenderType.NO_TEXTURE
                                : new RenderType.TextureStateShard(
                                state.textureState().location().reference(),
                                state.textureState().blur() ? net.minecraft.util.TriState.TRUE : TriState.DEFAULT,
                                state.textureState().mipmap()
                        ))
                        .setShaderState(getShader(state.shaderState().shader()))
                        .setTransparencyState(switch (state.transparencyState().type()) {
                            case NO -> RenderType.NO_TRANSPARENCY;
                            case ADDITIVE -> RenderType.ADDITIVE_TRANSPARENCY;
                            case LIGHTNING -> RenderType.LIGHTNING_TRANSPARENCY;
                            case GLINT -> RenderType.GLINT_TRANSPARENCY;
                            case OVERLAY -> RenderType.OVERLAY_TRANSPARENCY;
                            case TRANSLUCENT -> RenderType.TRANSLUCENT_TRANSPARENCY;
                        })
                        .setDepthTestState(new RenderType.DepthTestStateShard(name, state.depthTestState().function().getValue()))
                        .setCullState(state.cullState().cull() ? RenderType.CULL : RenderType.NO_CULL)
                        .setLightmapState(state.lightmapState().lightmap() ? RenderType.LIGHTMAP : RenderType.NO_LIGHTMAP)
                        .setOverlayState(state.overlayState().overlay() ? RenderType.OVERLAY : RenderType.NO_OVERLAY)
                        .setLayeringState(switch (state.layeringState().type()) {
                            case NO -> RenderType.NO_LAYERING;
                            case VIEW_OFFSET_Z -> RenderType.VIEW_OFFSET_Z_LAYERING;
                        })
                        .setOutputState(switch (state.outputState().target()) {
                            case NO -> RenderType.MAIN_TARGET;
                            case OUTLINE -> RenderType.OUTLINE_TARGET;
                            case TRANSLUCENT -> RenderType.TRANSLUCENT_TARGET;
                            case PARTICLES -> RenderType.PARTICLES_TARGET;
                            case WEATHER -> RenderType.WEATHER_TARGET;
                            case ITEM_ENTITY -> RenderType.ITEM_ENTITY_TARGET;
                        })
                        .setTexturingState(new RenderType.TexturingStateShard(state.texturingState().name(), state.texturingState().setupState(), state.texturingState().clearState()))
                        .setWriteMaskState(new RenderType.WriteMaskStateShard(state.writeMaskState().writeColor(), state.writeMaskState().writeDepth()))
                        .setLineState(new RenderType.LineStateShard(state.lineState().width() == null ? OptionalDouble.empty() : OptionalDouble.of(state.lineState().width())))
                        .setColorLogicState(switch (state.colorLogicState().op()) {
                            case NO_LOGIC -> RenderType.NO_COLOR_LOGIC;
                            case OR_REVERSE_LOGIC -> RenderType.OR_REVERSE_COLOR_LOGIC;
                        })
                        .createCompositeState(state.affectOutline())
        );
        return () -> layer;
    }

    public RenderStateShard.ShaderStateShard getShader(Shader shader) {
        if (shader == null) {
            return RenderType.NO_SHADER;
        }
        if (shader == Shaders.POSITION_TEX) {
            return RenderType.POSITION_TEX_SHADER;
        }
        if (shader == Shaders.POSITION_COLOR) {
            return RenderType.POSITION_COLOR_SHADER;
        }
        if (shader == Shaders.SOLID) {
            return RenderType.RENDERTYPE_SOLID_SHADER;
        }
        if (shader == Shaders.ENTITY_SOLID) {
            return RenderType.RENDERTYPE_ENTITY_SOLID_SHADER;
        }
        if (shader == Shaders.ENTITY_TRANSLUCENT) {
            return RenderType.RENDERTYPE_ENTITY_TRANSLUCENT_SHADER;
        }
        if (shader == Shaders.LINES) {
            return RenderType.RENDERTYPE_LINES_SHADER;
        }
        if (shader == Shaders.GUI) {
            return RenderType.RENDERTYPE_GUI_SHADER;
        }
        if (shader == Shaders.GUI_OVERLAY) {
            return RenderType.RENDERTYPE_GUI_OVERLAY_SHADER;
        }
        if (shader == Shaders.GUI_TEXT_HIGHLIGHT) {
            return RenderType.RENDERTYPE_GUI_TEXT_HIGHLIGHT_SHADER;
        }
        return new RenderStateShard.ShaderStateShard(shader.reference());
    }

}
