package dev.huskuraft.universal.vanilla.renderer;

import dev.huskuraft.universal.api.renderer.Uniform;

// from 1.21.6 a uniform set here never reaches the GPU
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
