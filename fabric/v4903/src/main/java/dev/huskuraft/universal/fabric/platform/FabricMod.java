package dev.huskuraft.universal.fabric.platform;

import java.nio.file.Path;
import java.util.Optional;

import dev.huskuraft.universal.api.platform.Mod;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;

record FabricMod(ModContainer modContainer) implements Mod {

    @Override
    public String getId() {
        return modContainer().getMetadata().getId();
    }

    @Override
    public String getVersionStr() {
        return modContainer().getMetadata().getVersion().getFriendlyString();
    }

    @Override
    public String getDescription() {
        return modContainer().getMetadata().getDescription();
    }

    @Override
    public String getName() {
        return modContainer().getMetadata().getName();
    }

    @Override
    public Optional<Path> getPath() {
        try {
            var origin = modContainer().getOrigin();
            if (origin.getKind() != ModOrigin.Kind.PATH || origin.getPaths().size() != 1) {
                return Optional.empty();
            }
            return Optional.of(origin.getPaths().get(0));
        } catch (LinkageError e) {
            // loaders before 0.14 have no origin
            return Optional.empty();
        }
    }
}
