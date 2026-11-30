package dev.huskuraft.universal.vanilla.input;

import org.lwjgl.sdl.SDLScancode;

import com.mojang.blaze3d.platform.InputConstants;

import dev.huskuraft.universal.api.input.InputKey;
import dev.huskuraft.universal.api.input.KeyCodes;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;

/**
 * Translates between the GLFW input codes the API speaks and the SDL3 codes Minecraft uses.
 *
 * <p>Minecraft 26.3 replaced GLFW with SDL3. Every key value it hands out or accepts is now an
 * SDL scancode ({@code InputConstants.KEY_A == 4}), mouse buttons are 1-based and ordered
 * left/middle/right, modifiers are {@code SDL_KMOD_*} bits and a repeated key is action
 * {@code -1}. The API, its GUI widgets and every consumer still use GLFW values
 * ({@link KeyCodes}, {@link InputKey}, {@code button == 0} for a left click), so all input has to
 * cross this class on the way in and out.
 *
 * <p>Keys are matched by physical position, which is what both GLFW key tokens and SDL scancodes
 * describe. Client-only: it touches {@link InputConstants}, which a dedicated server lacks.
 */
public final class MinecraftInputConvertor {

    // org.lwjgl.glfw.GLFW is not on the 26.3 classpath, so its values are spelled out here.
    private static final int GLFW_MOD_SHIFT = 0x0001;
    private static final int GLFW_MOD_CONTROL = 0x0002;
    private static final int GLFW_MOD_ALT = 0x0004;
    private static final int GLFW_MOD_SUPER = 0x0008;
    private static final int GLFW_MOD_CAPS_LOCK = 0x0010;
    private static final int GLFW_MOD_NUM_LOCK = 0x0020;

    private static final int GLFW_MOUSE_BUTTON_LEFT = 0;
    private static final int GLFW_MOUSE_BUTTON_RIGHT = 1;
    private static final int GLFW_MOUSE_BUTTON_MIDDLE = 2;

    private static final int SDL_BUTTON_LEFT = InputConstants.MOUSE_BUTTON_LEFT;
    private static final int SDL_BUTTON_MIDDLE = InputConstants.MOUSE_BUTTON_MIDDLE;
    private static final int SDL_BUTTON_RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;

    private static final Int2IntMap GLFW_TO_SCANCODE = new Int2IntOpenHashMap();
    private static final Int2IntMap SCANCODE_TO_GLFW = new Int2IntOpenHashMap();

