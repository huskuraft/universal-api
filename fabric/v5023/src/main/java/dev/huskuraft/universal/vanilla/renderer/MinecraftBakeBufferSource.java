package dev.huskuraft.universal.vanilla.renderer;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.huskuraft.universal.api.renderer.BufferSource;
import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.VertexBuffer;

// what a mesh's drawer writes through getBuffer, written into the mesh on end
public final class MinecraftBakeBufferSource implements BufferSource {

    private final VertexConsumer refs;
    private final List<BufferedVertices> buffered = new ArrayList<>();

    public MinecraftBakeBufferSource(VertexConsumer refs) {
        this.refs = refs;
    }

    @Override
    public VertexConsumer refs() {
        return refs;
    }

    @Override
    public VertexBuffer getBuffer(RenderLayer renderLayer) {
        var vertices = new ArrayList<MinecraftVertexBuffer.Vertex>();
        buffered.add(new BufferedVertices(renderLayer, vertices));
        return new MinecraftVertexBuffer(vertices);
    }

    @Override
    public void end() {
        for (var bufferedVertices : buffered) {
            var tinted = MinecraftRenderLayer.tint(bufferedVertices.renderLayer(), refs);
            for (var vertex : bufferedVertices.vertices()) {
                vertex.emit(tinted);
            }
        }
        buffered.clear();
    }

    private record BufferedVertices(RenderLayer renderLayer, List<MinecraftVertexBuffer.Vertex> vertices) {
    }

}
