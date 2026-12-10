package dev.huskuraft.universal.vanilla.input;

import com.mojang.blaze3d.platform.InputConstants;

import dev.huskuraft.universal.api.input.Key;

public record MinecraftKey(
        InputConstants.Key refs
) implements Key {

    @Override
    public String getName() {
        return refs.getName();
    }

    @Override
    public int getValue() {
        // The API keeps GLFW key codes; Minecraft stores SDL scancodes since 26.3.
        return MinecraftInputConvertor.fromPlatformKey(refs);
    }
}
