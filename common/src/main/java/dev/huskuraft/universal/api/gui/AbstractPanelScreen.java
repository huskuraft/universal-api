package dev.huskuraft.universal.api.gui;

import dev.huskuraft.universal.api.gui.button.Button;
import dev.huskuraft.universal.api.math.MathUtils;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.renderer.Renderer;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.universal.api.texture.TextureFactory;
import dev.huskuraft.universal.api.texture.TextureSprite;

public abstract class AbstractPanelScreen extends AbstractScreen {

    public static final int PANEL_WIDTH_64 = 64 * 4 + 3 * Button.COMPAT_SPACING_V + 2 * Button.PADDINGS;
    public static final int PANEL_WIDTH_60 = 60 * 4 + 3 * Button.COMPAT_SPACING_V + 2 * Button.PADDINGS;
    public static final int PANEL_WIDTH_42 = 42 * 4 + 3 * Button.COMPAT_SPACING_V + 2 * Button.PADDINGS;

    public static final int PANEL_HEIGHT_FULL = 238;
    public static final int PANEL_HEIGHT_3_4 = 180;
    public static final int PANEL_HEIGHT_2_4 = 90;
    public static final int PANEL_HEIGHT_1_4 = 45;

    public static final int PANEL_BUTTON_ROW_HEIGHT_1 = Dimens.Buttons.HEIGHT + Button.COMPAT_SPACING_H + Button.PADDINGS;
    public static final int PANEL_BUTTON_ROW_HEIGHT_2 = Dimens.Buttons.HEIGHT * 2 + Button.COMPAT_SPACING_H * 2 + Button.PADDINGS;
    public static final int PANEL_BUTTON_ROW_HEIGHT_3 = Dimens.Buttons.HEIGHT * 3 + Button.COMPAT_SPACING_H * 3 + Button.PADDINGS;
    public static final int PANEL_BUTTON_ROW_HEIGHT_4 = Dimens.Buttons.HEIGHT * 4 + Button.COMPAT_SPACING_H * 4 + Button.PADDINGS;
    public static final int PANEL_BUTTON_ROW_HEIGHT_5 = Dimens.Buttons.HEIGHT * 5 + Button.COMPAT_SPACING_H * 5 + Button.PADDINGS;
    public static final int PANEL_BUTTON_ROW_HEIGHT_6 = Dimens.Buttons.HEIGHT * 6 + Button.COMPAT_SPACING_H * 6 + Button.PADDINGS;

    public static final int PANEL_BUTTON_ROW_HEIGHT_1N = Dimens.Buttons.HEIGHT + Button.COMPAT_SPACING_H + Button.COMPAT_SPACING_H;
    public static final int PANEL_BUTTON_ROW_HEIGHT_2N = Dimens.Buttons.HEIGHT * 2 + Button.COMPAT_SPACING_H * 2 + Button.COMPAT_SPACING_H;
    public static final int PANEL_BUTTON_ROW_HEIGHT_3N = Dimens.Buttons.HEIGHT * 3 + Button.COMPAT_SPACING_H * 3 + Button.COMPAT_SPACING_H;
    public static final int PANEL_BUTTON_ROW_HEIGHT_4N = Dimens.Buttons.HEIGHT * 4 + Button.COMPAT_SPACING_H * 4 + Button.COMPAT_SPACING_H;
    public static final int PANEL_BUTTON_ROW_HEIGHT_5N = Dimens.Buttons.HEIGHT * 5 + Button.COMPAT_SPACING_H * 5 + Button.COMPAT_SPACING_H;
    public static final int PANEL_BUTTON_ROW_HEIGHT_6N = Dimens.Buttons.HEIGHT * 6 + Button.COMPAT_SPACING_H * 6 + Button.COMPAT_SPACING_H;

    public static final int PADDINGS_H = 6;
    public static final int PADDINGS_V = 6;
    public static final int INNER_PADDINGS_H = Button.COMPAT_SPACING_H;
    public static final int INNER_PADDINGS_V = Button.COMPAT_SPACING_V;
    public static final int PANEL_TITLE_HEIGHT_1 = 18;
    public static final int PANEL_TITLE_HEIGHT_2 = 24;

    public static final TextureSprite DEMO_BACKGROUND_SPRITE = TextureFactory.getInstance().getDemoBackgroundTextureSprite();
    public static final int MAX_ANIMATION_TICKS = 4;
    protected float animationTicks = 0;
    private float resizeTicks = MAX_ANIMATION_TICKS;
    private float resizeFromWidth;
    private float resizeFromHeight;
    private int lastWidth = UNSPECIFIC_SIZE;
    private int lastHeight = UNSPECIFIC_SIZE;
    private boolean detached = false;
    private boolean detachedAll = false;

    public static final int TITLE_COLOR = 0x00404040;

    protected AbstractPanelScreen(Entrance entrance, Text title, int width, int height) {
        super(entrance, 0, 0, width, height, title);
    }

    protected AbstractPanelScreen(Entrance entrance, Text title) {
        this(entrance, title, UNSPECIFIC_SIZE, UNSPECIFIC_SIZE);
    }

    protected AbstractPanelScreen(Entrance entrance) {
        this(entrance, Text.empty(), UNSPECIFIC_SIZE, UNSPECIFIC_SIZE);
    }

