package dev.huskuraft.universal.vanilla.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;

// multiplies every vertex colour by a fixed ARGB tint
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
        delegate.addVertex(x, y, z, multiply(color), u, v, overlay, light, normalX, normalY, normalZ);
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        delegate.setColor(multiply(alpha << 24 | red << 16 | green << 8 | blue));
        return this;
    }

    @Override
    public VertexConsumer setColor(int color) {
        delegate.setColor(multiply(color));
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
    public VertexConsumer setNormal(float x, float y, float z) {
        delegate.setNormal(x, y, z);
        return this;
    }

    private int multiply(int color) {
        return channel(color, 24) << 24 | channel(color, 16) << 16 | channel(color, 8) << 8 | channel(color, 0);
    }

    private int channel(int color, int shift) {
        return (color >>> shift & 0xFF) * (tint >>> shift & 0xFF) / 255;
    }

}
