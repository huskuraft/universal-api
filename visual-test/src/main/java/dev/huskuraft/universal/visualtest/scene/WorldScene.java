package dev.huskuraft.universal.visualtest.scene;

import java.util.List;

import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.renderer.Renderer;

// coordinates are absolute: the camera looks north from CAMERA, so content sits at negative z
public non-sealed interface WorldScene extends Scene {

    // the eye is 1.62 above it
    double[] CAMERA = {0.5, 100.0, 0.5};

    void render(Renderer renderer, World world);

    // commands run before the scene is shot and after, for blocks it needs in the world, like terrain in front of it
    default List<String> setupCommands() {
        return List.of();
    }

    default List<String> cleanupCommands() {
        return List.of();
    }

}
