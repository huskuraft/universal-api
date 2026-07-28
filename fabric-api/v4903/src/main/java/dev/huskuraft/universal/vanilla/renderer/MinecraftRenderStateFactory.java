package dev.huskuraft.universal.vanilla.renderer;

import java.util.OptionalDouble;

import com.google.auto.service.AutoService;
import com.mojang.blaze3d.pipeline.RenderPipeline;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.RenderStateFactory;
import dev.huskuraft.universal.api.renderer.Shaders;
import dev.huskuraft.universal.api.renderer.VertexFormat;
import dev.huskuraft.universal.api.renderer.programs.CompositeRenderState;
import dev.huskuraft.universal.vanilla.core.MinecraftConvertor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderType;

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

        var shader = state.shaderState().shader();
        if (shader == null) {
            throw new IllegalArgumentException("Render layer '" + name + "' has no shader");
        }
        var pipeline = shader == Shaders.POSITION_TEX
                ? RenderPipelines.GUI_TEXTURED
                : MinecraftConvertor.toPlatformRenderPipeline(name, shader, vertexFormat, vertexFormatMode, state);
        var layer = RenderType.create(
                name,
                bufferSize,
                affectsCrumbling,
                sortOnUpload,
                pipeline,
                RenderType.CompositeState.builder()
                        .setTextureState(state.textureState().location() == null
                                ? RenderType.NO_TEXTURE
                                : new RenderType.TextureStateShard(
                                 state.textureState().location().reference(),
                                 state.textureState().mipmap()
                         ))
                        .setLightmapState(state.lightmapState().lightmap() ? RenderType.LIGHTMAP : RenderType.NO_LIGHTMAP)
                        .setOverlayState(state.overlayState().overlay() ? RenderType.OVERLAY : RenderType.NO_OVERLAY)
                        .setLayeringState(switch (state.layeringState().type()) {
                            case NO -> RenderType.NO_LAYERING;
                            case VIEW_OFFSET_Z -> RenderType.VIEW_OFFSET_Z_LAYERING;
                        })
                        .setOutputState(switch (state.outputState().target()) {
                            case NO, TRANSLUCENT, PARTICLES -> RenderType.MAIN_TARGET;
                            case OUTLINE -> RenderType.OUTLINE_TARGET;
                            case WEATHER -> RenderType.WEATHER_TARGET;
                            case ITEM_ENTITY -> RenderType.ITEM_ENTITY_TARGET;
                        })
                        .setTexturingState(new RenderType.TexturingStateShard(state.texturingState().name(), state.texturingState().setupState(), state.texturingState().clearState()))
                        .setLineState(new RenderType.LineStateShard(state.lineState().width() == null ? OptionalDouble.empty() : OptionalDouble.of(state.lineState().width())))
                        .createCompositeState(state.affectOutline())
        );
        return new RenderLayer() {
            @Override
            public Object refs() {
                return layer;
            }

            @Override
            public ResourceLocation texture() {
                return state.textureState().location();
            }
        };
    }

}
