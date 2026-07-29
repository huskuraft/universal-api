package dev.huskuraft.universal.vanilla.renderer;

import dev.huskuraft.universal.api.renderer.Uniform;

public record MinecraftUniform(
        com.mojang.blaze3d.opengl.Uniform refs
) implements Uniform {

    @Override
    public void set(float x) {
//        refs.set(x);
    }

    @Override
    public void set(float x, float y) {
//        refs.set(x, y);
    }

    @Override
    public void set(float x, float y, float z) {
//        refs.set(x, y, z);
    }

    @Override
    public void set(float x, float y, float z, float w) {
//        refs.set(x, y, z, w);
    }

    @Override
    public void set(int x) {
//        refs.set(x);
    }

    @Override
    public void set(int x, int y) {
//        refs.set(x, y);
    }

    @Override
    public void set(int x, int y, int z) {
//        refs.set(x, y, z);
    }

    @Override
    public void set(int x, int y, int z, int w) {
//        refs.set(x, y, z, w);
    }

    @Override
    public void set(float[] values) {
//        refs.set(values);
    }

}
