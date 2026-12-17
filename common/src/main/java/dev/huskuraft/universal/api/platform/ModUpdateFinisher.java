package dev.huskuraft.universal.api.platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

// runs as a process of its own from a copy of this class alone, so it uses nothing but the JDK
public final class ModUpdateFinisher {

    private static final int ATTEMPTS = 60;
    private static final long ATTEMPT_DELAY_MILLIS = 500;

    private ModUpdateFinisher() {
    }

    static void start(Path current, Path staged, Path target) {
        try {
            var dir = Files.createTempDirectory("mod-updater");
            var classFile = dir.resolve(ModUpdateFinisher.class.getName().replace('.', '/') + ".class");
            Files.createDirectories(classFile.getParent());
            try (var input = ModUpdateFinisher.class.getResourceAsStream(ModUpdateFinisher.class.getSimpleName() + ".class")) {
                if (input == null) {
                    return;
                }
                Files.copy(input, classFile, StandardCopyOption.REPLACE_EXISTING);
            }
            var java = ProcessHandle.current().info().command().orElse(Path.of(System.getProperty("java.home"), "bin", "java").toString());
            var pid = String.valueOf(ProcessHandle.current().pid());
            new ProcessBuilder(java, "-cp", dir.toString(), ModUpdateFinisher.class.getName(), pid, current.toString(), staged.toString(), target.toString())
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
        } catch (IOException | RuntimeException e) {
            // the update stays staged; the old version keeps working
        }
    }

    public static void main(String[] args) throws InterruptedException {
        if (args.length != 4) {
            return;
        }
        ProcessHandle.of(Long.parseLong(args[0])).ifPresent(game -> game.onExit().join());
        var current = Path.of(args[1]);
        var staged = Path.of(args[2]);
        var target = Path.of(args[3]);
        for (var attempt = 0; attempt < ATTEMPTS; attempt++) {
            if (finish(current, staged, target)) {
                return;
            }
            Thread.sleep(ATTEMPT_DELAY_MILLIS);
        }
    }

    // the old jar goes first: with both in the mods folder, the loader refuses to start
    static boolean finish(Path current, Path staged, Path target) {
        try {
            if (!current.equals(target)) {
                Files.deleteIfExists(current);
            }
            Files.move(staged, target, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

}
