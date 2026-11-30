package dev.huskuraft.universal.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.huskuraft.universal.fabric.events.common.ClientRenderEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;

/**
 * Since 26.1 the HUD lives in {@link Hud} rather than {@code Gui}, and {@code Gui#render} became
 * {@code Gui#extractRenderState(DeltaTracker, boolean, boolean)} which no longer exposes a
 * graphics object. {@code Hud#extractRenderState} keeps the original
 * {@code (graphics, deltaTracker)} shape, so it is the direct replacement for the old hook.
 */
@Mixin(Hud.class)
public abstract class HudMixin {

    @Inject(method = "extractRenderState", at = @At(value = "HEAD"))
    private void onRenderGui(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        ClientRenderEvents.GUI.invoker().onRenderGui(guiGraphics, deltaTracker.getGameTimeDeltaPartialTick(false));
    }

}
