package dev.huskuraft.universal.vanilla.renderer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.huskuraft.universal.api.renderer.BufferSource;
import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.VertexBuffer;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * Level-space buffer source for Minecraft 26.1+.
 *
 * <p>{@code MultiBufferSource} and its immediate-mode {@code getBuffer(RenderType)} were removed
 * when rendering moved to the deferred "extract render state, then submit" model. The common API
 * still hands out a {@link VertexBuffer} that is written to at call time, so vertices are recorded
 * per {@link RenderType} and replayed through
 * {@link SubmitNodeCollector#submitCustomGeometry} once the frame is drawn.
 *
 * <p>The submit node is only drawn after collection has finished, so the vertex list is submitted
 * as soon as a render type is first used and filled in afterwards; there is nothing left to do on
 * {@link #end()}. Draw order is unaffected because custom geometry submits are batched by render
 * type.
 *
 * <p>Vertices arrive already transformed by the caller (the common API multiplies by the current
 * matrix in {@code VertexBuffer#vertex(Matrix4f, ...)}), so submission uses an identity pose to
 * avoid applying the camera transform twice.
 */
public final class MinecraftBufferSource implements BufferSource {

    private static final PoseStack IDENTITY = new PoseStack();

    private final SubmitNodeCollector refs;
    private final Map<RenderType, List<MinecraftVertexBuffer.Vertex>> buffered = new HashMap<>();

    public MinecraftBufferSource(SubmitNodeCollector refs) {
        this.refs = refs;
    }

    @Override
    public SubmitNodeCollector refs() {
        return refs;
    }

    @Override
    public VertexBuffer getBuffer(RenderLayer renderLayer) {
        return new MinecraftVertexBuffer(buffered.computeIfAbsent((RenderType) renderLayer.reference(), renderType -> {
            var vertices = new ArrayList<MinecraftVertexBuffer.Vertex>();
            submitCustomGeometry(refs, IDENTITY, renderType, (pose, consumer) -> {
                var tinted = MinecraftRenderLayer.tint(renderLayer, consumer);
                for (var vertex : vertices) {
                    vertex.emit(tinted);
                }
            });
            return vertices;
        }));
    }

    /**
     * {@link SubmitNodeCollector#submitCustomGeometry}, except that blended geometry never lands in
     * the order-independent transparency phase.
     *
     * <p>With 26.3's "improved transparency" on, every blended custom geometry submit goes to the
     * OIT phase, which throws for a render type without OIT pipelines, and the API's render layers
     * have none. Those submits go to the solid phase instead: it draws after opaque terrain and
     * before translucent terrain, the same place the classic translucent phase draws them.
     */
    static void submitCustomGeometry(SubmitNodeCollector collector, PoseStack poseStack, RenderType renderType, SubmitNodeCollector.CustomGeometryRenderer renderer) {
        if (renderType.hasBlending()
                && !renderType.isOutline()
                && collector.order(0) instanceof SubmitNodeCollection collection
                && collection.translucentCustomGeometry == collection.oitTranslucent) {
            collection.solid.submit(new CustomFeatureRenderer.Submit(poseStack.last().copy(), renderType, renderer));
            return;
        }
        collector.submitCustomGeometry(poseStack, renderType, renderer);
    }

    @Override
    public void end() {
        // geometry is submitted lazily in getBuffer
    }

}
