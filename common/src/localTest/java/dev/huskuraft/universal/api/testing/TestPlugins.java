package dev.huskuraft.universal.api.testing;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.platform.Plugin;

/**
 * Plugin services covering each way an integration can be missing at runtime. Each one stands in
 * for an integration bridge under plugins/, which the loader resolves the same way.
 */
public final class TestPlugins {

    private TestPlugins() {
    }

    /** Shipped, and its upstream mod is installed. */
    public interface WorkingPlugin extends Plugin {
    }

    /** No bridge on the classpath at all: nobody shipped it. */
    public interface UnshippedPlugin extends Plugin {
    }

    /** A bridge whose upstream mod is not installed, so its first upstream reference fails to link. */
    public interface UpstreamMissingPlugin extends Plugin {
    }

    /** A bridge whose upstream mod is installed but not ready, so the bridge throws while it is created. */
    public interface FailingPlugin extends Plugin {
    }

    /** A service entry naming a class that is not there, e.g. a stale jar. Listed by hand in resources. */
    public interface UnlistedClassPlugin extends Plugin {
    }

    private abstract static class Base implements Plugin {

        @Override
        public String getId() {
            return getClass().getSimpleName();
        }

        @Override
        public void init() {
        }
    }

    @AutoService(WorkingPlugin.class)
    public static final class WorkingPluginImpl extends Base implements WorkingPlugin {
    }

    @AutoService(UpstreamMissingPlugin.class)
    public static final class UpstreamMissingPluginImpl extends Base implements UpstreamMissingPlugin {

        static {
            // What the JVM throws when a bridge's static initializer touches dev.ftb.* without FTB Chunks.
            if (Boolean.TRUE) {
                throw new NoClassDefFoundError("dev/ftb/mods/ftbchunks/api/FTBChunksAPI");
            }
        }
    }

    @AutoService(FailingPlugin.class)
    public static final class FailingPluginImpl extends Base implements FailingPlugin {

        public FailingPluginImpl() {
            throw new IllegalStateException("upstream API not initialised");
        }
    }

}
