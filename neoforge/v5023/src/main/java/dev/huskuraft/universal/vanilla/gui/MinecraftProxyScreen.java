package dev.huskuraft.universal.vanilla.gui;

import dev.huskuraft.universal.api.gui.ContainerWidget;
import dev.huskuraft.universal.api.gui.Screen;
import dev.huskuraft.universal.api.gui.Widget;
import dev.huskuraft.universal.api.gui.input.EditBox;
import dev.huskuraft.universal.vanilla.input.MinecraftInputConvertor;
import dev.huskuraft.universal.vanilla.renderer.MinecraftRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class MinecraftProxyScreen extends net.minecraft.client.gui.screens.Screen {

    private final Screen proxy;
    private boolean textInput;

    public MinecraftProxyScreen(Screen screen) {
        super(screen.getScreenTitle().reference());
        this.proxy = screen;
    }

    public Screen getProxy() {
        return proxy;
    }

    @Override
    public void tick() {
        proxy.onTick();
    }

    @Override
    protected void init() {
        proxy.init(width, height);
        updateTextInput();
    }

    @Override
    protected void rebuildWidgets() {
        proxy.init(width, height);
        updateTextInput();
    }

    /**
     * SDL3 only emits text events while text input is started, and Minecraft starts it when one
     * of its own EditBoxes gains focus. The proxied widgets are invisible to Minecraft, so follow
     * their focus the same way: on while an API EditBox can take input, off otherwise.
     *
     * <p>Never simply on for the screen's lifetime. On macOS, starting text input attaches a text
     * view to the window's GL view, and that presents one black frame, so every screen flashed
     * black when it opened.
     */
    private void updateTextInput() {
        Widget focused = proxy;
        while (focused instanceof ContainerWidget container && container.getFocused() != null) {
            focused = container.getFocused();
        }
        var wanted = focused instanceof EditBox editBox && editBox.canConsumeInput();
        if (wanted != textInput) {
            textInput = wanted;
            if (wanted) {
                minecraft.textInputManager().startTextInput(this);
            } else {
                minecraft.textInputManager().stopTextInput(this);
            }
        }
    }

    @Override
    public void removed() {
        textInput = false;
        minecraft.textInputManager().stopTextInput(this);
        proxy.onDestroy();
    }

    @Override
    public void onClose() {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor minecraftRenderer, int i, int j, float f) {
        var renderer = new MinecraftRenderer(minecraftRenderer);
        proxy.render(renderer, i, j, f);
        proxy.renderOverlay(renderer, i, j, f);
        // Catches focus that the screen's own code moved, outside any input event.
        updateTextInput();
    }

    @Override
    public boolean isPauseScreen() {
        return proxy.isPauseGame();
    }

    @Override
    public void mouseMoved(double d, double e) {
        proxy.onMouseMoved(d, e);
    }

    // Buttons and keys arrive as SDL values since 26.3; the proxied screen expects GLFW ones.

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        var result = proxy.onMouseClicked(mouseButtonEvent.x(), mouseButtonEvent.y(), MinecraftInputConvertor.fromPlatformMouseButton(mouseButtonEvent.button()));
        updateTextInput();
        return result;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent mouseButtonEvent) {
        return proxy.onMouseReleased(mouseButtonEvent.x(), mouseButtonEvent.y(), MinecraftInputConvertor.fromPlatformMouseButton(mouseButtonEvent.button()));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent mouseButtonEvent, double d, double e) {
        return proxy.onMouseDragged(mouseButtonEvent.x(), mouseButtonEvent.y(), MinecraftInputConvertor.fromPlatformMouseButton(mouseButtonEvent.button()), d, e);
    }

    @Override
    public boolean mouseScrolled(double d, double e, double f, double g) {
        return proxy.onMouseScrolled(d, e, f, g);
    }

    // KeyEvent#key() is the SDL scancode; it doubles as the platform scancode argument.

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        var result = proxy.onKeyPressed(MinecraftInputConvertor.fromPlatformKey(keyEvent.key()), keyEvent.key(), MinecraftInputConvertor.fromPlatformModifiers(keyEvent.modifiers()));
        updateTextInput();
        return result;
    }

    @Override
    public boolean keyReleased(KeyEvent keyEvent) {
        return proxy.onKeyReleased(MinecraftInputConvertor.fromPlatformKey(keyEvent.key()), keyEvent.key(), MinecraftInputConvertor.fromPlatformModifiers(keyEvent.modifiers()));
    }

    @Override
    public boolean charTyped(CharacterEvent characterEvent) {
        // CharacterEvent no longer carries modifiers since 26.1.
        return proxy.onCharTyped((char) characterEvent.codepoint(), 0);
    }

    //    @Override
    @Deprecated
    public boolean changeFocus(boolean bl) {
        return proxy.onFocusMove(bl);
    }

    @Override
    public boolean isMouseOver(double d, double e) {
        return proxy.isMouseOver(d, e);
    }

    @Override
    public Component getTitle() {
        return proxy.getScreenTitle().reference();
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof MinecraftProxyScreen keyBinding && proxy.equals(keyBinding.proxy);
    }

    @Override
    public int hashCode() {
        return proxy.hashCode();
    }
}
