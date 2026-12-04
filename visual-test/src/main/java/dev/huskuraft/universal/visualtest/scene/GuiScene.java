package dev.huskuraft.universal.visualtest.scene;

import dev.huskuraft.universal.api.gui.Screen;
import dev.huskuraft.universal.api.platform.Entrance;

// the screen paints its own opaque background, so nothing behind it reaches the picture
public non-sealed interface GuiScene extends Scene {

    Screen createScreen(Entrance entrance, boolean content);

    @Override
    default int settleTicks() {
        return 20;
    }

}
