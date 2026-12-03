package dev.huskuraft.universal.vanilla.platform;

import java.util.List;
import java.util.stream.Collectors;

import dev.huskuraft.universal.api.core.Interaction;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.PlayerInfo;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.gui.Screen;
import dev.huskuraft.universal.api.gui.Typeface;
import dev.huskuraft.universal.api.platform.Client;
import dev.huskuraft.universal.api.platform.Options;
import dev.huskuraft.universal.api.platform.ParticleEngine;
import dev.huskuraft.universal.api.renderer.Camera;
import dev.huskuraft.universal.api.renderer.Window;
import dev.huskuraft.universal.api.sound.SoundManager;
import dev.huskuraft.universal.vanilla.core.MinecraftConvertor;
import dev.huskuraft.universal.vanilla.core.MinecraftPlayer;
import dev.huskuraft.universal.vanilla.core.MinecraftPlayerInfo;
import dev.huskuraft.universal.vanilla.core.MinecraftWorld;
import dev.huskuraft.universal.vanilla.gui.MinecraftProxyScreen;
import dev.huskuraft.universal.vanilla.gui.MinecraftScreen;
import dev.huskuraft.universal.vanilla.gui.MinecraftTypeface;
import dev.huskuraft.universal.vanilla.renderer.MinecraftCamera;
import dev.huskuraft.universal.vanilla.renderer.MinecraftWindow;
import dev.huskuraft.universal.vanilla.sound.MinecraftParticleEngine;
import dev.huskuraft.universal.vanilla.sound.MinecraftSoundManager;
import net.minecraft.client.Minecraft;

public record MinecraftClient(
        Minecraft refs
) implements Client {

    @Override
    public Window getWindow() {
        return new MinecraftWindow(refs.getWindow());
    }

    @Override
    public Camera getCamera() {
        return new MinecraftCamera(refs.gameRenderer.getMainCamera());
    }

    @Override
    public Screen getPanel() {
        if (refs.screen == null) {
            return null;
        }
        if (refs.screen instanceof MinecraftProxyScreen proxyScreen) {
            return proxyScreen.getProxy();
        }
        return new MinecraftScreen(refs.screen);
    }

    @Override
    public void setPanel(Screen screen) {
        if (screen == null) {
            refs.setScreen(null);
            return;
        }
        if (screen instanceof MinecraftScreen minecraftScreen) {
            refs.setScreen(minecraftScreen.refs());
            return;
        }
        refs.setScreen(new MinecraftProxyScreen(screen));

    }

    @Override
    public Player getPlayer() {
        return MinecraftPlayer.ofNullable(refs.player);
    }

    @Override
    public List<PlayerInfo> getOnlinePlayers() {
        if (refs.getConnection() == null) return List.of();
        return refs.getConnection().getOnlinePlayers().stream().map(MinecraftPlayerInfo::new).collect(Collectors.toList());
    }

    @Override
    public Typeface getTypeface() {
        return new MinecraftTypeface(refs.font);
    }

    @Override
    public World getWorld() {
        return MinecraftWorld.ofNullable(refs.level);
    }

    @Override
    public boolean isLoaded() {
        return getWorld() != null;
    }

    @Override
    public Interaction getLastInteraction() {
        return MinecraftConvertor.fromPlatformInteraction(refs.hitResult);
    }

    @Override
    public String getClipboard() {
        return refs.keyboardHandler.getClipboard();
    }

    @Override
    public void setClipboard(String content) {
        refs.keyboardHandler.setClipboard(content);
    }

    @Override
    public SoundManager getSoundManager() {
        return new MinecraftSoundManager(refs.getSoundManager());
    }

    /*
     * This module also serves 1.19 and 1.19.1. chatSigned/commandSigned are 1.19's chat/command
     * (String, Component), renamed in 1.19.1: Fabric's intermediary names (method_44096/44098) and
     * the command's SRG id (m_234148_) carried over, so those calls link on every version. Only the
     * chat's SRG id changed (m_234125_ in 1.19, m_240287_ after), so Forge on 1.19 falls back.
     */

    @Override
    public void sendChat(String chat) {
        if (refs.player == null) {
            return;
        }
        try {
            refs.player.chatSigned(chat, null);
        } catch (NoSuchMethodError e) {
            sendChat119(chat);
        }
    }

    /** 1.19's chat(String), by its SRG name in production Forge, else its Mojang name in dev. */
    private void sendChat119(String chat) {
        for (var name : List.of("m_108739_", "chat")) {
            java.lang.reflect.Method method;
            try {
                method = refs.player.getClass().getMethod(name, String.class);
            } catch (NoSuchMethodException e) {
                continue;
            }
            try {
                method.invoke(refs.player, chat);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Cannot send chat", e);
            }
            return;
        }
    }

    @Override
    public void sendCommand(String command) {
        if (refs.player == null) {
            return;
        }
        refs.player.commandSigned(command, null);
    }

    @Override
    public void execute(Runnable runnable) {
        refs.execute(runnable);
    }

    @Override
    public Options getOptions() {
        return new MinecraftOptions(refs.options);
    }

    @Override
    public ParticleEngine getParticleEngine() {
        return new MinecraftParticleEngine(refs.particleEngine);
    }

    @Override
    public boolean isLocalServer() {
        return refs.isLocalServer();
    }

    @Override
    public boolean hasSinglePlayerServer() {
        return refs.hasSingleplayerServer();
    }
}
