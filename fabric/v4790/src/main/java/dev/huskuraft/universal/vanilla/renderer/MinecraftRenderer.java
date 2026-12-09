package dev.huskuraft.universal.vanilla.renderer;

import java.util.List;
import java.util.function.Consumer;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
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
    // set while baking a mesh: blocks are tesselated straight into it
    private final VertexConsumer bakeConsumer;
    // where 3D goes in a screen, until something 2D is drawn over it
    private MinecraftGuiPicture picture;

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
        this.bakeConsumer = null;
    }

    private MinecraftRenderer(VertexConsumer bakeConsumer) {
        this.minecraftClient = Minecraft.getInstance();
        this.minecraftBlockRenderer = new ModelBlockRenderer(
                minecraftClient.options.ambientOcclusion().get(),
                false,
                minecraftClient.getBlockColors());
        this.minecraftMatrixStack = new PoseStack();
        this.minecraftSubmitNodeCollector = null;
        this.minecraftRendererProvider = null;
        this.matrixStack = new MinecraftMatrixStack(minecraftMatrixStack);
        this.minecraftBufferSource = null;
        this.bufferSource = new MinecraftBakeBufferSource(bakeConsumer);
        this.minecraftGuiBufferSource = null;
        this.bakeConsumer = bakeConsumer;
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
        this.bakeConsumer = null;
    }

    @Override
    public MatrixStack matrixStack() {
        return matrixStack;
    }

    @Override
    protected void enableScissor(int x, int y, int width, int height) {
        picture = null;
        if (minecraftRendererProvider != null) {
            var scissorArea = toGuiScissorArea(x, y, width, height);
            minecraftRendererProvider.enableScissor(scissorArea.left(), scissorArea.top(), scissorArea.right(), scissorArea.bottom());
            minecraftGuiBufferSource.setScissorArea(scissorArea);
        }
    }

    @Override
    protected void restoreScissor(int x, int y, int width, int height) {
        picture = null;
        if (minecraftRendererProvider != null) {
            minecraftRendererProvider.disableScissor();
            minecraftGuiBufferSource.setScissorArea(toGuiScissorArea(x, y, width, height));
        }
    }

    @Override
    protected void disableScissor() {
        picture = null;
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
        picture = null;
        return bufferSource;
    }

    @Override
    public void flush() {
        if (minecraftBufferSource != null) {
            minecraftBufferSource.end();
        }
    }

    // where the text ends, as Font#drawInBatch returned up to 1.21.5
    private static int endX(Font font, Component text, int x, boolean shadow) {
        return x + font.width(text) + (shadow ? 1 : 0);
    }

    @Override
    protected int renderTextInternal(Typeface typeface, Text text, int x, int y, int color, int backgroundColor, boolean shadow, boolean seeThrough, int lightMap) {
        var minecraftTypeface = (Font) typeface.reference();
        var minecraftText = (Component) text.reference();
        if (minecraftRendererProvider != null) {
            picture = null;
            color = ARGB.multiply(color, minecraftGuiBufferSource.getShaderColor());
            minecraftRendererProvider.text(minecraftTypeface, minecraftText, x, y, color, shadow);
            return endX(minecraftTypeface, minecraftText, x, shadow);
        }
        // 26.1: see-through text goes to a later order, after the translucent geometry
        var collector = seeThrough ? minecraftSubmitNodeCollector.order(1) : minecraftSubmitNodeCollector;
        minecraftMatrixStack.pushPose();
        // vanilla's 1.21.2+ world text is the API's camera pose with z flipped (see MinecraftCamera#rotation)
        minecraftMatrixStack.scale(1.0F, 1.0F, -1.0F);
        collector.submitText(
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
        picture = null;
        minecraftRendererProvider.item(stack.reference(), x, y);
    }

    @Override
    public void renderTooltip(Typeface typeface, List<Text> list, int x, int y) {
        picture = null;
        minecraftRendererProvider.tooltip(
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
        if (bakeConsumer != null) {
            tesselateBlock(minecraftMatrixStack.last(), MinecraftRenderLayer.tint(renderLayer, bakeConsumer), world, blockPosition, blockState);
            return;
        }
        if (minecraftRendererProvider != null) {
            var picture = picture();
            if (picture != null) {
                picture.draw(() -> {
                    submitBlock(minecraftClient.gameRenderer.getFeatureRenderDispatcher().getSubmitNodeStorage(), picture.poseStack(minecraftMatrixStack.last().pose()), renderLayer, world, blockPosition, blockState);
                    minecraftClient.gameRenderer.getFeatureRenderDispatcher().renderAllFeatures();
                    // 26.1 features only write to the shared buffer source; ending it is what draws them
                    minecraftClient.renderBuffers().bufferSource().endBatch();
                });
            }
            return;
        }
        submitBlock(minecraftSubmitNodeCollector, minecraftMatrixStack, renderLayer, world, blockPosition, blockState);
    }

    private void submitBlock(SubmitNodeCollector submitNodeCollector, PoseStack poseStack, RenderLayer renderLayer, World world, BlockPosition blockPosition, BlockState blockState) {
        submitNodeCollector.submitCustomGeometry(
                poseStack,
                (RenderType) renderLayer.reference(),
                (pose, buffer) -> tesselateBlock(pose, MinecraftRenderLayer.tint(renderLayer, buffer), world, blockPosition, blockState));
    }

    private void tesselateBlock(PoseStack.Pose pose, VertexConsumer consumer, World world, BlockPosition blockPosition, BlockState blockState) {
        var minecraftWorld = (BlockAndTintGetter) world.reference();
        var minecraftBlockState = (net.minecraft.world.level.block.state.BlockState) blockState.reference();
        var minecraftBlockPosition = MinecraftConvertor.toPlatformBlockPosition(blockPosition);
        var minecraftBlockModel = minecraftClient.getModelManager().getBlockStateModelSet().get(minecraftBlockState);
        var seed = minecraftBlockState.getSeed(minecraftBlockPosition);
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
    }

    @Override
    public void renderBlockEntity(RenderLayer renderLayer, World world, BlockPosition blockPosition, BlockEntity blockEntity) {
        if (bakeConsumer != null) {
            return;
        }
        var minecraftBlockEntityRenderDispatcher = minecraftClient.getBlockEntityRenderDispatcher();
        var minecraftBlockEntity = (net.minecraft.world.level.block.entity.BlockEntity) blockEntity.reference();

        minecraftBlockEntity.setLevel(world.reference());
        var renderState = minecraftBlockEntityRenderDispatcher.tryExtractRenderState(minecraftBlockEntity, 0f, null);
        if (renderState == null) {
            return;
        }
        if (minecraftRendererProvider != null) {
            var picture = picture();
            if (picture != null) {
                // submitted and drawn right away, as vanilla's picture-in-picture renderers do
                picture.draw(() -> {
                    minecraftClient.gameRenderer.getLighting().setupFor(Lighting.Entry.ITEMS_3D);
                    minecraftBlockEntityRenderDispatcher.submit(renderState, picture.poseStack(minecraftMatrixStack.last().pose()), minecraftClient.gameRenderer.getFeatureRenderDispatcher().getSubmitNodeStorage(), new CameraRenderState());
                    minecraftClient.gameRenderer.getFeatureRenderDispatcher().renderAllFeatures();
                    // 26.1 features only write to the shared buffer source; ending it is what draws them
                    minecraftClient.renderBuffers().bufferSource().endBatch();
                });
            }
            return;
        }
        minecraftBlockEntityRenderDispatcher.submit(
                renderState,
                minecraftMatrixStack,
                minecraftSubmitNodeCollector,
                minecraftClient.gameRenderer.getGameRenderState().levelRenderState.cameraRenderState
        );
    }

    @Override
    public Mesh bakeMesh(RenderLayer renderLayer, Consumer<Renderer> drawer) {
        return MinecraftMesh.bake(renderLayer.reference(), drawer, consumer -> {
            var renderer = new MinecraftRenderer(consumer);
            drawer.accept(renderer);
            renderer.bufferSource.end();
        });
    }

    @Override
    public void renderMesh(Mesh mesh) {
        if (!(mesh instanceof MinecraftMesh minecraftMesh)) {
            super.renderMesh(mesh);
            return;
        }
        if (minecraftRendererProvider != null) {
            var picture = picture();
            if (picture != null) {
                picture.draw(() -> minecraftMesh.render(picture.poseStack(minecraftMatrixStack.last().pose()).last().pose()));
            }
            return;
        }
        if (minecraftBufferSource != null && MinecraftLevelMeshes.queue(minecraftMesh, minecraftMatrixStack.last().pose())) {
            return;
        }
        minecraftMesh.replay(this);
    }

    // the scissor area, or the whole screen
    private MinecraftGuiPicture picture() {
        if (picture == null) {
            var scissorArea = minecraftGuiBufferSource.getScissorArea();
            var area = scissorArea != null ? scissorArea : new ScreenRectangle(0, 0, minecraftRendererProvider.guiWidth(), minecraftRendererProvider.guiHeight());
            picture = MinecraftGuiPicture.begin(minecraftRendererProvider.guiRenderState, area, scissorArea);
        }
        return picture;
    }

}
