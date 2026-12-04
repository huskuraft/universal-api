package dev.huskuraft.universal.gradle.check;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.zip.ZipFile;

// the stubs throw on every call, so a shipped one would break the real mod
public abstract class PluginJarCheckTask extends StaticCheckTask {

    private static final List<String> FORBIDDEN = List.of("dev/ftb/", "xaero/");

    @Override
    protected void check() throws IOException {
        var plugins = new File(root(), "plugins");
        var count = 0;
        try (var files = Files.walk(plugins.toPath())) {
            for (var path : files.filter(p -> p.toString().endsWith(".jar") && p.getParent().endsWith("build/libs") && !p.toString().endsWith("-sources.jar")).sorted().toList()) {
                count++;
                try (var zip = new ZipFile(path.toFile())) {
                    var leaked = zip.stream().map(entry -> entry.getName())
                            .filter(name -> name.endsWith(".class") && FORBIDDEN.stream().anyMatch(name::startsWith))
                            .toList();
                    if (!leaked.isEmpty()) {
                        problem(relative(path.toFile()) + " ships " + leaked.size() + " stub class(es), e.g. " + leaked.get(0));
                    }
                }
            }
        }
        if (count == 0) {
            problem("no plugin jars found under plugins/**/build/libs; build them first");
        } else {
            note(count + " plugin jar(s) checked");
        }
    }

}
