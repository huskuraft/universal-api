package dev.huskuraft.universal.vanilla.renderer;

//import com.mojang.blaze3d.opengl.GlRenderPipeline;
//
import com.mojang.blaze3d.systems.RenderSystem;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.renderer.BlendFunction;
import dev.huskuraft.universal.api.renderer.DepthTestFunction;
import dev.huskuraft.universal.api.renderer.LazyShader;
import dev.huskuraft.universal.api.renderer.LogicOp;
import dev.huskuraft.universal.api.renderer.PolygonMode;
import dev.huskuraft.universal.api.renderer.Shader;
import dev.huskuraft.universal.api.renderer.ShaderDefines;
import dev.huskuraft.universal.api.renderer.Uniform;
import dev.huskuraft.universal.api.renderer.UniformDescription;
import dev.huskuraft.universal.api.renderer.VertexFormat;
import dev.huskuraft.universal.vanilla.core.MinecraftResourceLocation;

import java.util.List;

public record MinecraftShader(
        com.mojang.blaze3d.pipeline.RenderPipeline refs
) implements Shader {

    @Override
    public ResourceLocation getResource() {
        return null;
    }

    @Override
    public ResourceLocation getVertexShader() {
        return null;
    }

    @Override
    public ResourceLocation getFragmentShader() {
        return null;
    }

    public VertexFormat getVertexFormat() {
        return null;
    }

    @Override
    public ResourceLocation getLocation() {
        return null;
    }

    @Override
    public DepthTestFunction getDepthTestFunction() {
        return null;
    }

    @Override
    public PolygonMode getPolygonMode() {
        return null;
    }

    @Override
    public Boolean getCull() {
        return null;
    }

    @Override
    public BlendFunction getBlendFunction() {
        return null;
    }

    @Override
    public Boolean getWriteColor() {
        return null;
    }

    @Override
    public Boolean getWriteAlpha() {
        return null;
    }

    @Override
    public Boolean getWriteDepth() {
        return null;
    }

    @Override
    public LogicOp getColorLogic() {
        return null;
    }

    @Override
    public float getDepthBiasScaleFactor() {
        return 0;
    }

    @Override
    public float getDepthBiasConstant() {
        return 0;
    }

    @Override
    public List<String> getSamplers() {
        return List.of();
    }

    @Override
    public List<UniformDescription> getUniforms() {
        return List.of();
    }

    @Override
    public ShaderDefines getShaderDefines() {
        return null;
    }

    public Uniform getUniform(String param) {
        return new MinecraftUniform(((com.mojang.blaze3d.opengl.GlRenderPipeline) com.mojang.blaze3d.systems.RenderSystem.getDevice().precompilePipeline(refs)).program().getUniform(param));
    }
}
