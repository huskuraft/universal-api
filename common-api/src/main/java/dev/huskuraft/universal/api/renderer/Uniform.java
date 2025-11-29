package dev.huskuraft.universal.api.renderer;

import dev.huskuraft.universal.api.math.Vector3f;
import dev.huskuraft.universal.api.math.Vector4f;
import dev.huskuraft.universal.api.platform.PlatformReference;

public interface Uniform extends PlatformReference {

    void set(float x);

    void set(float x, float y);

    void set(float x, float y, float z);

    void set(float x, float y, float z, float w);

    void set(int x);

    void set(int x, int y);

    void set(int x, int y, int z);

    void set(int x, int y, int z, int w);

    void set(float[] values);

    default void set(Vector3f vector) {
        set(vector.x(), vector.y(), vector.z());
    }

    default void set(Vector4f vector) {
        set(vector.x(), vector.y(), vector.z(), vector.w());
    }

}