    static {
        GLFW_TO_SCANCODE.defaultReturnValue(SDLScancode.SDL_SCANCODE_UNKNOWN);
        SCANCODE_TO_GLFW.defaultReturnValue(KeyCodes.KEY_UNKNOWN.value());

        map(KeyCodes.KEY_UNKNOWN, SDLScancode.SDL_SCANCODE_UNKNOWN);

        map(KeyCodes.KEY_SPACE, SDLScancode.SDL_SCANCODE_SPACE);
        map(KeyCodes.KEY_APOSTROPHE, SDLScancode.SDL_SCANCODE_APOSTROPHE);
        map(KeyCodes.KEY_COMMA, SDLScancode.SDL_SCANCODE_COMMA);
        map(KeyCodes.KEY_MINUS, SDLScancode.SDL_SCANCODE_MINUS);
        map(KeyCodes.KEY_PERIOD, SDLScancode.SDL_SCANCODE_PERIOD);
        map(KeyCodes.KEY_SLASH, SDLScancode.SDL_SCANCODE_SLASH);
        map(KeyCodes.KEY_0, SDLScancode.SDL_SCANCODE_0);
        map(KeyCodes.KEY_1, SDLScancode.SDL_SCANCODE_1);
        map(KeyCodes.KEY_2, SDLScancode.SDL_SCANCODE_2);
        map(KeyCodes.KEY_3, SDLScancode.SDL_SCANCODE_3);
        map(KeyCodes.KEY_4, SDLScancode.SDL_SCANCODE_4);
        map(KeyCodes.KEY_5, SDLScancode.SDL_SCANCODE_5);
        map(KeyCodes.KEY_6, SDLScancode.SDL_SCANCODE_6);
        map(KeyCodes.KEY_7, SDLScancode.SDL_SCANCODE_7);
        map(KeyCodes.KEY_8, SDLScancode.SDL_SCANCODE_8);
        map(KeyCodes.KEY_9, SDLScancode.SDL_SCANCODE_9);
        map(KeyCodes.KEY_SEMICOLON, SDLScancode.SDL_SCANCODE_SEMICOLON);
        map(KeyCodes.KEY_EQUAL, SDLScancode.SDL_SCANCODE_EQUALS);
        map(KeyCodes.KEY_A, SDLScancode.SDL_SCANCODE_A);
        map(KeyCodes.KEY_B, SDLScancode.SDL_SCANCODE_B);
        map(KeyCodes.KEY_C, SDLScancode.SDL_SCANCODE_C);
        map(KeyCodes.KEY_D, SDLScancode.SDL_SCANCODE_D);
        map(KeyCodes.KEY_E, SDLScancode.SDL_SCANCODE_E);
        map(KeyCodes.KEY_F, SDLScancode.SDL_SCANCODE_F);
        map(KeyCodes.KEY_G, SDLScancode.SDL_SCANCODE_G);
        map(KeyCodes.KEY_H, SDLScancode.SDL_SCANCODE_H);
        map(KeyCodes.KEY_I, SDLScancode.SDL_SCANCODE_I);
        map(KeyCodes.KEY_J, SDLScancode.SDL_SCANCODE_J);
        map(KeyCodes.KEY_K, SDLScancode.SDL_SCANCODE_K);
        map(KeyCodes.KEY_L, SDLScancode.SDL_SCANCODE_L);
        map(KeyCodes.KEY_M, SDLScancode.SDL_SCANCODE_M);
        map(KeyCodes.KEY_N, SDLScancode.SDL_SCANCODE_N);
        map(KeyCodes.KEY_O, SDLScancode.SDL_SCANCODE_O);
        map(KeyCodes.KEY_P, SDLScancode.SDL_SCANCODE_P);
        map(KeyCodes.KEY_Q, SDLScancode.SDL_SCANCODE_Q);
        map(KeyCodes.KEY_R, SDLScancode.SDL_SCANCODE_R);
        map(KeyCodes.KEY_S, SDLScancode.SDL_SCANCODE_S);
        map(KeyCodes.KEY_T, SDLScancode.SDL_SCANCODE_T);
        map(KeyCodes.KEY_U, SDLScancode.SDL_SCANCODE_U);
        map(KeyCodes.KEY_V, SDLScancode.SDL_SCANCODE_V);
        map(KeyCodes.KEY_W, SDLScancode.SDL_SCANCODE_W);
        map(KeyCodes.KEY_X, SDLScancode.SDL_SCANCODE_X);
        map(KeyCodes.KEY_Y, SDLScancode.SDL_SCANCODE_Y);
        map(KeyCodes.KEY_Z, SDLScancode.SDL_SCANCODE_Z);
        map(KeyCodes.KEY_LEFT_BRACKET, SDLScancode.SDL_SCANCODE_LEFTBRACKET);
        map(KeyCodes.KEY_BACKSLASH, SDLScancode.SDL_SCANCODE_BACKSLASH);
        map(KeyCodes.KEY_RIGHT_BRACKET, SDLScancode.SDL_SCANCODE_RIGHTBRACKET);
        map(KeyCodes.KEY_GRAVE_ACCENT, SDLScancode.SDL_SCANCODE_GRAVE);
        // Same pairing Minecraft uses for key.keyboard.world.1 / world.2.
        map(KeyCodes.KEY_WORLD_1, SDLScancode.SDL_SCANCODE_NONUSBACKSLASH);
        map(KeyCodes.KEY_WORLD_2, SDLScancode.SDL_SCANCODE_NONUSHASH);

        map(KeyCodes.KEY_ESCAPE, SDLScancode.SDL_SCANCODE_ESCAPE);
        map(KeyCodes.KEY_ENTER, SDLScancode.SDL_SCANCODE_RETURN);
        map(KeyCodes.KEY_TAB, SDLScancode.SDL_SCANCODE_TAB);
        map(KeyCodes.KEY_BACKSPACE, SDLScancode.SDL_SCANCODE_BACKSPACE);
        map(KeyCodes.KEY_INSERT, SDLScancode.SDL_SCANCODE_INSERT);
        map(KeyCodes.KEY_DELETE, SDLScancode.SDL_SCANCODE_DELETE);
        map(KeyCodes.KEY_RIGHT, SDLScancode.SDL_SCANCODE_RIGHT);
        map(KeyCodes.KEY_LEFT, SDLScancode.SDL_SCANCODE_LEFT);
        map(KeyCodes.KEY_DOWN, SDLScancode.SDL_SCANCODE_DOWN);
        map(KeyCodes.KEY_UP, SDLScancode.SDL_SCANCODE_UP);
        map(KeyCodes.KEY_PAGE_UP, SDLScancode.SDL_SCANCODE_PAGEUP);
        map(KeyCodes.KEY_PAGE_DOWN, SDLScancode.SDL_SCANCODE_PAGEDOWN);
        map(KeyCodes.KEY_HOME, SDLScancode.SDL_SCANCODE_HOME);
        map(KeyCodes.KEY_END, SDLScancode.SDL_SCANCODE_END);
        map(KeyCodes.KEY_CAPS_LOCK, SDLScancode.SDL_SCANCODE_CAPSLOCK);
        map(KeyCodes.KEY_SCROLL_LOCK, SDLScancode.SDL_SCANCODE_SCROLLLOCK);
        map(KeyCodes.KEY_NUM_LOCK, SDLScancode.SDL_SCANCODE_NUMLOCKCLEAR);
        map(KeyCodes.KEY_PRINT_SCREEN, SDLScancode.SDL_SCANCODE_PRINTSCREEN);
        map(KeyCodes.KEY_PAUSE, SDLScancode.SDL_SCANCODE_PAUSE);
        map(KeyCodes.KEY_F1, SDLScancode.SDL_SCANCODE_F1);
        map(KeyCodes.KEY_F2, SDLScancode.SDL_SCANCODE_F2);
        map(KeyCodes.KEY_F3, SDLScancode.SDL_SCANCODE_F3);
        map(KeyCodes.KEY_F4, SDLScancode.SDL_SCANCODE_F4);
        map(KeyCodes.KEY_F5, SDLScancode.SDL_SCANCODE_F5);
        map(KeyCodes.KEY_F6, SDLScancode.SDL_SCANCODE_F6);
        map(KeyCodes.KEY_F7, SDLScancode.SDL_SCANCODE_F7);
        map(KeyCodes.KEY_F8, SDLScancode.SDL_SCANCODE_F8);
        map(KeyCodes.KEY_F9, SDLScancode.SDL_SCANCODE_F9);
        map(KeyCodes.KEY_F10, SDLScancode.SDL_SCANCODE_F10);
        map(KeyCodes.KEY_F11, SDLScancode.SDL_SCANCODE_F11);
        map(KeyCodes.KEY_F12, SDLScancode.SDL_SCANCODE_F12);
        map(KeyCodes.KEY_F13, SDLScancode.SDL_SCANCODE_F13);
        map(KeyCodes.KEY_F14, SDLScancode.SDL_SCANCODE_F14);
        map(KeyCodes.KEY_F15, SDLScancode.SDL_SCANCODE_F15);
        map(KeyCodes.KEY_F16, SDLScancode.SDL_SCANCODE_F16);
        map(KeyCodes.KEY_F17, SDLScancode.SDL_SCANCODE_F17);
        map(KeyCodes.KEY_F18, SDLScancode.SDL_SCANCODE_F18);
        map(KeyCodes.KEY_F19, SDLScancode.SDL_SCANCODE_F19);
        map(KeyCodes.KEY_F20, SDLScancode.SDL_SCANCODE_F20);
        map(KeyCodes.KEY_F21, SDLScancode.SDL_SCANCODE_F21);
        map(KeyCodes.KEY_F22, SDLScancode.SDL_SCANCODE_F22);
        map(KeyCodes.KEY_F23, SDLScancode.SDL_SCANCODE_F23);
        map(KeyCodes.KEY_F24, SDLScancode.SDL_SCANCODE_F24);
        // KEY_F25 has no SDL scancode and falls through to SDL_SCANCODE_UNKNOWN.
        map(KeyCodes.KEY_KP_0, SDLScancode.SDL_SCANCODE_KP_0);
        map(KeyCodes.KEY_KP_1, SDLScancode.SDL_SCANCODE_KP_1);
        map(KeyCodes.KEY_KP_2, SDLScancode.SDL_SCANCODE_KP_2);
        map(KeyCodes.KEY_KP_3, SDLScancode.SDL_SCANCODE_KP_3);
        map(KeyCodes.KEY_KP_4, SDLScancode.SDL_SCANCODE_KP_4);
        map(KeyCodes.KEY_KP_5, SDLScancode.SDL_SCANCODE_KP_5);
        map(KeyCodes.KEY_KP_6, SDLScancode.SDL_SCANCODE_KP_6);
        map(KeyCodes.KEY_KP_7, SDLScancode.SDL_SCANCODE_KP_7);
        map(KeyCodes.KEY_KP_8, SDLScancode.SDL_SCANCODE_KP_8);
        map(KeyCodes.KEY_KP_9, SDLScancode.SDL_SCANCODE_KP_9);
        map(KeyCodes.KEY_KP_DECIMAL, SDLScancode.SDL_SCANCODE_KP_PERIOD);
        map(KeyCodes.KEY_KP_DIVIDE, SDLScancode.SDL_SCANCODE_KP_DIVIDE);
        map(KeyCodes.KEY_KP_MULTIPLY, SDLScancode.SDL_SCANCODE_KP_MULTIPLY);
        map(KeyCodes.KEY_KP_SUBTRACT, SDLScancode.SDL_SCANCODE_KP_MINUS);
        map(KeyCodes.KEY_KP_ADD, SDLScancode.SDL_SCANCODE_KP_PLUS);
        map(KeyCodes.KEY_KP_ENTER, SDLScancode.SDL_SCANCODE_KP_ENTER);
        map(KeyCodes.KEY_KP_EQUAL, SDLScancode.SDL_SCANCODE_KP_EQUALS);
        map(KeyCodes.KEY_LEFT_SHIFT, SDLScancode.SDL_SCANCODE_LSHIFT);
        map(KeyCodes.KEY_LEFT_CONTROL, SDLScancode.SDL_SCANCODE_LCTRL);
        map(KeyCodes.KEY_LEFT_ALT, SDLScancode.SDL_SCANCODE_LALT);
        map(KeyCodes.KEY_LEFT_SUPER, SDLScancode.SDL_SCANCODE_LGUI);
        map(KeyCodes.KEY_RIGHT_SHIFT, SDLScancode.SDL_SCANCODE_RSHIFT);
        map(KeyCodes.KEY_RIGHT_CONTROL, SDLScancode.SDL_SCANCODE_RCTRL);
        map(KeyCodes.KEY_RIGHT_ALT, SDLScancode.SDL_SCANCODE_RALT);
        map(KeyCodes.KEY_RIGHT_SUPER, SDLScancode.SDL_SCANCODE_RGUI);
        // The context-menu key: GLFW calls it MENU, SDL calls it APPLICATION.
        map(KeyCodes.KEY_MENU, SDLScancode.SDL_SCANCODE_APPLICATION);

        // Scancodes with no GLFW key of their own that still mean the same physical key.
        SCANCODE_TO_GLFW.putIfAbsent(SDLScancode.SDL_SCANCODE_KP_DECIMAL, KeyCodes.KEY_KP_DECIMAL.value());
        SCANCODE_TO_GLFW.putIfAbsent(SDLScancode.SDL_SCANCODE_MENU, KeyCodes.KEY_MENU.value());
    }

