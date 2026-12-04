package dev.huskuraft.universal.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;

import dev.huskuraft.universal.fabric.events.common.ClientRenderEvents;
import net.minecraft.client.renderer.LevelRenderer;

// Fabric API for 1.21.9 has no WorldRenderEvents: fires where 1.21.10's AFTER_ENTITIES does
// method_62214 is the main pass lambda, unnamed in Mojang's mappings
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Inject(method = "method_62214", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/OutlineBufferSource;endOutlineBatch()V", shift = At.Shift.AFTER))
    private void onAfterEntities(CallbackInfo ci, @Local PoseStack poseStack) {
        ClientRenderEvents.WORLD.invoker().onRenderWorld(poseStack);
    }

}
