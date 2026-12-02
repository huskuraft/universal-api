package dev.huskuraft.universal.api.platform;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import dev.huskuraft.universal.api.events.impl.EventRegistry;
import dev.huskuraft.universal.api.networking.NetworkChannel;
import dev.huskuraft.universal.api.testing.TestPlugins;

/**
 * Integrations are optional: every way of not having one must read as "absent" so a consumer just
 * skips it, and never as an exception that takes the game down. See {@link Entrance#findPlugin}.
 */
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

    /** The bridge is there but its upstream mod is not: the case of every player without FTB Chunks / Open PAC. */
    @Test
    void pluginWithoutItsUpstreamModIsAbsent() {
        assertTrue(ENTRANCE.findPlugin(TestPlugins.UpstreamMissingPlugin.class).isEmpty());
    }

    /**
     * The first failure leaves the class unusable, and the JVM then throws a different error
     * (NoClassDefFoundError "Could not initialize class") on every later attempt, which must read
     * as absent just the same.
     */
    @Test
    void pluginWithoutItsUpstreamModStaysAbsent() {
        for (var i = 0; i < 3; i++) {
            assertTrue(assertDoesNotThrow(() -> ENTRANCE.findPlugin(TestPlugins.UpstreamMissingPlugin.class)).isEmpty());
        }
    }

    /**
     * Also pins the error path on a thread whose context class loader is neither Fabric's, Quilt's
     * nor (Neo)Forge's, as here: describing that loader in the error used to throw an
     * IllegalStateException, which findPlugin does not catch.
     */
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
