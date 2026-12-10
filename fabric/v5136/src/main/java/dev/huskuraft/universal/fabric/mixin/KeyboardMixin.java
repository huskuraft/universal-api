package dev.huskuraft.universal.fabric.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.huskuraft.universal.fabric.events.common.KeyboardInputEvents;
import dev.huskuraft.universal.vanilla.input.MinecraftInputConvertor;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    // Since 26.3 the event carries SDL values (scancode, keymod, REPEAT == -1); the API keeps GLFW's.
    @Inject(method = "keyPress(JILnet/minecraft/client/input/KeyEvent;)V", at = @At("RETURN"))
    private void onKeyPress(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (window == minecraft.getWindow().handle()) {
            KeyboardInputEvents.KEY_INPUT.invoker().onKeyInput(
                    MinecraftInputConvertor.fromPlatformKey(event.key()),
                    event.key(),
                    MinecraftInputConvertor.fromPlatformAction(action),
                    MinecraftInputConvertor.fromPlatformModifiers(event.modifiers()));
        }
    }

}
