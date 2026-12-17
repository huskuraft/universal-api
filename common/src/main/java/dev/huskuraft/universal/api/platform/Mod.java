package dev.huskuraft.universal.api.platform;

import java.nio.file.Path;
import java.util.Optional;

public interface Mod {

    static Mod create(String id, String version, String description, String name) {
        return new Mod() {

            @Override
            public String getId() {
                return id;
            }

            @Override
            public String getVersionStr() {
                return version;
            }

            @Override
            public String getDescription() {
                return description;
            }

            @Override
            public String getName() {
                return name;
            }
        };
    }

    String getId();

    String getVersionStr();

    String getDescription();

    String getName();

    // its jar, or a folder in a dev run; empty when the loader cannot tell
    default Optional<Path> getPath() {
        return Optional.empty();
    }

}
