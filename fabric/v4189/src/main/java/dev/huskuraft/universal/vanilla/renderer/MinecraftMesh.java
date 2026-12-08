package dev.huskuraft.universal.vanilla.renderer;

import java.util.LinkedHashMap;
import java.util.function.Consumer;

import org.joml.Matrix4f;

import com.mojang.blaze3d.buffers.BufferUsage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.huskuraft.universal.api.renderer.Mesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

// tesselated once into a vertex buffer, then drawn in one call
public final class MinecraftMesh implements Mesh {

    private final RenderType renderType;
    private final VertexBuffer vertexBuffer;

    private MinecraftMesh(RenderType renderType, VertexBuffer vertexBuffer) {
        this.renderType = renderType;
        this.vertexBuffer = vertexBuffer;
    }

    public static MinecraftMesh bake(RenderType renderType, Consumer<MultiBufferSource.BufferSource> drawer) {
        try (var bytes = new ByteBufferBuilder(renderType.bufferSize())) {
            var builder = new BufferBuilder(bytes, renderType.mode(), renderType.format());
            drawer.accept(new CaptureBufferSource(bytes, builder));
            var meshData = builder.build();
            // null when nothing was drawn; a vertex buffer that was never uploaded cannot draw
            if (meshData == null) {
                return new MinecraftMesh(renderType, null);
            }
            var vertexBuffer = new VertexBuffer(BufferUsage.STATIC_WRITE);
            vertexBuffer.bind();
            vertexBuffer.upload(meshData);
            VertexBuffer.unbind();
            return new MinecraftMesh(renderType, vertexBuffer);
        }
    }

    public void render(Matrix4f pose) {
        if (vertexBuffer == null) {
            return;
        }
        var modelView = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose);
        renderType.setupRenderState();
        vertexBuffer.bind();
        vertexBuffer.drawWithShader(modelView, RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
        VertexBuffer.unbind();
        renderType.clearRenderState();
    }

    @Override
    public void close() {
        if (vertexBuffer != null) {
            vertexBuffer.close();
        }
    }

    // every layer goes to the one builder, and ending a batch draws nothing
    private static final class CaptureBufferSource extends MultiBufferSource.BufferSource {

        private final BufferBuilder builder;

        private CaptureBufferSource(ByteBufferBuilder bytes, BufferBuilder builder) {
            super(bytes, new LinkedHashMap<>());
            this.builder = builder;
        }

        @Override
        public VertexConsumer getBuffer(RenderType renderType) {
            return builder;
        }

        @Override
        public void endLastBatch() {
        }

        @Override
        public void endBatch() {
        }

        @Override
        public void endBatch(RenderType renderType) {
        }
    }

}
