package dev.huskuraft.universal.vanilla.renderer;

import java.util.HashMap;
import java.util.Map;

import dev.huskuraft.universal.api.renderer.Uniform;

// from 1.21.6 a uniform set here never reaches the GPU; values are only kept while capture runs
public record MinecraftUniform(
        String refs
) implements Uniform {

    private static final ThreadLocal<Map<String, float[]>> CAPTURE = new ThreadLocal<>();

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
        var captured = CAPTURE.get();
        if (captured != null) {
            captured.put(refs, values);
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
