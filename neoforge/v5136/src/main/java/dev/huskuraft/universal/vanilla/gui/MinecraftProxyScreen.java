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

    // SDL3 sends text only while text input is on, which vanilla ties to EditBox focus
    // never on for the screen's lifetime: on macOS starting it shows one black frame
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
    public void extractRenderState(GuiGraphicsExtractor minecraftRenderer) {
        var renderer = new MinecraftRenderer(minecraftRenderer);
        proxy.render(renderer, minecraftRenderer.mouseX(), minecraftRenderer.mouseY(), minecraftRenderer.partialTicks());
        proxy.renderOverlay(renderer, minecraftRenderer.mouseX(), minecraftRenderer.mouseY(), minecraftRenderer.partialTicks());
        // focus the screen's own code moved
        updateTextInput();
    }

    // vanilla draws its blurred menu background outside extractRenderState; the proxied screen draws its own
    @Override
    protected void extractBlurredBackground(GuiGraphicsExtractor minecraftRenderer) {
    }

    @Override
    protected void extractMenuBackground(GuiGraphicsExtractor minecraftRenderer) {
    }

    @Override
    public boolean isPauseScreen() {
        return proxy.isPauseGame();
    }

    @Override
    public void mouseMoved(double d, double e) {
        proxy.onMouseMoved(d, e);
    }

    // SDL values since 26.3; the proxied screen expects GLFW ones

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

    // KeyEvent#key() is the SDL scancode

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

}
