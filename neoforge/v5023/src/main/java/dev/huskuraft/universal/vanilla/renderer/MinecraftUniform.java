package dev.huskuraft.universal.vanilla.renderer;

import dev.huskuraft.universal.api.renderer.Uniform;

/**
 * A named shader uniform that accepts and drops every value.
 *
 * <p>Since 26.1 shader inputs are uniform buffers bound per draw through bind group layouts, so
 * there is no loose program uniform left to poke; the 26.1/26.2 implementation already ignored
 * every {@code set}. 26.3 also moved pipeline compilation off the render thread (renderpearl), so
 * this no longer reaches for the OpenGL program at all and works on the Vulkan backend too.
 */
public record MinecraftUniform(
        String refs
) implements Uniform {

    @Override
    public void set(float x) {
    }

    @Override
    public void set(float x, float y) {
    }

    @Override
    public void set(float x, float y, float z) {
    }

    @Override
    public void set(float x, float y, float z, float w) {
    }

    @Override
    public void set(int x) {
    }

    @Override
    public void set(int x, int y) {
    }

    @Override
    public void set(int x, int y, int z) {
    }

    @Override
    public void set(int x, int y, int z, int w) {
    }

    @Override
    public void set(float[] values) {
    }

}
