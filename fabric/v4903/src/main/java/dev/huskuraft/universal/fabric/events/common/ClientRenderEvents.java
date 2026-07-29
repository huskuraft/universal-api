package dev.huskuraft.universal.fabric.events.common;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ClientRenderEvents {

    public static final Event<RenderGui> GUI = EventFactory.createArrayBacked(RenderGui.class, callbacks -> (guiGraphics, deltaTick) -> {
        for (RenderGui callback : callbacks) {
            callback.onRenderGui(guiGraphics, deltaTick);
        }
    });

    @FunctionalInterface
    public interface RenderGui {
        void onRenderGui(GuiGraphicsExtractor guiGraphics, float deltaTick);
    }

}

