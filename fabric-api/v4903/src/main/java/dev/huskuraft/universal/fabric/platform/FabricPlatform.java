package dev.huskuraft.universal.fabric.platform;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import com.google.auto.service.AutoService;

import dev.huskuraft.universal.api.platform.Environment;
import dev.huskuraft.universal.api.platform.LoaderType;
import dev.huskuraft.universal.api.platform.Mod;
import dev.huskuraft.universal.api.platform.Platform;
import net.fabricmc.loader.api.FabricLoader;

@AutoService(Platform.class)
public class FabricPlatform implements Platform {

    @Override
    public LoaderType getLoaderType() {
        return LoaderType.FABRIC;
    }

    @Override
    public String getLoaderVersion() {
        return getModVersion("fabricloader");
    }

    @Override
    public String getGameVersion() {
        return getModVersion("minecraft");
    }

    private static String getModVersion(String modId) {
        return FabricLoader.getInstance()
                .getModContainer(modId)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
    }

    @Override
    public List<Mod> getRunningMods() {
        return FabricLoader.getInstance().getAllMods().stream().map(FabricMod::new).collect(Collectors.toList());
    }

    @Override
    public Path getGameDir() {
        return FabricLoader.getInstance().getGameDir();
    }

    @Override
    public Environment getEnvironment() {
        return switch (FabricLoader.getInstance().getEnvironmentType()) {
            case CLIENT -> Environment.CLIENT;
            case SERVER -> Environment.SERVER;
        };
    }

    @Override
    public boolean isDevelopment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

}
