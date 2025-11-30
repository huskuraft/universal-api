package dev.huskuraft.universal.vanilla.renderer;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.renderer.Shader;
import dev.huskuraft.universal.api.renderer.Uniform;
import dev.huskuraft.universal.api.renderer.VertexFormat;
import dev.huskuraft.universal.vanilla.core.MinecraftResourceLocation;

public record MinecraftShader(
        com.mojang.blaze3d.pipeline.RenderPipeline refs
) implements Shader {

    @Override
    public ResourceLocation getResource() {
        return MinecraftResourceLocation.ofNullable(refs.getLocation());
    }

    public VertexFormat getVertexFormat() {
        return () -> refs.getVertexFormat();
    }

    public Uniform getUniform(String param) {
        return new MinecraftUniform(((com.mojang.blaze3d.opengl.GlRenderPipeline) com.mojang.blaze3d.systems.RenderSystem.getDevice().precompilePipeline(refs)).program().getUniform(param));
    }
}
