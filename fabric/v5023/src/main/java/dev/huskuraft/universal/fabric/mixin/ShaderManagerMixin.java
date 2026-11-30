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

/**
 * Hands the API its shaders once per resource reload. Since 26.3 {@code apply} only installs
 * pipelines compiled earlier in {@code reload} and no longer sees the resource manager, so this
 * hooks the head of {@code reload} instead.
 *
 * <p>The pipelines are deliberately not added to {@code RenderPipelines}: nothing draws with these
 * per-shader pipelines (every render layer builds its own, compiled on first use), and 26.3
 * rejects the reload outright when a required pipeline fails its stricter validation.
 */
@Mixin(value = ShaderManager.class, priority = 1100)
public abstract class ShaderManagerMixin {

    @Inject(method = "reload", at = @At(value = "HEAD"))
    public void onRegisterShaders(PreparableReloadListener.SharedState currentReload, Executor taskExecutor, PreparableReloadListener.PreparationBarrier preparationBarrier, Executor reloadExecutor, CallbackInfoReturnable<CompletableFuture<Void>> cir) throws IOException {
        ClientShadersEvents.REGISTER.invoker().onRegisterShader(currentReload.resourceManager(), (shader, callback) -> callback.accept(shader));
    }
}
