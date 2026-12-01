package dev.huskuraft.universal.vanilla.renderer;

import java.util.List;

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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

public class MinecraftRenderer extends Renderer {

    private final Minecraft minecraftClient;
    private final ModelBlockRenderer minecraftBlockRenderer;
    /**
     * Scratch pose reused while replaying block quads. Custom geometry callbacks run one at a
     * time on the render thread, so a single instance is enough.
     */
    private final PoseStack.Pose blockQuadPose = new PoseStack.Pose();
    private final PoseStack minecraftMatrixStack;
    private final SubmitNodeCollector minecraftSubmitNodeCollector;
    private final GuiGraphicsExtractor minecraftRendererProvider;
    private final MatrixStack matrixStack;
    private final BufferSource bufferSource;
    private final MinecraftBufferSource minecraftBufferSource;
    private final MinecraftGuiBufferSource minecraftGuiBufferSource;

    public MinecraftRenderer(PoseStack minecraftMatrixStack, SubmitNodeCollector minecraftSubmitNodeCollector) {
        this.minecraftClient = Minecraft.getInstance();
        this.minecraftBlockRenderer = new ModelBlockRenderer(
                minecraftClient.options.ambientOcclusion().get(),
                false,
                minecraftClient.getBlockColors());
        this.minecraftMatrixStack = minecraftMatrixStack;
        this.minecraftSubmitNodeCollector = minecraftSubmitNodeCollector;
        this.minecraftRendererProvider = null;
        this.matrixStack = new MinecraftMatrixStack(minecraftMatrixStack);
        this.minecraftBufferSource = new MinecraftBufferSource(minecraftSubmitNodeCollector);
        this.bufferSource = minecraftBufferSource;
        this.minecraftGuiBufferSource = null;
    }

    public MinecraftRenderer(GuiGraphicsExtractor minecraftRendererProvider) {
        this.minecraftClient = Minecraft.getInstance();
        this.minecraftBlockRenderer = new ModelBlockRenderer(
                minecraftClient.options.ambientOcclusion().get(),
                false,
                minecraftClient.getBlockColors());
        this.minecraftMatrixStack = new PoseStack();
        this.minecraftSubmitNodeCollector = null;
        this.minecraftRendererProvider = minecraftRendererProvider;
        this.matrixStack = new MinecraftGuiMatrixStack(minecraftMatrixStack, minecraftRendererProvider.pose());
        this.minecraftGuiBufferSource = new MinecraftGuiBufferSource(minecraftRendererProvider.guiRenderState);
        this.bufferSource = minecraftGuiBufferSource;
        this.minecraftBufferSource = null;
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
        if (minecraftBufferSource != null) {
            minecraftBufferSource.end();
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

    @Override
    protected int renderTextInternal(Typeface typeface, Text text, int x, int y, int color, int backgroundColor, boolean shadow, boolean seeThrough, int lightMap) {
        var minecraftTypeface = (Font) typeface.reference();
        var minecraftText = (Component) text.reference();
        if (minecraftRendererProvider != null) {
            color = ARGB.multiply(color, minecraftGuiBufferSource.getShaderColor());
            minecraftRendererProvider.text(minecraftTypeface, minecraftText, x, y, color, shadow);
            return endX(minecraftTypeface, minecraftText, x, shadow);
        }
        // 26.3 routes SEE_THROUGH text into its own pass, drawn after translucent geometry
        // without depth, so the plain collector call keeps it on top.
        minecraftMatrixStack.pushPose();
        // Vanilla's 1.21.2+ world text is the API's camera-facing pose with z flipped (see
        // MinecraftCamera#rotation); only that way does its background sit behind the glyphs.
        minecraftMatrixStack.scale(1.0F, 1.0F, -1.0F);
        minecraftSubmitNodeCollector.submitText(
                minecraftMatrixStack,
                x,
                y,
                minecraftText.getVisualOrderText(),
                shadow,
                seeThrough ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL,
                lightMap,
                color,
                backgroundColor,
                0);
        minecraftMatrixStack.popPose();
        return endX(minecraftTypeface, minecraftText, x, shadow);
    }

    @Override
    public void renderItem(ItemStack stack, int x, int y) {
        minecraftRendererProvider.item(stack.reference(), x, y);
    }

    @Override
    public void renderTooltip(Typeface typeface, List<Text> list, int x, int y) {
        minecraftRendererProvider.tooltip(
                typeface.reference(),
                list.stream()
                        .map(text -> ClientTooltipComponent.create(((Component) text.reference()).getVisualOrderText()))
                        .toList(),
                x,
                y,
                DefaultTooltipPositioner.INSTANCE,
                null,
                // 26.3 made the title gap optional; keep the gap every earlier version drew.
                true
        );
    }

    @Override
    public void renderBlockState(RenderLayer renderLayer, World world, BlockPosition blockPosition, BlockState blockState) {
        var minecraftWorld = (BlockAndTintGetter) world.reference();
        var minecraftRenderLayer = (RenderType) renderLayer.reference();
        var minecraftBlockState = (net.minecraft.world.level.block.state.BlockState) blockState.reference();
        var minecraftBlockPosition = MinecraftConvertor.toPlatformBlockPosition(blockPosition);
        var minecraftBlockModel = minecraftClient.getModelManager().getBlockStateModelSet().get(minecraftBlockState);
        var seed = minecraftBlockState.getSeed(minecraftBlockPosition);

        MinecraftBufferSource.submitCustomGeometry(
                minecraftSubmitNodeCollector,
                minecraftMatrixStack,
                minecraftRenderLayer,
                (pose, buffer) -> {
                    var consumer = MinecraftRenderLayer.tint(renderLayer, buffer);
                    minecraftBlockRenderer.tesselateBlock(
                            (x, y, z, quad, instance) -> {
                                // Pose#set copies the submitted normal matrix verbatim, unlike
                                // PoseStack#mulPose which throws it away and recomputes it.
                                blockQuadPose.set(pose);
                                blockQuadPose.translate(x, y, z);
                                consumer.putBakedQuad(blockQuadPose, quad, instance);
                            },
                            0,
                            0,
                            0,
                            minecraftWorld,
                            minecraftBlockPosition,
                            minecraftBlockState,
                            minecraftBlockModel,
                            seed);
                });
    }

    @Override
    public void renderBlockEntity(RenderLayer renderLayer, World world, BlockPosition blockPosition, BlockEntity blockEntity) {
        var minecraftBlockEntityRenderDispatcher = minecraftClient.getBlockEntityRenderDispatcher();
        var minecraftBlockEntity = (net.minecraft.world.level.block.entity.BlockEntity) blockEntity.reference();

        minecraftBlockEntity.setLevel(world.reference());
        var renderState = minecraftBlockEntityRenderDispatcher.tryExtractRenderState(minecraftBlockEntity, 0f, null, false);
        if (renderState == null) {
            return;
        }
        minecraftBlockEntityRenderDispatcher.submit(
                renderState,
                minecraftMatrixStack,
                minecraftSubmitNodeCollector,
                minecraftClient.gameRenderer.gameRenderState().levelRenderState.cameraRenderState
        );
    }

}
