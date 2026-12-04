package dev.huskuraft.universal.visualtest.hooks;

import java.io.File;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.BackupConfirmScreen;

// 1.18-1.18.2
public final class VisualTestHooks {

    private VisualTestHooks() {
    }

    private static Minecraft minecraft() {
        return Minecraft.getInstance();
    }

    public static @Nullable dev.huskuraft.universal.api.platform.Server server() {
        var server = minecraft().getSingleplayerServer();
        return server == null ? null : new dev.huskuraft.universal.vanilla.core.MinecraftServer(server);
    }

    public static boolean isLoading() {
        return minecraft().getOverlay() != null;
    }

    public static @Nullable String screenName() {
        var screen = minecraft().screen;
        return screen == null ? null : screen.getClass().getName();
    }

    public static void openWorld(String name, Runnable onCancel) {
        minecraft().loadLevel(name);
    }

    // "load without backup": only the run's own copy of the template is involved
    public static boolean answerPrompt() {
        if (!(minecraft().screen instanceof BackupConfirmScreen prompt)) {
            return false;
        }
        try {
            for (var field : BackupConfirmScreen.class.getDeclaredFields()) {
                if (field.getType() == BackupConfirmScreen.Listener.class) {
                    field.setAccessible(true);
                    ((BackupConfirmScreen.Listener) field.get(prompt)).proceed(false, false);
                    return true;
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot answer the backup prompt", e);
        }
        return false;
    }

    public static void createWorld(String name) {
        throw new UnsupportedOperationException("The template world is only created on 1.17.1, which every later version can open");
    }

    public static void runCommand(String command) {
        var server = minecraft().getSingleplayerServer();
        server.execute(() -> server.getCommands().performCommand(server.createCommandSourceStack(), command));
    }

    public static void releaseMouse() {
        minecraft().mouseHandler.releaseMouse();
    }

    public static void setHudHidden(boolean hidden) {
        minecraft().options.hideGui = hidden;
    }

    public static void screenshot(File workDir, String fileName, Consumer<String> done) {
        Screenshot.grab(workDir, fileName, minecraft().getMainRenderTarget(), message -> done.accept(message.getString()));
    }

    public static void quit() {
        minecraft().stop();
    }

}
