package dev.huskuraft.universal.vanilla.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;

// multiplies every vertex colour by a fixed ARGB tint
record MinecraftTintedVertexConsumer(
        VertexConsumer delegate,
        int tint
) implements VertexConsumer {

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        delegate.vertex(x, y, z);
        return this;
    }

    @Override
    public void vertex(float x, float y, float z, float red, float green, float blue, float alpha, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
        delegate.vertex(x, y, z, multiply(red, 16), multiply(green, 8), multiply(blue, 0), multiply(alpha, 24), u, v, overlay, light, normalX, normalY, normalZ);
    }

    @Override
    public VertexConsumer color(int red, int green, int blue, int alpha) {
        delegate.color(multiply(red, 16), multiply(green, 8), multiply(blue, 0), multiply(alpha, 24));
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        delegate.uv(u, v);
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        delegate.overlayCoords(u, v);
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        delegate.uv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        delegate.normal(x, y, z);
        return this;
    }

    @Override
    public void endVertex() {
        delegate.endVertex();
    }

    @Override
    public void defaultColor(int red, int green, int blue, int alpha) {
        delegate.defaultColor(multiply(red, 16), multiply(green, 8), multiply(blue, 0), multiply(alpha, 24));
    }

    @Override
    public void unsetDefaultColor() {
        delegate.unsetDefaultColor();
    }

    private int multiply(int channel, int shift) {
        return channel * (tint >>> shift & 0xFF) / 255;
    }

    private float multiply(float channel, int shift) {
        return channel * (tint >>> shift & 0xFF) / 255f;
    }

}
