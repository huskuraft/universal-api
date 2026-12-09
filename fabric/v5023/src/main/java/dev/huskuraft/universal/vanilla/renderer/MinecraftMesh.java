package dev.huskuraft.universal.vanilla.renderer;

import java.util.function.Consumer;
import java.util.function.Supplier;

import org.joml.Matrix4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;

import dev.huskuraft.universal.api.renderer.Mesh;
import dev.huskuraft.universal.api.renderer.Renderer;
import net.minecraft.client.renderer.StagedVertexBuffer;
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

    // in a render pass of the caller's, as the feature renderers draw into theirs
    public void render(Matrix4f pose, Supplier<RenderPass> renderPassSupplier) {
        var prepared = prepare(pose);
        if (prepared == null) {
            return;
        }
        try (var renderPass = renderPassSupplier.get()) {
            prepared.draw(renderPass);
        }
    }

    // uploads the transforms, so it runs before the render pass it is drawn in opens, as the feature renderers prepare theirs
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
        return new Prepared(prepared, new StagedVertexBuffer.ExecuteInfo(vertexBuffer, indices.getBuffer(indexCount), indices.type(), 0, 0, indexCount, primitiveTopology));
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

    public record Prepared(PreparedRenderType renderType, StagedVertexBuffer.ExecuteInfo info) {

        public void draw(RenderPass renderPass) {
            renderType.drawFromBuffer(info, renderPass);
        }
    }

}
