package dev.huskuraft.universal.vanilla.sound;

import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.BlockState;
import dev.huskuraft.universal.api.core.Direction;
import dev.huskuraft.universal.api.platform.ParticleEngine;
import dev.huskuraft.universal.vanilla.core.MinecraftConvertor;

public record MinecraftParticleEngine(
        net.minecraft.client.multiplayer.ClientLevel refs
) implements ParticleEngine {

    @Override
    public void destroy(BlockPosition blockPosition, BlockState blockState) {
        refs.addDestroyBlockEffect(MinecraftConvertor.toPlatformBlockPosition(blockPosition), blockState.reference());
    }

    @Override
    public void crack(BlockPosition blockPosition, Direction direction) {
        // the crosshair block always has a shape, but a build's may not (effortless #221, #242)
        var level = net.minecraft.client.Minecraft.getInstance().level;
        var position = MinecraftConvertor.toPlatformBlockPosition(blockPosition);
        if (level == null || level.getBlockState(position).getShape(level, position).isEmpty()) {
            return;
        }
        // 26.3 folded the breaking sound into this call; crack() only ever spawned particles.
        refs.addBreakingBlockEffects(MinecraftConvertor.toPlatformBlockPosition(blockPosition), MinecraftConvertor.toPlatformDirection(direction), false);
    }

}
