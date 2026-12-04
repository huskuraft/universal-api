package dev.huskuraft.universal.visualtest.hooks;

import java.io.File;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.contents.TranslatableContents;

// 26.2+, where the screen, overlay and HUD moved onto Minecraft#gui
public final class VisualTestHooks {

    // confirmations on the way into a world that only ever lead into it
    private static final java.util.Set<String> PROCEED_PROMPTS = java.util.Set.of("upgradeWorld.done", "selectWorld.warning.lowDiskSpace.title", "selectWorld.backupQuestion.experimental");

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
        return minecraft().gui.overlay() != null;
    }

    public static @Nullable String screenName() {
        var screen = minecraft().gui.screen();
        return screen == null ? null : screen.getClass().getName();
    }

    public static void openWorld(String name, Runnable onCancel) {
        minecraft().createWorldOpenFlows().openWorld(name, onCancel);
    }

    // "load without backup": only the run's own copy of the template is involved
    public static boolean answerPrompt() {
        // 26.1+ follows the file upgrade with "World upgraded, join now?".
        if (minecraft().gui.screen() instanceof ConfirmScreen confirm
                && confirm.getTitle().getContents() instanceof TranslatableContents title
                && PROCEED_PROMPTS.contains(title.getKey())) {
            try {
                for (var field : ConfirmScreen.class.getDeclaredFields()) {
                    if (field.getType() == BooleanConsumer.class) {
                        field.setAccessible(true);
                        ((BooleanConsumer) field.get(confirm)).accept(true);
                        return true;
                    }
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Cannot answer " + title.getKey(), e);
            }
        }
        if (!(minecraft().gui.screen() instanceof BackupConfirmScreen prompt)) {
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
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
    }

    public static void releaseMouse() {
        minecraft().mouseHandler.releaseMouse();
    }

    public static void setHudHidden(boolean hidden) {
        if (minecraft().gui.hud.isHidden() != hidden) {
            minecraft().gui.hud.toggle();
        }
    }

    public static void screenshot(File workDir, String fileName, Consumer<String> done) {
        Screenshot.grab(workDir, fileName, minecraft().gameRenderer.mainRenderTarget(), 1, message -> done.accept(message.getString()));
    }

    public static void quit() {
        minecraft().stop();
    }

}
