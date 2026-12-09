package dev.huskuraft.universal.vanilla.renderer;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;

import com.mojang.renderpearl.api.commands.RenderPass;

// level rendering only collects submits, so meshes are prepared then and drawn into the frame's translucent pass
public final class MinecraftLevelMeshes {

    private static final List<MinecraftMesh.Prepared> QUEUE = new ArrayList<>();
    private static boolean drawing;

    private MinecraftLevelMeshes() {
    }

    // a queue left over from the last frame means its pass never came (improved transparency), so meshes go back to replaying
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

    public static void draw(RenderPass renderPass) {
        drawing = true;
        for (var prepared : QUEUE) {
            prepared.draw(renderPass);
        }
        QUEUE.clear();
    }

}
