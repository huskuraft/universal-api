package dev.huskuraft.universal.visualtest.scene;

// shot without and with its content; the difference is what the report compares
public sealed interface Scene permits WorldScene, GuiScene {

    // stable: the report matches scenes across versions by name
    String name();

    default int settleTicks() {
        return 10;
    }

}
