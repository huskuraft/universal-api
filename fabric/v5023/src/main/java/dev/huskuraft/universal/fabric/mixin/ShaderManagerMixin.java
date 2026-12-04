package dev.huskuraft.universal.fabric.mixin;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.huskuraft.universal.fabric.events.common.ClientShadersEvents;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.server.packs.resources.PreparableReloadListener;

// 26.3's apply no longer sees the resource manager, so this hooks the head of reload
// nothing draws with these pipelines, and 26.3 rejects a reload when one fails validation
@Mixin(value = ShaderManager.class, priority = 1100)
public abstract class ShaderManagerMixin {

    @Inject(method = "reload", at = @At(value = "HEAD"))
    public void onRegisterShaders(PreparableReloadListener.SharedState currentReload, Executor taskExecutor, PreparableReloadListener.PreparationBarrier preparationBarrier, Executor reloadExecutor, CallbackInfoReturnable<CompletableFuture<Void>> cir) throws IOException {
        ClientShadersEvents.REGISTER.invoker().onRegisterShader(currentReload.resourceManager(), (shader, callback) -> callback.accept(shader));
    }
}
