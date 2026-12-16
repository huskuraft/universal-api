package dev.huskuraft.universal.vanilla.renderer;

import com.mojang.blaze3d.pipeline.RenderPipeline;

import dev.huskuraft.universal.api.renderer.BlendFunction;
import dev.huskuraft.universal.api.renderer.DepthTestFunction;
import dev.huskuraft.universal.api.renderer.Shader;
import dev.huskuraft.universal.api.renderer.Shaders;
import dev.huskuraft.universal.api.renderer.programs.CompositeRenderState;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.BlockRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;

// the GUI layers draw with vanilla's GUI pipelines, and the world layers with vanilla's pipeline where one has their
// depth and blend state, so shader packs replace them like vanilla's own; block previews take cutout, which neither
// blends nor draws back faces; the rest, like edges drawn through terrain, keep the API's pipeline
// 26.4 builds them on demand and caches them by parameters; a null OIT stage is the one vanilla draws without OIT
final class MinecraftBuiltInShaders {

    private MinecraftBuiltInShaders() {
    }

    static RenderPipeline getPipeline(Shader shader, CompositeRenderState state, RenderPipeline pipeline) {
        var vanilla = getVanillaPipeline(shader, state);
        return vanilla != null ? vanilla : pipeline;
    }

    private static RenderPipeline getVanillaPipeline(Shader shader, CompositeRenderState state) {
        var depthTested = state.depthTestState().function() == DepthTestFunction.GL_LEQUAL;
        var blend = state.transparencyState().type();
        var writesDepth = state.writeMaskState().writeDepth();
        if (shader == Shaders.GUI || shader == Shaders.GUI_OVERLAY) {
            return GuiPipeline.DEFAULT.pipeline();
        }
        if (shader == Shaders.GUI_TEXT_HIGHLIGHT) {
            return GuiPipeline.TEXT_HIGHLIGHT.pipeline();
        }
        if (shader == Shaders.TINTED_OUTLINE) {
            return RenderPipelines.block(new RenderPipelines.BlockParameters(BlockRenderPipelineVariant.CUTOUT, null));
        }
        if (shader == Shaders.ENTITY_SOLID && depthTested && blend == BlendFunction.NO && writesDepth) {
            return RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.SOLID, null));
        }
        if (shader == Shaders.ENTITY_TRANSLUCENT && depthTested && blend == BlendFunction.TRANSLUCENT && !writesDepth) {
            return RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.TRANSLUCENT_EMISSIVE, null));
        }
        return null;
    }

}
