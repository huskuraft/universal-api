package dev.huskuraft.universal.vanilla.sound;

import java.util.Optional;

import dev.huskuraft.universal.api.sound.Sound;
import dev.huskuraft.universal.api.sound.SoundSet;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.sounds.BlockSoundSet;

public record MinecraftSoundSet(
        BlockSoundSet refs
) implements SoundSet {

    private static Sound toSound(Optional<Holder<SoundEvent>> sound) {
        return sound.map(holder -> (Sound) new MinecraftSound(holder.value())).orElse(null);
    }

    @Override
    public float volume() {
        return refs.volume();
    }

    @Override
    public float pitch() {
        return refs.pitch();
    }

    @Override
    public Sound breakSound() {
        return toSound(refs.breakSound());
    }

    @Override
    public Sound stepSound() {
        return toSound(refs.stepSound());
    }

    @Override
    public Sound placeSound() {
        return toSound(refs.placeSound());
    }

    @Override
    public Sound hitSound() {
        return toSound(refs.hitSound());
    }

    @Override
    public Sound fallSound() {
        return toSound(refs.fallSound());
    }
}
