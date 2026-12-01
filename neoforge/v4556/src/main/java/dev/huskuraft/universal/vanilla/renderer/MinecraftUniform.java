package dev.huskuraft.universal.vanilla.renderer;

import java.util.HashMap;
import java.util.Map;

import dev.huskuraft.universal.api.renderer.Uniform;

/**
 * A shader uniform addressed by name.
 *
 * <p>Since 1.21.6 shader inputs live in uniform buffers that Minecraft fills per draw, so a value
 * set here never reaches the GPU. Values are only kept while {@link #capture} runs, which is how
 * {@link MinecraftRenderLayer} reads the tint a layer's texturing state used to set on the shader.
 */
public record MinecraftUniform(
        String refs
) implements Uniform {

    private static final ThreadLocal<Map<String, float[]>> CAPTURE = new ThreadLocal<>();

    /**
     * Runs {@code setup} and returns the last value it set on each uniform.
     */
    static Map<String, float[]> capture(Runnable setup) {
        var values = new HashMap<String, float[]>();
        var previous = CAPTURE.get();
        CAPTURE.set(values);
        try {
            setup.run();
        } finally {
            CAPTURE.set(previous);
        }
        return values;
    }

    private void record(float... values) {
        var values1 = CAPTURE.get();
        if (values1 != null) {
            values1.put(refs, values);
        }
    }

    @Override
    public void set(float x) {
        record(x);
    }

    @Override
    public void set(float x, float y) {
        record(x, y);
    }

    @Override
    public void set(float x, float y, float z) {
        record(x, y, z);
    }

    @Override
    public void set(float x, float y, float z, float w) {
        record(x, y, z, w);
    }

    @Override
    public void set(int x) {
        record(x);
    }

    @Override
    public void set(int x, int y) {
        record(x, y);
    }

    @Override
    public void set(int x, int y, int z) {
        record(x, y, z);
    }

    @Override
    public void set(int x, int y, int z, int w) {
        record(x, y, z, w);
    }

    @Override
    public void set(float[] values) {
        record(values.clone());
    }

}
