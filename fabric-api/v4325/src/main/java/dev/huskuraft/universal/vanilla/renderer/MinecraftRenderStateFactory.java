package dev.huskuraft.universal.vanilla.renderer;

import java.util.OptionalDouble;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.RenderStateFactory;
import dev.huskuraft.universal.api.renderer.VertexFormat;
import dev.huskuraft.universal.api.renderer.programs.CompositeRenderState;
import net.minecraft.client.renderer.RenderType;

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
                bufferSize,
                state.shaderState().shader().reference(),
                RenderType.CompositeState.builder()
                        .setTextureState(state.textureState().location() == null
                                ? RenderType.NO_TEXTURE
                                : new RenderType.TextureStateShard(
                                state.textureState().location().reference(),
                                state.textureState().blur() ? net.minecraft.util.TriState.TRUE : net.minecraft.util.TriState.FALSE,
                                state.textureState().mipmap()
                        ))
//                .setShaderState(shaderState.reference())
//                .setTransparencyState(transparencyState.reference())
//                .setDepthTestState(depthTestState.reference())
//                .setCullState(cullState.reference())
                        .setLightmapState(state.lightmapState().lightmap() ? RenderType.LIGHTMAP : RenderType.NO_LIGHTMAP)
                        .setOverlayState(state.overlayState().overlay() ? RenderType.OVERLAY : RenderType.NO_OVERLAY)
                        .setLayeringState(switch (state.layeringState().type()) {
                            case NO -> RenderType.NO_LAYERING;
                            case POLYGON_OFFSET -> null;
                            case VIEW_OFFSET_Z -> RenderType.VIEW_OFFSET_Z_LAYERING;
                        })
                        .setOutputState(switch (state.outputState().target()) {
                            case NO -> RenderType.MAIN_TARGET;
                            case OUTLINE -> RenderType.OUTLINE_TARGET;
                            case TRANSLUCENT -> RenderType.TRANSLUCENT_TARGET;
                            case PARTICLES -> RenderType.PARTICLES_TARGET;
                            case WEATHER -> RenderType.WEATHER_TARGET;
                            case CLOUDS -> null;
                            case ITEM_ENTITY -> RenderType.ITEM_ENTITY_TARGET;
                        })
                        .setTexturingState(new RenderType.TexturingStateShard(state.texturingState().name(), state.texturingState().setupState(), state.texturingState().clearState()))
//                .setWriteMaskState(writeMaskState.reference())
                        .setLineState(new RenderType.LineStateShard(state.lineState().width() == null ? OptionalDouble.empty() : OptionalDouble.of(state.lineState().width())))
//                .setColorLogicState(colorLogicState.reference())
                        .createCompositeState(state.affectOutline())
        );
        return () -> layer;
    }

}
