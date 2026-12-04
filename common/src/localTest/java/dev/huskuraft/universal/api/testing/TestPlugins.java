package dev.huskuraft.universal.api.testing;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.platform.Plugin;

public final class TestPlugins {

    private TestPlugins() {
    }

    public interface WorkingPlugin extends Plugin {
    }

    public interface UnshippedPlugin extends Plugin {
    }

    // upstream not installed: the first upstream reference fails to link
    public interface UpstreamMissingPlugin extends Plugin {
    }

    // upstream installed but not ready: throws while created
    public interface FailingPlugin extends Plugin {
    }

    // a service entry for a missing class, listed by hand in resources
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
            // what the JVM throws when a bridge touches dev.ftb.* without FTB Chunks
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