    private static void map(KeyCodes key, int scancode) {
        GLFW_TO_SCANCODE.put(key.value(), scancode);
        SCANCODE_TO_GLFW.putIfAbsent(scancode, key.value());
    }

    private MinecraftInputConvertor() {
    }

    /** GLFW key token to SDL scancode, {@code SDL_SCANCODE_UNKNOWN} if SDL has no such key. */
    public static int toPlatformKey(int key) {
        return GLFW_TO_SCANCODE.get(key);
    }

    /** SDL scancode to GLFW key token, {@code GLFW_KEY_UNKNOWN} if GLFW has no such key. */
    public static int fromPlatformKey(int scancode) {
        return SCANCODE_TO_GLFW.get(scancode);
    }

    /** 0-based GLFW button (left, right, middle, 4, 5...) to 1-based SDL button (left, middle, right, X1, X2...). */
    public static int toPlatformMouseButton(int button) {
        return switch (button) {
            case GLFW_MOUSE_BUTTON_LEFT -> SDL_BUTTON_LEFT;
            case GLFW_MOUSE_BUTTON_RIGHT -> SDL_BUTTON_RIGHT;
            case GLFW_MOUSE_BUTTON_MIDDLE -> SDL_BUTTON_MIDDLE;
            default -> button + 1;
        };
    }

