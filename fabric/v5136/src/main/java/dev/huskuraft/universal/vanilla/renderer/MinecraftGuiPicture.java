package dev.huskuraft.universal.vanilla.renderer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

import org.joml.Matrix3x2f;
import org.joml.Matrix4f;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;

// 3D drawn in a screen: the GUI only draws 2D, so it is drawn right away into a texture of its own, which the GUI blits
// in its place, as PictureInPictureRenderer does (one texture each, where vanilla shares one per kind of picture)
final class MinecraftGuiPicture {

    // a texture idle this many frames is freed
    private static final int MAX_IDLE_FRAMES = 120;

    private static final List<Target> TARGETS = new ArrayList<>();
    private static final Projection PROJECTION = new Projection();
    private static final ProjectionMatrixBuffer PROJECTION_BUFFER = new ProjectionMatrixBuffer("Universal GUI picture");
    // drained by every FeatureRenderDispatcher#prepareFrame
    private static final SubmitNodeStorage SUBMITS = new SubmitNodeStorage();
    private static long lastFrameTimeNs = -1;
    private static long frame;

    private final Target target;
    private final ScreenRectangle area;
    private final int scale;

    private MinecraftGuiPicture(Target target, ScreenRectangle area, int scale) {
        this.target = target;
        this.area = area;
        this.scale = scale;
    }

    // area: the screen rectangle it covers; null when none of it can be seen
    static MinecraftGuiPicture begin(GuiRenderState guiRenderState, ScreenRectangle area, ScreenRectangle scissorArea) {
        var bounds = scissorArea == null ? area : scissorArea.intersection(area);
        if (bounds == null || area.width() <= 0 || area.height() <= 0) {
            return null;
        }
        nextFrameIfStarted();
        var scale = Minecraft.getInstance().getWindow().getGuiScale();
        var target = acquire(area.width() * scale, area.height() * scale);
        // reverse-Z from 26.2: the far plane is 0
        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(target.color, GuiRenderer.CLEAR_COLOR, target.depth, 0.0);
        guiRenderState.addGuiElement(new BlitRenderState(
                GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA,
                TextureSetup.singleTexture(target.colorView, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST)),
                new Matrix3x2f(),
                area.left(),
                area.top(),
                area.right(),
                area.bottom(),
                0.0F,
                1.0F,
                1.0F,
                0.0F,
                -1,
                scissorArea));
        return new MinecraftGuiPicture(target, area, scale);
    }

    static SubmitNodeStorage submits() {
        return SUBMITS;
    }

    // a pose in screen coordinates, moved into this picture's texture
    PoseStack poseStack(Matrix4f pose) {
        var poseStack = new PoseStack();
        poseStack.mulPose(new Matrix4f().scale(scale, scale, 1.0F).translate(-area.left(), -area.top(), 0.0F).mul(pose));
        return poseStack;
    }

    // what was submitted to submits(), as PictureInPictureRenderer#prepare draws it
    void drawSubmits() {
        begin();
        try (var frame = Minecraft.getInstance().gameRenderer.featureRenderDispatcher().prepareFrame(SUBMITS);
             var renderPass = openRenderPass()) {
            RenderSystem.bindDefaultUniforms(renderPass);
            FeatureRenderDispatcher.renderAllFeatures(renderPass, frame);
        } finally {
            end();
        }
    }

    // pose: from poseStack
    void drawMesh(MinecraftMesh mesh, Matrix4f pose) {
        begin();
        try {
            mesh.render(pose, this::openRenderPass);
        } finally {
            end();
        }
    }

    // 26.3 has no output override: drawing into the texture means a render pass on it
    private RenderPass openRenderPass() {
        return RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Universal GUI picture", RenderPassLayouts.COLOR_DEPTH, target.colorView, Optional.empty(), target.depthView, OptionalDouble.empty());
    }

    private void begin() {
        RenderSystem.backupProjectionMatrix();
        PROJECTION.setupOrtho(-1000.0F, 1000.0F, target.width, target.height, true);
        RenderSystem.setProjectionMatrix(PROJECTION_BUFFER.getBuffer(PROJECTION), ProjectionType.ORTHOGRAPHIC);
        var modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushMatrix();
        modelViewStack.identity();
    }

    private void end() {
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.restoreProjectionMatrix();
    }

    // a texture can be drawn into again once the GUI has blitted it, so from the next frame on;
    // frameTimeNs is set once a frame, and if two frames ever took the same time only an extra texture is made
    private static void nextFrameIfStarted() {
        var frameTimeNs = Minecraft.getInstance().getFrameTimeNs();
        if (frameTimeNs == lastFrameTimeNs) {
            return;
        }
        lastFrameTimeNs = frameTimeNs;
        frame++;
        TARGETS.removeIf(target -> {
            if (frame - target.lastUsedFrame > MAX_IDLE_FRAMES) {
                target.close();
                return true;
            }
            return false;
        });
    }

    private static Target acquire(int width, int height) {
        for (var target : TARGETS) {
            if (target.lastUsedFrame != frame && target.width == width && target.height == height) {
                target.lastUsedFrame = frame;
                return target;
            }
        }
        var target = new Target(width, height);
        target.lastUsedFrame = frame;
        TARGETS.add(target);
        return target;
    }

    private static final class Target {

        private final int width;
        private final int height;
        private final GpuTexture color;
        private final GpuTextureView colorView;
        private final GpuTexture depth;
        private final GpuTextureView depthView;
        private long lastUsedFrame;

        private Target(int width, int height) {
            var device = RenderSystem.getDevice();
            this.width = width;
            this.height = height;
            this.color = device.createTexture(() -> "Universal GUI picture texture", GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST, GpuFormat.RGBA8_UNORM, width, height, 1, 1);
            this.colorView = device.createTextureView(color);
            this.depth = device.createTexture(() -> "Universal GUI picture depth texture", GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_COPY_DST, GpuFormat.D32_FLOAT, width, height, 1, 1);
            this.depthView = device.createTextureView(depth);
        }

        private void close() {
            colorView.close();
            color.close();
            depthView.close();
            depth.close();
        }
    }

}
