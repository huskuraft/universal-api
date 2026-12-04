package dev.huskuraft.universal.api.gui.button;

import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.renderer.Renderer;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.universal.api.texture.TextureFactory;

public class Checkbox extends Button {

    private static final int CHECKBOX_SIZE = 11;

    private boolean isChecked;

    public Checkbox(Entrance entrance, int x, int y, String name, boolean isChecked) {
        super(entrance, x, y, 0, 0, Text.text(name), b -> {
        });
        this.isChecked = isChecked;
    }

    @Override
    public int getWidth() {
        return getTypeface().measureWidth(getMessage()) + 2 + getCheckboxSize();
    }

    @Override
    public int getHeight() {
        return getCheckboxSize();
    }

    public int getCheckboxSize() {
        return CHECKBOX_SIZE;
    }

    // not super.renderWidget: a button would draw the label a second time
    @Override
    public void renderWidget(Renderer renderer, int mouseX, int mouseY, float deltaTick) {
        var box = getCheckboxSize();
        renderer.renderSprite(TextureFactory.getInstance().getButtonTextureSprite(isActive(), isHoveredOrFocused()), getX(), getY(), box, box);
        if (this.isChecked) {
            renderer.renderTextFromCenter(getTypeface(), "x", getX() + box / 2 + 1, getY() + 1, 0xffe0e0e0, true);
        }
        renderer.renderTextFromStart(getTypeface(), getMessage(), getX() + box + 2, getY() + 2, isActive() ? 0xffe0e0e0 : 0xffa0a0a0, true);
    }

    @Override
    public void onPress() {
        this.isChecked = !this.isChecked;
    }

    public boolean isChecked() {
        return this.isChecked;
    }

    public void setIsChecked(boolean isChecked) {
        this.isChecked = isChecked;
    }
}
