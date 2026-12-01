package dev.huskuraft.universal.vanilla.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.Shader;
import dev.huskuraft.universal.api.renderer.programs.CompositeRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * A render layer plus the colour its geometry is tinted with.
 *
 * <p>Up to 1.21.5 a layer tinted its geometry by setting the {@code TintColor} uniform of
 * {@code core/block_tinted} from its texturing state. Since 1.21.6 uniforms are buffers Minecraft
 * fills per draw, with no way to pass that value in, so the tint is read off the texturing state
 * once and multiplied into the vertex colour instead, which the shader already multiplies in.
 */
public record MinecraftRenderLayer(
        RenderType refs,
        ResourceLocation texture,
        int tint
) implements RenderLayer {

    /** The uniform {@code Shaders.TINTED_OUTLINE} reads its tint from. */
    private static final String TINT_UNIFORM = "TintColor";
    private static final int NO_TINT = 0xFFFFFFFF;

    /**
     * The tint {@code state}'s texturing state sets on {@code shader}, or white when it sets none.
     */
    static int captureTint(Shader shader, CompositeRenderState state) {
        if (shader.getUniforms().stream().noneMatch(uniform -> uniform.name().equals(TINT_UNIFORM))) {
            return NO_TINT;
        }
        float[] value;
        try {
            value = MinecraftUniform.capture(state.texturingState().setupState()).get(TINT_UNIFORM);
        } catch (RuntimeException e) {
            // The setup reaches the shader through its registered reference, absent before the
            // first resource reload; such a layer simply goes untinted.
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

    /**
     * {@code consumer}, tinted by {@code renderLayer} when it carries a tint.
     */
    public static VertexConsumer tint(RenderLayer renderLayer, VertexConsumer consumer) {
        if (renderLayer instanceof MinecraftRenderLayer layer && layer.tint != NO_TINT) {
            return new MinecraftTintedVertexConsumer(consumer, layer.tint);
        }
        return consumer;
    }

}
