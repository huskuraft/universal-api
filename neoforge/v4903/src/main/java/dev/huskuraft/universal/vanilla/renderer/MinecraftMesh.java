package dev.huskuraft.universal.vanilla.renderer;

import java.util.function.Consumer;

import org.joml.Matrix4f;

import com.mojang.blaze3d.IndexType;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.huskuraft.universal.api.renderer.Mesh;
import dev.huskuraft.universal.api.renderer.Renderer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;

// tesselated once into a GPU buffer, then drawn with the layer's prepared state, as the feature renderers draw theirs;
// level rendering only takes submits from 26.1 on, so there the drawer runs again on every frame
public final class MinecraftMesh implements Mesh {

    private static final int INITIAL_CAPACITY = 262144;

    private final RenderType renderType;
    private final Consumer<Renderer> drawer;
    private final GpuBuffer vertexBuffer;
    private final PrimitiveTopology primitiveTopology;
    private final int indexCount;

    private MinecraftMesh(RenderType renderType, Consumer<Renderer> drawer, GpuBuffer vertexBuffer, PrimitiveTopology primitiveTopology, int indexCount) {
        this.renderType = renderType;
        this.drawer = drawer;
        this.vertexBuffer = vertexBuffer;
        this.primitiveTopology = primitiveTopology;
        this.indexCount = indexCount;
    }

    public static MinecraftMesh bake(RenderType renderType, Consumer<Renderer> drawer, Consumer<VertexConsumer> tesselator) {
        try (var bytes = new ByteBufferBuilder(INITIAL_CAPACITY)) {
            var builder = new BufferBuilder(bytes, renderType.primitiveTopology(), renderType.format());
            tesselator.accept(builder);
            // null when nothing was drawn
            try (var meshData = builder.build()) {
                if (meshData == null) {
                    return new MinecraftMesh(renderType, drawer, null, renderType.primitiveTopology(), 0);
                }
                var vertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Universal mesh vertex buffer", GpuBuffer.USAGE_VERTEX, meshData.vertexBuffer());
                return new MinecraftMesh(renderType, drawer, vertexBuffer, meshData.drawState().primitiveTopology(), meshData.drawState().indexCount());
            }
        }
    }

    // into RenderSystem's output override when one is set, as PreparedRenderType#drawFromBuffer does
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
        var modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushMatrix();
        modelViewStack.mul(pose);
        var prepared = renderType.prepare();
        modelViewStack.popMatrix();
        var indices = RenderSystem.getSequentialBuffer(primitiveTopology);
        return new Prepared(prepared, vertexBuffer, indices.getBuffer(indexCount), indices.type(), indexCount);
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

    public record Prepared(PreparedRenderType renderType, GpuBuffer vertexBuffer, GpuBuffer indexBuffer, IndexType indexType, int indexCount) {

        public void draw() {
            renderType.drawFromBuffer(vertexBuffer, indexBuffer, indexType, 0, 0, indexCount);
        }
    }

}
