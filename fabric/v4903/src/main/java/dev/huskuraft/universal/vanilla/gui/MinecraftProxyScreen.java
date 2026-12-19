package dev.huskuraft.universal.vanilla.gui;

import dev.huskuraft.universal.api.gui.Screen;
import dev.huskuraft.universal.vanilla.renderer.MinecraftRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class MinecraftProxyScreen extends net.minecraft.client.gui.screens.Screen {

    private final Screen proxy;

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
    }

    @Override
    protected void rebuildWidgets() {
        proxy.init(width, height);
    }

    @Override
    public void removed() {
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

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        return proxy.onMouseClicked(mouseButtonEvent.x(), mouseButtonEvent.y(), mouseButtonEvent.button());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent mouseButtonEvent) {
        return proxy.onMouseReleased(mouseButtonEvent.x(), mouseButtonEvent.y(), mouseButtonEvent.button());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent mouseButtonEvent, double d, double e) {
        return proxy.onMouseDragged(mouseButtonEvent.x(), mouseButtonEvent.y(), mouseButtonEvent.button(), d, e);
    }

    @Override
    public boolean mouseScrolled(double d, double e, double f, double g) {
        return proxy.onMouseScrolled(d, e, f, g);
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        return proxy.onKeyPressed(keyEvent.key(), keyEvent.scancode(), keyEvent.modifiers());
    }

    @Override
    public boolean keyReleased(KeyEvent keyEvent) {
        return proxy.onKeyReleased(keyEvent.key(), keyEvent.scancode(), keyEvent.modifiers());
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
