package dev.huskuraft.universal.quilt.platform;

import java.nio.file.Path;
import java.util.Optional;

import org.quiltmc.loader.api.ModContainer;

import dev.huskuraft.universal.api.platform.Mod;

record QuiltMod(ModContainer modContainer) implements Mod {

    @Override
    public String getId() {
        return modContainer().metadata().id();
    }

    @Override
    public String getVersionStr() {
        return modContainer().metadata().version().raw();
    }

    @Override
    public String getDescription() {
        return modContainer().metadata().description();
    }

    @Override
    public String getName() {
        return modContainer().metadata().name();
    }

    @Override
    public Optional<Path> getPath() {
        try {
            var sourcePaths = modContainer().getSourcePaths();
            if (sourcePaths.size() != 1 || sourcePaths.get(0).size() != 1) {
                return Optional.empty();
            }
            return Optional.of(sourcePaths.get(0).get(0));
        } catch (LinkageError e) {
            return Optional.empty();
        }
    }
}
