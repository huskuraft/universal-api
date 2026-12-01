package dev.huskuraft.universal.fabric.events.common;

import com.mojang.blaze3d.vertex.PoseStack;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.gui.GuiGraphics;

public class ClientRenderEvents {

    public static final Event<RenderGui> GUI = EventFactory.createArrayBacked(RenderGui.class, callbacks -> (guiGraphics, deltaTick) -> {
        for (RenderGui callback : callbacks) {
            callback.onRenderGui(guiGraphics, deltaTick);
        }
    });

    /**
     * Fabric API for 1.21.9 ships no {@code WorldRenderEvents}, so this stands in for
     * {@code WorldRenderEvents.AFTER_ENTITIES}; see {@code LevelRendererMixin}.
     */
    public static final Event<RenderWorld> WORLD = EventFactory.createArrayBacked(RenderWorld.class, callbacks -> poseStack -> {
        for (RenderWorld callback : callbacks) {
            callback.onRenderWorld(poseStack);
        }
    });

    @FunctionalInterface
    public interface RenderGui {
        void onRenderGui(GuiGraphics guiGraphics, float deltaTick);
    }

    @FunctionalInterface
    public interface RenderWorld {
        void onRenderWorld(PoseStack poseStack);
    }

}
