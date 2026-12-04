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

    // the pre-1.21 orientation: 1.21 turned rotation 180 degrees about its own Y axis,
    // so anything turned towards the camera faced away and culled text vanished
    @Override
    public Quaternionf rotation() {
        return MinecraftConvertor.fromPlatformQuaternion(new org.joml.Quaternionf(refs.rotation()).rotateY((float) Math.PI));
    }

    @Override
    public float eyeHeight() {
        return refs.getEntity().getEyeHeight();
    }

}
