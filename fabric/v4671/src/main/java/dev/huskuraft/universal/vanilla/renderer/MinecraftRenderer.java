package dev.huskuraft.universal.vanilla.renderer;

import java.util.List;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.huskuraft.universal.api.core.BlockEntity;
import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.BlockState;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.gui.Typeface;
import dev.huskuraft.universal.api.renderer.BufferSource;
import dev.huskuraft.universal.api.renderer.MatrixStack;
import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.Renderer;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.universal.vanilla.core.MinecraftConvertor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

public class MinecraftRenderer extends Renderer {

    private static final RandomSource RAND = RandomSource.create();
    private final Minecraft minecraftClient;
    private final PoseStack minecraftMatrixStack;
    private final MultiBufferSource.BufferSource minecraftBufferSource;
    private final GuiGraphics minecraftRendererProvider;
    private final MatrixStack matrixStack;
    private final BufferSource bufferSource;
    private final MinecraftGuiBufferSource minecraftGuiBufferSource;

    public MinecraftRenderer(PoseStack minecraftMatrixStack) {
        this.minecraftClient = Minecraft.getInstance();
        this.minecraftMatrixStack = minecraftMatrixStack;
        this.minecraftBufferSource = minecraftClient.renderBuffers().bufferSource();
        this.minecraftRendererProvider = null;
        this.matrixStack = new MinecraftMatrixStack(minecraftMatrixStack);
        this.bufferSource = new MinecraftBufferSource(minecraftBufferSource);
        this.minecraftGuiBufferSource = null;
    }

    public MinecraftRenderer(GuiGraphics minecraftRendererProvider) {
        this.minecraftClient = Minecraft.getInstance();
        this.minecraftMatrixStack = new PoseStack();
        this.minecraftBufferSource = minecraftClient.renderBuffers().bufferSource();
        this.minecraftRendererProvider = minecraftRendererProvider;
        this.matrixStack = new MinecraftGuiMatrixStack(minecraftMatrixStack, minecraftRendererProvider.pose());
        this.minecraftGuiBufferSource = new MinecraftGuiBufferSource(minecraftRendererProvider.guiRenderState);
        this.bufferSource = minecraftGuiBufferSource;
    }

    @Override
    public MatrixStack matrixStack() {
        return matrixStack;
    }

    @Override
    protected void enableScissor(int x, int y, int width, int height) {
        if (minecraftRendererProvider != null) {
            var scissorArea = toGuiScissorArea(x, y, width, height);
            minecraftRendererProvider.enableScissor(scissorArea.left(), scissorArea.top(), scissorArea.right(), scissorArea.bottom());
            minecraftGuiBufferSource.setScissorArea(scissorArea);
        }
    }

    @Override
    protected void restoreScissor(int x, int y, int width, int height) {
        if (minecraftRendererProvider != null) {
            minecraftRendererProvider.disableScissor();
            minecraftGuiBufferSource.setScissorArea(toGuiScissorArea(x, y, width, height));
        }
    }

    @Override
    protected void disableScissor() {
        if (minecraftRendererProvider != null) {
            minecraftRendererProvider.disableScissor();
            minecraftGuiBufferSource.setScissorArea(null);
        }
    }

    private ScreenRectangle toGuiScissorArea(int x, int y, int width, int height) {
        var scale = getWindow().getGuiScaledFactor();
        var left = (int) (x / scale);
        var top = (int) ((getWindow().getHeight() - y - height) / scale);
        var right = (int) ((x + width) / scale);
        var bottom = (int) ((getWindow().getHeight() - y) / scale);
        return new ScreenRectangle(left, top, right - left, bottom - top);
    }

    @Override
    public void setRsShaderColor(float red, float green, float blue, float alpha) {
        if (minecraftGuiBufferSource != null) {
            minecraftGuiBufferSource.setShaderColor(red, green, blue, alpha);
        }
    }

    @Override
    public BufferSource bufferSource() {
        return bufferSource;
    }

    @Override
    public void flush() {
        if (minecraftRendererProvider == null) {
            minecraftBufferSource.endBatch();
        }
    }

