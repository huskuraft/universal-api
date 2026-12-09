package dev.huskuraft.universal.vanilla.renderer;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;

// level rendering only collects submits, so meshes are prepared then and drawn after the translucent features
public final class MinecraftLevelMeshes {

    private static final List<MinecraftMesh.Prepared> QUEUE = new ArrayList<>();
    private static boolean drawing;

    private MinecraftLevelMeshes() {
    }

    // a queue left over from the last frame means the hook never came, so meshes go back to replaying
    public static void beginFrame() {
        if (!QUEUE.isEmpty()) {
            drawing = false;
            QUEUE.clear();
        }
    }

    static boolean queue(MinecraftMesh mesh, Matrix4f pose) {
        if (!drawing) {
            return false;
        }
        var prepared = mesh.prepare(pose);
        if (prepared != null) {
            QUEUE.add(prepared);
        }
        return true;
    }

    public static void draw() {
        drawing = true;
        for (var prepared : QUEUE) {
            prepared.draw();
        }
        QUEUE.clear();
    }

}
