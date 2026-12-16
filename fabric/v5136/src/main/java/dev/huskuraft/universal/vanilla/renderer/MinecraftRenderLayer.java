package dev.huskuraft.universal.vanilla.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.renderer.RenderLayer;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.rendertype.RenderType;

// a layer and its tint, which goes into vertex colour
public record MinecraftRenderLayer(
        RenderType refs,
        ResourceLocation texture,
        int tint,
        GuiPipeline guiPipeline
) implements RenderLayer {

    private static final int NO_TINT = 0xFFFFFFFF;

    public static VertexConsumer tint(RenderLayer renderLayer, VertexConsumer consumer) {
        if (renderLayer instanceof MinecraftRenderLayer layer && layer.tint != NO_TINT) {
            return new MinecraftTintedVertexConsumer(consumer, layer.tint);
        }
        return consumer;
    }

}
