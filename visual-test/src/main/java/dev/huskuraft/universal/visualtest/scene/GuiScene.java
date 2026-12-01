package dev.huskuraft.universal.visualtest.scene;

import dev.huskuraft.universal.api.gui.Screen;
import dev.huskuraft.universal.api.platform.Entrance;

/**
 * A scene shown as a screen. The screen paints its own opaque background first, so whatever is
 * behind it (the world, vanilla's blur) never reaches the picture; {@code content} false shows
 * only that background.
 */
public non-sealed interface GuiScene extends Scene {

    Screen createScreen(Entrance entrance, boolean content);

    @Override
    default int settleTicks() {
        return 20;
    }

}
