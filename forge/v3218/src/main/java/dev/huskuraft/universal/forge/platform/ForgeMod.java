package dev.huskuraft.universal.forge.platform;

import java.nio.file.Path;
import java.util.Optional;

import dev.huskuraft.universal.api.platform.Mod;
import net.minecraftforge.fml.loading.moddiscovery.ModInfo;

record ForgeMod(ModInfo modInfo) implements Mod {

    @Override
    public String getId() {
        return modInfo().getModId();
    }

    @Override
    public String getVersionStr() {
        return modInfo().getVersion().toString();
    }

    @Override
    public String getDescription() {
        return modInfo().getDescription();
    }

    @Override
    public String getName() {
        return modInfo().getDisplayName();
    }

    @Override
    public Optional<Path> getPath() {
        return Optional.of(modInfo().getOwningFile().getFile().getFilePath());
    }
}
