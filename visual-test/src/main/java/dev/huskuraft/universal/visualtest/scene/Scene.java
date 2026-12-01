package dev.huskuraft.universal.visualtest.scene;

/**
 * One picture the harness takes on every version. Each scene is shot twice, without its content
 * ({@code off}) and with it ({@code on}): the difference is what the API drew, which is what the
 * report compares across versions.
 */
public sealed interface Scene permits WorldScene, GuiScene {

    /** File-name safe, and stable: the report matches scenes across versions by name. */
    String name();

    /** Client ticks to wait after switching the scene on or off before the screenshot. */
    default int settleTicks() {
        return 10;
    }

}
