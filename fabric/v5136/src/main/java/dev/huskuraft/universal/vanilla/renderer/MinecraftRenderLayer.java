package dev.huskuraft.universal.vanilla.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.Shader;
import dev.huskuraft.universal.api.renderer.programs.CompositeRenderState;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.rendertype.RenderType;

// a layer and its tint: from 1.21.6 uniforms cannot be set, so the tint goes into vertex colour
public record MinecraftRenderLayer(
        RenderType refs,
        ResourceLocation texture,
        int tint,
        GuiPipeline guiPipeline
) implements RenderLayer {

    private static final String TINT_UNIFORM = "TintColor";
    private static final int NO_TINT = 0xFFFFFFFF;

    static int captureTint(Shader shader, CompositeRenderState state) {
        if (shader.getUniforms().stream().noneMatch(uniform -> uniform.name().equals(TINT_UNIFORM))) {
            return NO_TINT;
        }
        float[] value;
        try {
            value = MinecraftUniform.capture(state.texturingState().setupState()).get(TINT_UNIFORM);
        } catch (RuntimeException e) {
            // absent before the first resource reload; such a layer goes untinted
            return NO_TINT;
        } finally {
            state.texturingState().clearState().run();
        }
        if (value == null || value.length != 4) {
            return NO_TINT;
        }
        return channel(value[3]) << 24 | channel(value[0]) << 16 | channel(value[1]) << 8 | channel(value[2]);
    }

    private static int channel(float value) {
        return Math.round(Math.max(0f, Math.min(1f, value)) * 255f);
    }

    public static VertexConsumer tint(RenderLayer renderLayer, VertexConsumer consumer) {
        if (renderLayer instanceof MinecraftRenderLayer layer && layer.tint != NO_TINT) {
            return new MinecraftTintedVertexConsumer(consumer, layer.tint);
        }
        return consumer;
    }

}
