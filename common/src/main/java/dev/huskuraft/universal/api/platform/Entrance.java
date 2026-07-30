package dev.huskuraft.universal.api.platform;

import dev.huskuraft.universal.api.events.impl.EventRegistry;
import dev.huskuraft.universal.api.networking.NetworkChannel;

import java.util.Optional;
import java.util.ServiceConfigurationError;

public interface Entrance {

    int PROTOCOL_VERSION = 0;

    static Entrance getInstance() {
        return PlatformLoader.getSingleton();
    }

    String getId();

    EventRegistry getEventRegistry();

    NetworkChannel<?> getChannel();

    ServerManager getServerManager();

    default Server getServer() {
        return getServerManager().getRunningServer();
    }

    /**
     * Integrations are optional, so every way of not having one has to read as an empty result: no
     * service entry at all (nobody shipped the bridge), a bridge whose upstream mod is missing
     * ({@link LinkageError}), and a bridge that cannot be instantiated
     * ({@link ServiceConfigurationError}).
     */
    default <T extends Plugin> Optional<T> findPlugin(Class<T> pluginClass) {
        try {
            return PlatformLoader.findSingleton(pluginClass);
        } catch (LinkageError | ServiceConfigurationError e) {
            return Optional.empty();
        }
    }

}