    public static int fromPlatformMouseButton(int button) {
        return switch (button) {
            case SDL_BUTTON_LEFT -> GLFW_MOUSE_BUTTON_LEFT;
            case SDL_BUTTON_RIGHT -> GLFW_MOUSE_BUTTON_RIGHT;
            case SDL_BUTTON_MIDDLE -> GLFW_MOUSE_BUTTON_MIDDLE;
            default -> button - 1;
        };
    }

    /** Key value of a Minecraft key in GLFW terms, whichever device it belongs to. */
    public static int fromPlatformKey(InputConstants.Key key) {
        return switch (key.getType()) {
            case KEYBOARD -> fromPlatformKey(key.getValue());
            case MOUSE -> fromPlatformMouseButton(key.getValue());
        };
    }

    /** {@code SDL_KMOD_*} bits to {@code GLFW_MOD_*} bits; SDL tracks left and right separately. */
    public static int fromPlatformModifiers(int modifiers) {
        var result = 0;
        if ((modifiers & InputConstants.MOD_SHIFT) != 0) result |= GLFW_MOD_SHIFT;
        if ((modifiers & InputConstants.MOD_CONTROL) != 0) result |= GLFW_MOD_CONTROL;
        if ((modifiers & InputConstants.MOD_ALT) != 0) result |= GLFW_MOD_ALT;
        if ((modifiers & InputConstants.MOD_SUPER) != 0) result |= GLFW_MOD_SUPER;
        if ((modifiers & InputConstants.MOD_CAPS_LOCK) != 0) result |= GLFW_MOD_CAPS_LOCK;
        if ((modifiers & InputConstants.MOD_NUM_LOCK) != 0) result |= GLFW_MOD_NUM_LOCK;
        return result;
    }

    /** Minecraft's key action to GLFW's: only REPEAT differs ({@code -1} versus {@code 2}). */
    public static int fromPlatformAction(int action) {
        return switch (action) {
            case InputConstants.PRESS -> InputKey.Type.PRESS.value;
            case InputConstants.REPEAT -> InputKey.Type.REPEAT.value;
            default -> InputKey.Type.RELEASE.value;
        };
    }

}
