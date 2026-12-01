package dev.huskuraft.universal.vanilla.renderer;

import dev.huskuraft.universal.api.math.Quaternionf;
import dev.huskuraft.universal.api.math.Vector3d;
import dev.huskuraft.universal.api.renderer.Camera;
import dev.huskuraft.universal.vanilla.core.MinecraftConvertor;

public record MinecraftCamera(
        net.minecraft.client.Camera refs
) implements Camera {

    @Override
    public Vector3d position() {
        return MinecraftConvertor.fromPlatformVector3d(refs.getPosition());
    }

    /**
     * The camera orientation as Minecraft had it before 1.21.
     *
     * <p>1.21 builds {@code Camera#rotation} as {@code rotationYXZ(PI - yaw, -pitch, 0)} instead of
     * {@code rotationYXZ(-yaw, pitch, 0)}: the same view turned 180 degrees about its own Y axis.
     * Passed through, anything a consumer turns towards the camera with it (effortless's labels)
     * faces away from it from 1.21 on, and culled text simply disappears. Undoing the turn keeps
     * the API's camera the same on every version.
     */
    @Override
    public Quaternionf rotation() {
        return MinecraftConvertor.fromPlatformQuaternion(new org.joml.Quaternionf(refs.rotation()).rotateY((float) Math.PI));
    }

    @Override
    public float eyeHeight() {
        return refs.getEntity().getEyeHeight();
    }

}
