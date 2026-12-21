package dev.huskuraft.universal.vanilla.renderer;

import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Consumer;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import dev.huskuraft.universal.api.renderer.Mesh;
import dev.huskuraft.universal.api.renderer.Renderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;

// tesselated once into a GPU buffer, then drawn in one render pass, as RenderType#draw does;
// level rendering only takes submits from 26.1 on, so there the drawer runs again on every frame
public final class MinecraftMesh implements Mesh {

    private final RenderType renderType;
    private final Consumer<Renderer> drawer;
    private final GpuBuffer vertexBuffer;
    private final VertexFormat.Mode mode;
    private final int indexCount;

    private MinecraftMesh(RenderType renderType, Consumer<Renderer> drawer, GpuBuffer vertexBuffer, VertexFormat.Mode mode, int indexCount) {
        this.renderType = renderType;
        this.drawer = drawer;
        this.vertexBuffer = vertexBuffer;
        this.mode = mode;
        this.indexCount = indexCount;
    }

    public static MinecraftMesh bake(RenderType renderType, Consumer<Renderer> drawer, Consumer<VertexConsumer> tesselator) {
        try (var bytes = new ByteBufferBuilder(renderType.bufferSize())) {
            var builder = new BufferBuilder(bytes, renderType.mode(), renderType.format());
            tesselator.accept(builder);
            // null when nothing was drawn
            try (var meshData = builder.build()) {
                if (meshData == null) {
                    return new MinecraftMesh(renderType, drawer, null, renderType.mode(), 0);
                }
                var vertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Universal mesh vertex buffer", GpuBuffer.USAGE_VERTEX, meshData.vertexBuffer());
                return new MinecraftMesh(renderType, drawer, vertexBuffer, meshData.drawState().mode(), meshData.drawState().indexCount());
            }
        }
    }

    // into RenderSystem's output override when one is set, as RenderType#draw does;
    // the layer's layering and texture transforms are left out: block layers have neither
    public void render(Matrix4f pose) {
        var prepared = prepare(pose);
        if (prepared != null) {
            prepared.draw();
        }
    }

    // uploads the transforms, so it runs while no render pass is open, as the feature renderers prepare theirs
    public Prepared prepare(Matrix4f pose) {
        if (vertexBuffer == null) {
            return null;
        }
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(
                new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose),
                new Vector4f(1.0F, 1.0F, 1.0F, 1.0F),
                new Vector3f(),
                new Matrix4f());
        var indices = RenderSystem.getSequentialBuffer(mode);
        return new Prepared(this, transforms, indices.getBuffer(indexCount), indices.type());
    }

    private void draw(GpuBufferSlice transforms, GpuBuffer indexBuffer, VertexFormat.IndexType indexType) {
        var renderTarget = Minecraft.getInstance().getMainRenderTarget();
        var colorTexture = RenderSystem.outputColorTextureOverride != null ? RenderSystem.outputColorTextureOverride : renderTarget.getColorTextureView();
        var depthTexture = RenderSystem.outputDepthTextureOverride != null ? RenderSystem.outputDepthTextureOverride : renderTarget.getDepthTextureView();
        // looking a texture up loads it the first time, which a render pass does not allow, so before it as RenderType#draw
        var textures = renderType.state.getTextures();
        try (var renderPass = RenderSystem.getDevice()
                .createCommandEncoder()
                .createRenderPass(() -> "Universal mesh", colorTexture, OptionalInt.empty(), depthTexture, OptionalDouble.empty())) {
            renderPass.setPipeline(renderType.pipeline());
            var scissorState = RenderSystem.getScissorStateForRenderTypeDraws();
            if (scissorState.enabled()) {
                renderPass.enableScissor(scissorState.x(), scissorState.y(), scissorState.width(), scissorState.height());
            }
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", transforms);
            renderPass.setVertexBuffer(0, vertexBuffer);
            for (var texture : textures.entrySet()) {
                renderPass.bindTexture(texture.getKey(), texture.getValue().textureView(), texture.getValue().sampler());
            }
            renderPass.setIndexBuffer(indexBuffer, indexType);
            renderPass.drawIndexed(0, 0, indexCount, 1);
        }
    }

    public void replay(Renderer renderer) {
        drawer.accept(renderer);
    }

    @Override
    public void close() {
        if (vertexBuffer != null) {
            vertexBuffer.close();
        }
    }

    public record Prepared(MinecraftMesh mesh, GpuBufferSlice transforms, GpuBuffer indexBuffer, VertexFormat.IndexType indexType) {

        public void draw() {
            mesh.draw(transforms, indexBuffer, indexType);
        }
    }

}
