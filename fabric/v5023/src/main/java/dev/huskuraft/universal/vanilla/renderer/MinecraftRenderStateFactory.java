package dev.huskuraft.universal.vanilla.renderer;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.renderer.OutputTarget;
import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.RenderStateFactory;
import dev.huskuraft.universal.api.renderer.Shaders;
import dev.huskuraft.universal.api.renderer.VertexFormat;
import dev.huskuraft.universal.api.renderer.programs.CompositeRenderState;
import dev.huskuraft.universal.vanilla.core.MinecraftConvertor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.resources.Identifier;

/**
 * Builds {@link RenderType}s for Minecraft 26.1+.
 *
 * <p>The old {@code RenderType.CompositeState} builder and its {@code *StateShard} classes were
 * removed when rendering moved to the Vulkan-capable pipeline. Their replacement is
 * {@link RenderSetup}, which folds most of the shard state into plain flags plus a
 * {@link com.mojang.renderpearl.api.pipeline.RenderPipeline}.
 *
 * <p>Three pieces of the old model have no 26.1+ equivalent and are therefore dropped:
 * <ul>
 *   <li>{@code bufferSize} - buffers are now managed by the render type itself.</li>
 *   <li>{@code TextureState#mipmap} - mipmapping is a property of the sampler.</li>
 *   <li>{@code LineState#width} - line width is now a vertex attribute
 *       ({@code DefaultVertexFormat.POSITION_COLOR_LINE_WIDTH}) rather than pipeline state.</li>
 * </ul>
 * {@code TexturingState}'s setup/clear callbacks are likewise gone; the closest analogue is a
 * {@link TextureTransform} matrix, so the builder's default transform is left in place.
 */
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
                : MinecraftConvertor.toPlatformRenderPipeline(name, shader, vertexFormat, vertexFormatMode, state);

        var setup = RenderSetup.builder(pipeline)
                .setLayeringTransform(switch (state.layeringState().type()) {
                    case NO -> LayeringTransform.NO_LAYERING;
                    case VIEW_OFFSET_Z -> LayeringTransform.VIEW_OFFSET_Z_LAYERING;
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
        // 26.3 dropped OutputTarget: the outline target is now chosen by the outline property,
        // and the translucent/particles/weather/item-entity targets were folded into the main
        // target (order-independent transparency replaced them), so those all draw there.
        if (state.outputState().target() == OutputTarget.OUTLINE) {
            setup.setOutline(RenderSetup.OutlineProperty.IS_OUTLINE);
        } else if (state.affectOutline()) {
            setup.setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE);
        }

        var layer = RenderType.create(name, setup.createRenderSetup());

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
