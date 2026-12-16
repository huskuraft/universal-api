package dev.huskuraft.universal.vanilla.renderer;

import com.mojang.blaze3d.pipeline.RenderPipeline;

import dev.huskuraft.universal.api.renderer.BlendFunction;
import dev.huskuraft.universal.api.renderer.DepthTestFunction;
import dev.huskuraft.universal.api.renderer.Shader;
import dev.huskuraft.universal.api.renderer.Shaders;
import dev.huskuraft.universal.api.renderer.programs.CompositeRenderState;
import net.minecraft.client.renderer.RenderPipelines;

// the GUI layers draw with vanilla's GUI pipelines, and the world layers with vanilla's pipeline where one has their
// depth and blend state, so shader packs replace them like vanilla's own; block previews take cutout, which neither
// blends nor draws back faces; the rest, like edges drawn through terrain, keep the API's pipeline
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
        if (shader == Shaders.GUI) {
            return RenderPipelines.GUI;
        }
        if (shader == Shaders.GUI_OVERLAY) {
            return RenderPipelines.GUI_OVERLAY;
        }
        if (shader == Shaders.GUI_TEXT_HIGHLIGHT) {
            return RenderPipelines.GUI_TEXT_HIGHLIGHT;
        }
        if (shader == Shaders.POSITION_TEX) {
            return RenderPipelines.GUI_TEXTURED;
        }
        if (shader == Shaders.TINTED_OUTLINE) {
            return RenderPipelines.CUTOUT;
        }
        if (shader == Shaders.ENTITY_SOLID && depthTested && blend == BlendFunction.NO && writesDepth) {
            return RenderPipelines.ENTITY_SOLID;
        }
        if (shader == Shaders.ENTITY_TRANSLUCENT && depthTested && blend == BlendFunction.TRANSLUCENT && !writesDepth) {
            return RenderPipelines.ENTITY_TRANSLUCENT_EMISSIVE;
        }
        return null;
    }

}