    /**
     * Where the text ends, which is what {@code renderText} has always returned: up to 1.21.5 it
     * passed on {@code Font#drawInBatch}'s {@code (int) endX + (shadow ? 1 : 0)}. 1.21.6 made that
     * method void, and returning the bare width put the API's {@code EditBox} text after the cursor
     * at the left edge, on top of the text before it.
     */
    private static int endX(Font font, Component text, int x, boolean shadow) {
        return x + font.width(text) + (shadow ? 1 : 0);
    }

    /**
     * The pose world text is drawn with. Since 1.21 vanilla turns text to the camera as
     * {@code rotation * scale(s, -s, s)} (name tags); with the API's pre-1.21 camera
     * ({@link MinecraftCamera#rotation}) that is a caller's usual {@code rotation * scale(-s, -s, s)}
     * with the z axis flipped. Flat text lands in the same place either way, but from 1.21.2 the
     * text background is drawn on the side of the glyphs that only works with vanilla's z, so z is
     * flipped back here; otherwise the background covers the text. (1.21.1 still works unflipped.)
     */
    private Matrix4f textPose() {
        return new Matrix4f(minecraftMatrixStack.last().pose()).scale(1.0F, 1.0F, -1.0F);
    }

    @Override
    protected int renderTextInternal(Typeface typeface, Text text, int x, int y, int color, int backgroundColor, boolean shadow, boolean seeThrough, int lightMap) {
        var minecraftTypeface = (Font) typeface.reference();
        var minecraftText = (Component) text.reference();
        if (minecraftRendererProvider != null) {
            color = ARGB.multiply(color, minecraftGuiBufferSource.getShaderColor());
            minecraftRendererProvider.drawString(minecraftTypeface, minecraftText, x, y, color, shadow);
            return endX(minecraftTypeface, minecraftText, x, shadow);
        }
        minecraftTypeface.drawInBatch(minecraftText,
                x,
                y,
                color,
                shadow,
                textPose(),
                minecraftBufferSource,
                seeThrough ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL,
                backgroundColor,
                lightMap);
        return endX(minecraftTypeface, minecraftText, x, shadow);
    }

    @Override
    public void renderItem(ItemStack stack, int x, int y) {
////        RenderSystem.getModelViewStack().pushPose();
////        RenderSystem.getModelViewStack().mulPoseMatrix(minecraftMatrixStack.last().pose());
////        RenderSystem.applyModelViewMatrix();
        minecraftRendererProvider.renderItem(stack.reference(), x, y);
////        RenderSystem.getModelViewStack().popPose();
////        RenderSystem.applyModelViewMatrix();
    }

    @Override
    public void renderTooltip(Typeface typeface, List<Text> list, int x, int y) {
        minecraftRendererProvider.renderTooltip(
                typeface.reference(),
                list.stream()
                        .map(text -> ClientTooltipComponent.create(((Component) text.reference()).getVisualOrderText()))
                        .toList(),
                x,
                y,
                DefaultTooltipPositioner.INSTANCE,
                null
        );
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
                minecraftBlockRenderer.getBlockModel(minecraftBlockState).collectParts(RAND),
                minecraftBlockState,
                minecraftBlockPosition,
                minecraftMatrixStack,
                MinecraftRenderLayer.tint(renderLayer, minecraftBufferSource.getBuffer(minecraftRenderLayer)),
                false,
//                RAND,
//                minecraftBlockState.getSeed(minecraftBlockPosition),
                OverlayTexture.NO_OVERLAY);
    }

    @Override
    public void renderBlockEntity(RenderLayer renderLayer, World world, BlockPosition blockPosition, BlockEntity blockEntity) {
        var minecraftBlockEntityRenderDispatcher = minecraftClient.getBlockEntityRenderDispatcher();
        var minecraftBlockEntity = (net.minecraft.world.level.block.entity.BlockEntity) blockEntity.reference();

        minecraftBlockEntity.setLevel(world.reference());
        var renderState = minecraftBlockEntityRenderDispatcher.tryExtractRenderState(minecraftBlockEntity, 0f, null);
        if (renderState == null) {
            return;
        }
        minecraftBlockEntityRenderDispatcher.submit(
                renderState,
                minecraftMatrixStack,
                minecraftClient.gameRenderer.getSubmitNodeStorage(),
                minecraftClient.gameRenderer.getLevelRenderState().cameraRenderState
        );


    }


}
