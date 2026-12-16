package dev.huskuraft.universal.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.renderpearl.api.commands.RenderPass;

import dev.huskuraft.universal.vanilla.renderer.MinecraftLevelMeshes;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;

// the solid features draw into this pass, as every other API layer submitted to the level does; drawn in the
// translucent pass instead, shader packs took the meshes for translucent geometry or refused block pipelines
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Inject(method = "executeSolid", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;executeSolid(Lcom/mojang/renderpearl/api/commands/RenderPass;)V", shift = At.Shift.AFTER))
    private void onAfterSolidFeatures(ChunkSectionsToRender chunkSectionsToRender, ChunkSectionsToRender.ImprovedFogTextures improvedFogTextures, FeatureRenderDispatcher.PreparedFrame preparedFrame, RenderPass renderPass, boolean renderClouds, CallbackInfo ci) {
        MinecraftLevelMeshes.draw(renderPass);
    }
}
