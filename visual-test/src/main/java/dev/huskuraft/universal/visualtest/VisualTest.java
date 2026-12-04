package dev.huskuraft.universal.visualtest;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.events.impl.EventRegistry;
import dev.huskuraft.universal.api.networking.NetworkChannel;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.platform.PlatformLoader;
import dev.huskuraft.universal.api.platform.ServerManager;

@AutoService(Entrance.class)
public final class VisualTest implements Entrance {

    public static final String ID = "universal_visual_test";

    private final EventRegistry eventRegistry = PlatformLoader.getSingleton(EventRegistry.class);

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public EventRegistry getEventRegistry() {
        return eventRegistry;
    }

    @Override
    public NetworkChannel<?> getChannel() {
        return null;
    }

    @Override
    public ServerManager getServerManager() {
        return () -> null;
    }

}
