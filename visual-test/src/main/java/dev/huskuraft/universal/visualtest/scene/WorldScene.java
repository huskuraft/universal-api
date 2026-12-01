package dev.huskuraft.universal.visualtest.scene;

import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.renderer.Renderer;

/**
 * A scene drawn from the world render event, in front of the opaque backdrop the harness puts up
 * so vanilla's sky and terrain never reach the picture.
 *
 * <p>Coordinates are absolute: the template world puts the camera at
 * {@link #CAMERA} looking north (towards -Z), so content sits at negative Z.
 */
public non-sealed interface WorldScene extends Scene {

    /** Player position saved in the template world; the eye is 1.62 above it. */
    double[] CAMERA = {0.5, 100.0, 0.5};

    void render(Renderer renderer, World world);

}
