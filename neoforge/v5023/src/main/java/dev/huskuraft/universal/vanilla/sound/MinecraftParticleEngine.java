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
        // 26.3 folded the breaking sound into this call; crack() only ever spawned particles.
        refs.addBreakingBlockEffects(MinecraftConvertor.toPlatformBlockPosition(blockPosition), MinecraftConvertor.toPlatformDirection(direction), false);
    }

}
