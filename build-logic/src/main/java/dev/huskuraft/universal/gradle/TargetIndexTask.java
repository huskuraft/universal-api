package dev.huskuraft.universal.gradle;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

import com.google.gson.GsonBuilder;

// common-api:<version>:targets@json, the loader jars and bridges the universal gradle plugin expands a mod's targets into
@UntrackedTask(because = "Reads the gradle.properties of every loader module and plugin bridge")
public abstract class TargetIndexTask extends DefaultTask {

    @Internal
    public abstract DirectoryProperty getRoot();

    // the included loader modules, as fabric/v3955
    @Internal
    public abstract ListProperty<String> getModules();

    @OutputFile
    public abstract RegularFileProperty getOutput();

    // a bridge is published under the minecraft_version of each loader module in its minecraft_version_list
    public static List<String> getBridgeClassifiers(File bridge, Collection<File> modules) {
        var served = getVersions(bridge);
        return modules.stream().sorted().map(module -> getProperty(module, "minecraft_version")).filter(served::contains).toList();
    }

    @TaskAction
    public void generate() throws IOException {
        var loaders = new TreeMap<String, Object>();
        for (var loader : List.of("fabric", "quilt", "forge", "neoforge")) {
            var targets = getModules(loader).stream().map(module -> Map.of("minecraft", getProperty(module, "minecraft_version"), "versions", getVersions(module))).toList();
            if (!targets.isEmpty()) {
                loaders.put(loader, Map.of("artifact", loader + "-api", "targets", targets));
            }
        }

        var integrations = new TreeMap<String, Object>();
        for (var integration : getDirectories(new File(getRoot().get().getAsFile(), "plugins"))) {
            var bridges = new TreeMap<String, Object>();
            for (var loader : getDirectories(integration)) {
                var classifiers = getDirectories(loader).stream().flatMap(bridge -> getBridgeClassifiers(bridge, getModules(loader.getName())).stream()).toList();
                if (!classifiers.isEmpty()) {
                    bridges.put(loader.getName(), Map.of("artifact", integration.getName() + "-" + loader.getName() + "-api", "minecraft", classifiers));
                }
            }
            // Quilt runs the Fabric bridges, as it runs the Fabric loader jars
            if (bridges.containsKey("fabric")) {
                bridges.put("quilt", bridges.get("fabric"));
            }
            if (!bridges.isEmpty()) {
                integrations.put(integration.getName(), Map.of("artifact", integration.getName() + "-plugin-api", "bridges", bridges));
            }
        }

        var index = Map.of("formatVersion", 1, "loaders", loaders, "integrations", integrations);
        var output = getOutput().get().getAsFile().toPath();
        Files.createDirectories(output.getParent());
        Files.writeString(output, new GsonBuilder().setPrettyPrinting().create().toJson(new TreeMap<>(index)) + "\n");
    }

    private List<File> getModules(String loader) {
        return getModules().get().stream().filter(module -> module.startsWith(loader + "/")).map(module -> getRoot().file(module).get().getAsFile()).sorted().toList();
    }

    private static List<File> getDirectories(File dir) {
        var dirs = dir.listFiles(File::isDirectory);
        return dirs == null ? List.of() : Arrays.stream(dirs).sorted().toList();
    }

    private static List<String> getVersions(File module) {
        return Arrays.stream(getProperty(module, "minecraft_version_list").split(",")).map(String::trim).toList();
    }

    // empty for folders without gradle.properties (build/, src/), so they serve nothing
    private static String getProperty(File module, String key) {
        var file = new File(module, "gradle.properties");
        var properties = new Properties();
        if (file.isFile()) {
            try (Reader reader = Files.newBufferedReader(file.toPath())) {
                properties.load(reader);
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read " + file, e);
            }
        }
        return properties.getProperty(key, "").trim();
    }
}
