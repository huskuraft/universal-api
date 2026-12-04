package dev.huskuraft.universal.api.platform;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import dev.huskuraft.universal.api.events.impl.EventRegistry;
import dev.huskuraft.universal.api.networking.NetworkChannel;
import dev.huskuraft.universal.api.testing.TestPlugins;

class FindPluginTest {

    private static final Entrance ENTRANCE = new Entrance() {
        @Override
        public String getId() {
            return "test";
        }

        @Override
        public EventRegistry getEventRegistry() {
            return null;
        }

        @Override
        public NetworkChannel<?> getChannel() {
            return null;
        }

        @Override
        public ServerManager getServerManager() {
            return null;
        }
    };

    @Test
    void shippedPluginIsFoundAndShared() {
        var plugin = ENTRANCE.findPlugin(TestPlugins.WorkingPlugin.class);
        assertTrue(plugin.isPresent());
        assertEquals("WorkingPluginImpl", plugin.get().getId());
        assertSame(plugin.get(), ENTRANCE.findPlugin(TestPlugins.WorkingPlugin.class).get(), "one instance per plugin");
    }

    @Test
    void unshippedPluginIsAbsent() {
        assertTrue(ENTRANCE.findPlugin(TestPlugins.UnshippedPlugin.class).isEmpty());
    }

    @Test
    void pluginWithoutItsUpstreamModIsAbsent() {
        assertTrue(ENTRANCE.findPlugin(TestPlugins.UpstreamMissingPlugin.class).isEmpty());
    }

    // later attempts throw NoClassDefFoundError instead
    @Test
    void pluginWithoutItsUpstreamModStaysAbsent() {
        for (var i = 0; i < 3; i++) {
            assertTrue(assertDoesNotThrow(() -> ENTRANCE.findPlugin(TestPlugins.UpstreamMissingPlugin.class)).isEmpty());
        }
    }

    // a context class loader of no known loader used to throw here
    @Test
    void pluginThatFailsToStartIsAbsent() {
        assertTrue(ENTRANCE.findPlugin(TestPlugins.FailingPlugin.class).isEmpty());
        assertTrue(ENTRANCE.findPlugin(TestPlugins.FailingPlugin.class).isEmpty());
    }

    @Test
    void serviceEntryForAMissingClassIsAbsent() {
        assertTrue(ENTRANCE.findPlugin(TestPlugins.UnlistedClassPlugin.class).isEmpty());
    }

}
