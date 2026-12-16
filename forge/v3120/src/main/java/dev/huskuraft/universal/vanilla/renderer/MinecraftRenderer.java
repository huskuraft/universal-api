package dev.huskuraft.universal.vanilla.renderer;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;

import dev.huskuraft.universal.api.core.BlockEntity;
import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.BlockState;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.gui.Typeface;
import dev.huskuraft.universal.api.renderer.BufferSource;
import dev.huskuraft.universal.api.renderer.MatrixStack;
import dev.huskuraft.universal.api.renderer.Mesh;
import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.Renderer;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.universal.vanilla.core.MinecraftConvertor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

public class MinecraftRenderer extends Renderer {

    private static final RandomSource RAND = RandomSource.create();
    private static final int FONT_ALPHA_MASK = 0xFC000000;
    private final Minecraft minecraftClient;
    private final PoseStack minecraftMatrixStack;
    private final MultiBufferSource.BufferSource minecraftBufferSource;
    private final Screen minecraftRendererProvider;

    public MinecraftRenderer(PoseStack minecraftMatrixStack) {
        this(minecraftMatrixStack, Minecraft.getInstance().renderBuffers().bufferSource());
    }

    // minecraftBufferSource: a mesh's buffer while baking
    private MinecraftRenderer(PoseStack minecraftMatrixStack, MultiBufferSource.BufferSource minecraftBufferSource) {
        this.minecraftClient = Minecraft.getInstance();
        this.minecraftMatrixStack = minecraftMatrixStack;
        this.minecraftBufferSource = minecraftBufferSource;
        // sized like a real screen: vanilla keeps tooltips inside it
        this.minecraftRendererProvider = new Screen(Component.empty()) {{ init(Minecraft.getInstance(), Minecraft.getInstance().getWindow().getGuiScaledWidth(), Minecraft.getInstance().getWindow().getGuiScaledHeight()); }};
    }

    @Override
    public MatrixStack matrixStack() {
        return new MinecraftMatrixStack(minecraftMatrixStack);
    }

    @Override
    protected void enableScissor(int x, int y, int width, int height) {
        RenderSystem.enableScissor(x, y, width, height);
    }

    @Override
    protected void disableScissor() {
        RenderSystem.disableScissor();
    }

    @Override
    public void setRsShaderColor(float red, float green, float blue, float alpha) {
//        minecraftRendererProvider.flushIfManaged();
        RenderSystem.setShaderColor(red, green, blue, alpha);
    }

    @Override
    public BufferSource bufferSource() {
        return new MinecraftBufferSource(minecraftBufferSource);
    }

    @Override
    public void flush() {
//        RenderSystem.disableDepthTest();
        minecraftBufferSource.endBatch();
//        RenderSystem.enableDepthTest();
    }

    @Override
    protected int renderTextInternal(Typeface typeface, Text text, int x, int y, int color, int backgroundColor, boolean shadow, boolean seeThrough, int lightMap) {
        var minecraftTypeface = (Font) typeface.reference();
        var minecraftText = (Component) text.reference();
        var shaderColor = RenderSystem.getShaderColor().clone();
        var textColor = multiplyColor((color & FONT_ALPHA_MASK) == 0 ? color | 0xFF000000 : color, shaderColor);
        if ((textColor & FONT_ALPHA_MASK) == 0) {
            return x + minecraftTypeface.width(minecraftText) + (shadow ? 1 : 0);
        }
        var endX = minecraftTypeface.drawInBatch(minecraftText,
                x,
                y,
                textColor,
                shadow,
                minecraftMatrixStack.last().pose(),
                minecraftBufferSource,
                seeThrough,
                multiplyColor(backgroundColor, shaderColor),
                lightMap);
        minecraftBufferSource.endBatch();
        setShaderColor(shaderColor);
        return endX;
    }

    @Override
    public void renderItem(ItemStack stack, int x, int y) {
        var shaderColor = RenderSystem.getShaderColor().clone();
        RenderSystem.getModelViewStack().pushPose();
        RenderSystem.getModelViewStack().mulPoseMatrix(minecraftMatrixStack.last().pose());
        RenderSystem.applyModelViewMatrix();
        minecraftClient.getItemRenderer().renderGuiItem(stack.reference(), x, y);
        RenderSystem.getModelViewStack().popPose();
        RenderSystem.applyModelViewMatrix();
        setShaderColor(shaderColor);
    }

    @Override
    public void renderTooltip(Typeface typeface, List<Text> list, int x, int y) {
        var shaderColor = RenderSystem.getShaderColor().clone();
        minecraftRendererProvider.renderTooltip(minecraftMatrixStack, list.stream().map(text -> (Component) text.reference()).toList(), Optional.empty(), x, y);
        setShaderColor(shaderColor);
    }

    private static void setShaderColor(float[] color) {
        RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
    }

    private static int multiplyColor(int color, float[] shaderColor) {
        return (int) ((color >>> 24) * shaderColor[3]) << 24
                | (int) ((color >> 16 & 0xFF) * shaderColor[0]) << 16
                | (int) ((color >> 8 & 0xFF) * shaderColor[1]) << 8
                | (int) ((color & 0xFF) * shaderColor[2]);
    }

    @Override
    public void renderBlockState(RenderLayer renderLayer, World world, BlockPosition blockPosition, BlockState blockState) {
        var minecraftBlockRenderer = minecraftClient.getBlockRenderer();
        var minecraftWorld = (Level) world.reference();
        var minecraftRenderLayer = (RenderType) renderLayer.reference();
        var minecraftBlockState = (net.minecraft.world.level.block.state.BlockState) blockState.reference();
        var minecraftBlockPosition = MinecraftConvertor.toPlatformBlockPosition(blockPosition);

        minecraftBlockRenderer.getModelRenderer().tesselateBlock(
                minecraftWorld,
                minecraftBlockRenderer.getBlockModel(minecraftBlockState),
                minecraftBlockState,
                minecraftBlockPosition,
                minecraftMatrixStack,
                MinecraftRenderLayer.tint(renderLayer, minecraftBufferSource.getBuffer(minecraftRenderLayer)),
                false,
                RAND,
                minecraftBlockState.getSeed(minecraftBlockPosition),
                OverlayTexture.NO_OVERLAY);
    }

    @Override
    public void renderBlockEntity(RenderLayer renderLayer, World world, BlockPosition blockPosition, BlockEntity blockEntity) {
        var minecraftBlockEntityRenderDispatcher = minecraftClient.getBlockEntityRenderDispatcher();
        var minecraftBlockEntity = (net.minecraft.world.level.block.entity.BlockEntity) blockEntity.reference();

        minecraftBlockEntity.setLevel(world.reference());
        minecraftBlockEntityRenderDispatcher.render(minecraftBlockEntity, 0f, minecraftMatrixStack, minecraftBufferSource);


    }

    @Override
    public Mesh bakeMesh(RenderLayer renderLayer, Consumer<Renderer> drawer) {
        return MinecraftMesh.bake(renderLayer.reference(), bufferSource -> drawer.accept(new MinecraftRenderer(new PoseStack(), bufferSource)));
    }

    @Override
    public void renderMesh(Mesh mesh) {
        if (mesh instanceof MinecraftMesh minecraftMesh) {
            flush();
            minecraftMesh.render(minecraftMatrixStack.last().pose());
        } else {
            super.renderMesh(mesh);
        }
    }

}
