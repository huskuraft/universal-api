package dev.huskuraft.universal.vanilla.renderer;

import java.util.List;

import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.huskuraft.universal.api.renderer.VertexBuffer;

/**
 * Accumulates level-space vertices for {@link MinecraftBufferSource}.
 *
 * <p>Since Minecraft 26.1 there is no immediate-mode {@code VertexConsumer} to write into at call
 * time, so each vertex is recorded and later replayed during
 * {@code SubmitNodeCollector#submitCustomGeometry}.
 *
 * <p>Every attribute is replayed unconditionally: {@code BufferBuilder} ignores setters for
 * elements the render type's format does not declare, but throws if an element the format does
 * declare was never written.
 */
public final class MinecraftVertexBuffer implements VertexBuffer {

    private final List<Vertex> sink;

    private float x;
    private float y;
    private float z;
    private int color = 0xffffffff;
    private float u;
    private float v;
    private int overlay;
    private int light;
    private float nx;
    private float ny;
    private float nz;

    public MinecraftVertexBuffer(List<Vertex> sink) {
        this.sink = sink;
    }

    @Override
    public Object refs() {
        return sink;
    }

    @Override
    public MinecraftVertexBuffer vertex(double x, double y, double z) {
        this.x = (float) x;
        this.y = (float) y;
        this.z = (float) z;
        return this;
    }

    @Override
    public MinecraftVertexBuffer color(int red, int green, int blue, int alpha) {
        this.color = alpha << 24 | red << 16 | green << 8 | blue;
        return this;
    }

    @Override
    public MinecraftVertexBuffer uv(float u, float v) {
        this.u = u;
        this.v = v;
        return this;
    }

    @Override
    public MinecraftVertexBuffer uv1(int u, int v) {
        this.overlay = u | v << 16;
        return this;
    }

    @Override
    public MinecraftVertexBuffer uv2(int u, int v) {
        this.light = u | v << 16;
        return this;
    }

    @Override
    public MinecraftVertexBuffer normal(float x, float y, float z) {
        this.nx = x;
        this.ny = y;
        this.nz = z;
        return this;
    }

    @Override
    public void endVertex() {
        sink.add(new Vertex(x, y, z, color, u, v, overlay, light, nx, ny, nz));
    }

    record Vertex(
            float x, float y, float z,
            int color,
            float u, float v,
            int overlay,
            int light,
            float nx, float ny, float nz
    ) {

        void emit(VertexConsumer consumer) {
            consumer.addVertex(x, y, z, color, u, v, overlay, light, nx, ny, nz);
        }

    }

}
