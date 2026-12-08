package dev.huskuraft.universal.vanilla.renderer;

import java.util.LinkedHashMap;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Consumer;

import org.joml.Matrix4f;
import org.joml.Vector4f;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import dev.huskuraft.universal.api.renderer.Mesh;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

// tesselated once into a GPU buffer, then drawn in one render pass, as RenderType#draw and the sky's buffers do
public final class MinecraftMesh implements Mesh {

    private final RenderType renderType;
    private final GpuBuffer vertexBuffer;
    private final VertexFormat.Mode mode;
    private final int indexCount;

    private MinecraftMesh(RenderType renderType, GpuBuffer vertexBuffer, VertexFormat.Mode mode, int indexCount) {
        this.renderType = renderType;
        this.vertexBuffer = vertexBuffer;
        this.mode = mode;
        this.indexCount = indexCount;
    }

    public static MinecraftMesh bake(RenderType renderType, Consumer<MultiBufferSource.BufferSource> drawer) {
        try (var bytes = new ByteBufferBuilder(renderType.bufferSize())) {
            var builder = new BufferBuilder(bytes, renderType.mode(), renderType.format());
            drawer.accept(new CaptureBufferSource(bytes, builder));
            // null when nothing was drawn
            try (var meshData = builder.build()) {
                if (meshData == null) {
                    return new MinecraftMesh(renderType, null, renderType.mode(), 0);
                }
                var vertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Universal mesh vertex buffer", GpuBuffer.USAGE_VERTEX, meshData.vertexBuffer());
                return new MinecraftMesh(renderType, vertexBuffer, meshData.drawState().mode(), meshData.drawState().indexCount());
            }
        }
    }

    // into RenderSystem's output override when one is set, as RenderType#draw does
    public void render(Matrix4f pose) {
        if (vertexBuffer == null) {
            return;
        }
        renderType.setupRenderState();
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(
                new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose),
                new Vector4f(1.0F, 1.0F, 1.0F, 1.0F),
                RenderSystem.getModelOffset(),
                RenderSystem.getTextureMatrix(),
                RenderSystem.getShaderLineWidth());
        var indices = RenderSystem.getSequentialBuffer(mode);
        var renderTarget = Minecraft.getInstance().getMainRenderTarget();
        var colorTexture = RenderSystem.outputColorTextureOverride != null ? RenderSystem.outputColorTextureOverride : renderTarget.getColorTextureView();
        var depthTexture = RenderSystem.outputDepthTextureOverride != null ? RenderSystem.outputDepthTextureOverride : renderTarget.getDepthTextureView();
        try (var renderPass = RenderSystem.getDevice()
                .createCommandEncoder()
                .createRenderPass(() -> "Universal mesh", colorTexture, OptionalInt.empty(), depthTexture, OptionalDouble.empty())) {
            // RenderType#pipeline() only arrived in 1.21.9; the field is widened instead.
            renderPass.setPipeline(((RenderType.CompositeRenderType) renderType).renderPipeline);
            var scissorState = RenderSystem.getScissorStateForRenderTypeDraws();
            if (scissorState.enabled()) {
                renderPass.enableScissor(scissorState.x(), scissorState.y(), scissorState.width(), scissorState.height());
            }
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", transforms);
            renderPass.setVertexBuffer(0, vertexBuffer);
            for (var i = 0; i < 12; i++) {
                var texture = RenderSystem.getShaderTexture(i);
                if (texture != null) {
                    renderPass.bindSampler("Sampler" + i, texture);
                }
            }
            renderPass.setIndexBuffer(indices.getBuffer(indexCount), indices.type());
            renderPass.drawIndexed(0, 0, indexCount, 1);
        }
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
