package dev.huskuraft.universal.vanilla.renderer;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3x2f;

import dev.huskuraft.universal.api.renderer.VertexBuffer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.util.ARGB;

public final class MinecraftGuiVertexBuffer implements VertexBuffer {

    private static final Matrix3x2f IDENTITY = new Matrix3x2f();

    private final GuiRenderState renderState;
    private final RenderPipeline pipeline;
    private final TextureSetup textureSetup;
    private final boolean textured;
    private final ScreenRectangle scissorArea;
    private final int shaderColor;
    private final List<Vertex> vertices = new ArrayList<>(4);
    private Vertex current;

    public MinecraftGuiVertexBuffer(GuiRenderState renderState, RenderPipeline pipeline, TextureSetup textureSetup, boolean textured, ScreenRectangle scissorArea, int shaderColor) {
        this.renderState = renderState;
        this.pipeline = pipeline;
        this.textureSetup = textureSetup;
        this.textured = textured;
        this.scissorArea = scissorArea;
        this.shaderColor = shaderColor;
    }

    @Override
    public Object refs() {
        return renderState;
    }

    @Override
    public VertexBuffer vertex(double x, double y, double z) {
        current = new Vertex((float) x, (float) y, -1, 0, 0);
        return this;
    }

    @Override
    public VertexBuffer color(int red, int green, int blue, int alpha) {
        current = current.withColor(alpha << 24 | red << 16 | green << 8 | blue);
        return this;
    }

    @Override
    public VertexBuffer uv(float u, float v) {
        current = current.withUv(u, v);
        return this;
    }

    @Override
    public VertexBuffer uv1(int u, int v) {
        return this;
    }

    @Override
    public VertexBuffer uv2(int u, int v) {
        return this;
    }

    @Override
    public VertexBuffer normal(float x, float y, float z) {
        return this;
    }

    @Override
    public void endVertex() {
        vertices.add(current.withColor(ARGB.multiply(current.color(), shaderColor)));
        current = null;
        if (vertices.size() == 4) {
            renderState.submitGuiElement(new Element(pipeline, textureSetup, textured, List.copyOf(vertices), scissorArea));
            vertices.clear();
        }
    }

    private record Vertex(float x, float y, int color, float u, float v) {

        private Vertex withColor(int color) {
            return new Vertex(x, y, color, u, v);
        }

        private Vertex withUv(float u, float v) {
            return new Vertex(x, y, color, u, v);
        }

    }

    private record Element(
            RenderPipeline pipeline,
            TextureSetup textureSetup,
            boolean textured,
            List<Vertex> vertices,
            ScreenRectangle scissorArea,
            ScreenRectangle bounds
    ) implements GuiElementRenderState {

        private Element(RenderPipeline pipeline, TextureSetup textureSetup, boolean textured, List<Vertex> vertices, ScreenRectangle scissorArea) {
            this(pipeline, textureSetup, textured, vertices, scissorArea, getBounds(vertices, scissorArea));
        }

        @Override
        public void buildVertices(VertexConsumer consumer, float z) {
            for (var vertex : vertices) {
                var builder = consumer.addVertexWith2DPose(IDENTITY, vertex.x(), vertex.y(), z);
                if (textured) {
                    builder.setUv(vertex.u(), vertex.v());
                }
                builder.setColor(vertex.color());
            }
        }

        private static ScreenRectangle getBounds(List<Vertex> vertices, ScreenRectangle scissorArea) {
            var minX = (int) Math.floor(vertices.stream().mapToDouble(Vertex::x).min().orElse(0));
            var minY = (int) Math.floor(vertices.stream().mapToDouble(Vertex::y).min().orElse(0));
            var maxX = (int) Math.ceil(vertices.stream().mapToDouble(Vertex::x).max().orElse(0));
            var maxY = (int) Math.ceil(vertices.stream().mapToDouble(Vertex::y).max().orElse(0));
            var bounds = new ScreenRectangle(minX, minY, maxX - minX, maxY - minY);
            return scissorArea == null ? bounds : scissorArea.intersection(bounds);
        }

    }

}
