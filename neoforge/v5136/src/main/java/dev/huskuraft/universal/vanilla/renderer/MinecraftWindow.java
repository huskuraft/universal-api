package dev.huskuraft.universal.vanilla.renderer;

import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.system.MemoryStack;

import com.mojang.blaze3d.platform.InputConstants;

import dev.huskuraft.universal.api.renderer.Window;
import dev.huskuraft.universal.vanilla.input.MinecraftInputConvertor;

public record MinecraftWindow(
        com.mojang.blaze3d.platform.Window refs
) implements Window {

    @Override
    public int hashCode() {
        return refs.hashCode();
    }

    @Override
    public int getWidth() {
        return refs.getWidth();
    }

    @Override
    public int getHeight() {
        return refs.getHeight();
    }

    @Override
    public int getGuiScaledWidth() {
        return refs.getGuiScaledWidth();
    }

    @Override
    public int getGuiScaledHeight() {
        return refs.getGuiScaledHeight();
    }

    @Override
    public double getGuiScaledFactor() {
        return refs.getGuiScale();
    }

    @Override
    public boolean isKeyDown(int key) {
        try {
            var scancode = MinecraftInputConvertor.toPlatformKey(key);
            return scancode != InputConstants.UNKNOWN.getValue() && InputConstants.isKeyDown(scancode);
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean isMouseButtonDown(int button) {
        // SDL3 has no per-button query; SDL_GetMouseState returns SDL_BUTTON_MASK(b) == 1 << (b - 1).
        try (var stack = MemoryStack.stackPush()) {
            var buttons = SDLMouse.SDL_GetMouseState(stack.mallocFloat(1), stack.mallocFloat(1));
            return (buttons & (1 << (MinecraftInputConvertor.toPlatformMouseButton(button) - 1))) != 0;
        } catch (Exception e) {
            return false;
        }
    }
}
