package dev.huskuraft.universal.vanilla.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.util.ARGB;

/**
 * Multiplies every vertex colour written through it by a fixed ARGB tint.
 *
 * <p>Both colour paths are covered: the per-element {@code setColor} calls, and the packed
 * {@code addVertex} that block and quad emission funnel into, which is forwarded as-is so the
 * delegate keeps its fast path.
 */
record MinecraftTintedVertexConsumer(
        VertexConsumer delegate,
        int tint
) implements VertexConsumer {

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        delegate.addVertex(x, y, z);
        return this;
    }

    @Override
    public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
        delegate.addVertex(x, y, z, ARGB.multiply(color, tint), u, v, overlay, light, normalX, normalY, normalZ);
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        delegate.setColor(ARGB.multiply(ARGB.color(alpha, red, green, blue), tint));
        return this;
    }

    @Override
    public VertexConsumer setColor(int color) {
        delegate.setColor(ARGB.multiply(color, tint));
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        delegate.setUv(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        delegate.setUv1(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        delegate.setUv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv3(float u, float v) {
        delegate.setUv3(u, v);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        delegate.setNormal(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        delegate.setLineWidth(width);
        return this;
    }

}