    @Override
    public void onAnimateTick(float partialTick) {
        this.animationTicks = Math.min(Math.max(animationTicks + (detached ? -1 : 1) * partialTick, 0), MAX_ANIMATION_TICKS);
        this.resizeTicks = Math.min(resizeTicks + partialTick, MAX_ANIMATION_TICKS);
        if (detached && animationTicks == 0) {
            if (detachedAll) {
                super.detachAll();
            } else {
                super.detach();
            }
        }
    }

    @Override
    public int getX() {
        return getScreenWidth() / 2 - getWidth() / 2;
    }

    @Override
    public int getY() {
        return getScreenHeight() / 2 - getHeight() / 2;
    }

    private float getAnimationFactor() {
        var fac = 1f - Math.min(animationTicks, MAX_ANIMATION_TICKS) / MAX_ANIMATION_TICKS;
        if (detached) {
            return 1 - MathUtils.lerp((1 - fac) * (1 - fac), 1f, 0f);
        }
        return 1 - MathUtils.lerp(fac * fac, 0f, 1f);
    }

    private float getResizeFactor() {
        var fac = 1f - resizeTicks / MAX_ANIMATION_TICKS;
        return 1 - fac * fac;
    }

    private void updateResizeAnimation() {
        if (lastWidth != UNSPECIFIC_SIZE && (lastWidth != getWidth() || lastHeight != getHeight())) {
            this.resizeFromWidth = MathUtils.lerp(getResizeFactor(), resizeFromWidth, lastWidth);
            this.resizeFromHeight = MathUtils.lerp(getResizeFactor(), resizeFromHeight, lastHeight);
            this.resizeTicks = 0;
        }
        this.lastWidth = getWidth();
        this.lastHeight = getHeight();
    }

    // small children follow the nearest panel edge, wide or tall ones stretch with it
    private void renderResizingChildren(Renderer renderer, int mouseX, int mouseY, float deltaTick, float deltaWidth, float deltaHeight) {
        var panelCenterX = getX() + getWidth() / 2f;
        var panelCenterY = getY() + getHeight() / 2f;
        for (var child : children()) {
            var centerX = child.getX() + child.getWidth() / 2f;
            var centerY = child.getY() + child.getHeight() / 2f;
            var offsetX = Math.abs(centerX - panelCenterX) < 2 ? 0 : (centerX < panelCenterX ? -deltaWidth : deltaWidth) / 2;
            var offsetY = Math.abs(centerY - panelCenterY) < 2 ? 0 : (centerY < panelCenterY ? -deltaHeight : deltaHeight) / 2;
            var scaleX = 1f;
            var scaleY = 1f;
            if (child.getWidth() > getWidth() / 2) {
                offsetX = 0;
                scaleX = (child.getWidth() + deltaWidth) / child.getWidth();
            }
            if (child.getHeight() > getHeight() / 2) {
                offsetY = 0;
                scaleY = (child.getHeight() + deltaHeight) / child.getHeight();
            }
            renderer.pushPose();
            renderer.translate(centerX + offsetX, centerY + offsetY, 0);
            renderer.scale(scaleX, scaleY, 1f);
            renderer.translate(-centerX, -centerY, 0);
            child.render(renderer, mouseX, mouseY, deltaTick);
            renderer.popPose();
        }
    }

    @Override
    public void init(int width, int height) {
        super.init(width, height);
        if (detached) {
            if (detachedAll) {
                super.detachAll();
            } else {
                super.detach();
            }
        }
    }

    @Override
    public void detach() {
        this.detached = true;
    }

    public void detachAll() {
        this.detached = true;
        this.detachedAll = true;
    }

    @Override
    public boolean isPauseGame() {
        return false;
    }

    @Override
    public void renderWidget(Renderer renderer, int mouseX, int mouseY, float deltaTick) {
        updateResizeAnimation();
        var panelWidth = Math.round(MathUtils.lerp(getResizeFactor(), resizeFromWidth, getWidth()));
        var panelHeight = Math.round(MathUtils.lerp(getResizeFactor(), resizeFromHeight, getHeight()));
        renderer.pushPose();
        renderer.translate(getX() + getWidth() / 2f, getY() + getHeight() / 2f, 0);
        renderer.scale(MathUtils.lerp(getAnimationFactor(), 0.92, 1));
        renderer.translate(-getX() - getWidth() / 2f, -getY() - getHeight() / 2f, 0);
        renderer.setRsShaderColor(1.0F, 1.0F, 1.0F, getAnimationFactor());
        renderer.renderSprite(DEMO_BACKGROUND_SPRITE, getLeft() + (getWidth() - panelWidth) / 2, getTop() + (getHeight() - panelHeight) / 2, panelWidth, panelHeight);
        renderer.setRsShaderColor(1.0F, 1.0F, 1.0F, getAnimationFactor() * getResizeFactor());
        if (getResizeFactor() < 1) {
            renderResizingChildren(renderer, mouseX, mouseY, deltaTick, panelWidth - getWidth(), panelHeight - getHeight());
        } else {
            super.renderWidget(renderer, mouseX, mouseY, deltaTick);
        }
        renderer.setRsShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        renderer.popPose();
    }

}
