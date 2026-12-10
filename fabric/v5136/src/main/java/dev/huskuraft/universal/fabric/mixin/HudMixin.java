package dev.huskuraft.universal.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.huskuraft.universal.fabric.events.common.ClientRenderEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;

/**
 * Since 26.1 the HUD lives in {@link Hud} rather than {@code Gui}, and {@code Gui#render} became
 * {@code Gui#extractRenderState(DeltaTracker, boolean, boolean)} which no longer exposes a
 * graphics object. {@code Hud#extractRenderState} is the direct replacement for the old hook;
 * from 26.4 it takes only the graphics, which carries the delta tracker.
 */
@Mixin(Hud.class)
public abstract class HudMixin {

    @Inject(method = "extractRenderState", at = @At(value = "HEAD"))
    private void onRenderGui(GuiGraphicsExtractor guiGraphics, CallbackInfo ci) {
        ClientRenderEvents.GUI.invoker().onRenderGui(guiGraphics, guiGraphics.deltaTracker().getGameTimeDeltaPartialTick(false));
    }

}
