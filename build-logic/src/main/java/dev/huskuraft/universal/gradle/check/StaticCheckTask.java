package dev.huskuraft.universal.gradle.check;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

/**
 * A check that needs no running game. Each one writes its findings to {@link #getReport()} and
 * never fails on its own: {@code staticCheck} reads every report and fails once at the end, so a
 * single run shows all problems.
 */
@UntrackedTask(because = "Reads source trees and caches outside its declared inputs")
public abstract class StaticCheckTask extends DefaultTask {

    /** The repository root, which every check reads module folders from. */
    @Internal
    public abstract DirectoryProperty getRoot();

    @Internal
    public abstract RegularFileProperty getReport();

    private final List<String> problems = new ArrayList<>();
    private final List<String> notes = new ArrayList<>();

    protected void problem(String message) {
        problems.add(message);
    }

    /** Something not checked, and why; shown, but not a failure. */
    protected void note(String message) {
        notes.add(message);
    }

    protected File root() {
        return getRoot().get().getAsFile();
    }

    protected String relative(File file) {
        return root().toPath().relativize(file.toPath()).toString().replace(File.separatorChar, '/');
    }

    protected abstract void check() throws Exception;

    @TaskAction
    public void run() throws Exception {
        check();
        var text = new StringBuilder();
        text.append(getName()).append(": ").append(problems.isEmpty() ? "ok" : problems.size() + " problem(s)").append('\n');
        problems.forEach(problem -> text.append("  PROBLEM ").append(problem).append('\n'));
        notes.forEach(note -> text.append("  note    ").append(note).append('\n'));
        var report = getReport().get().getAsFile();
        Files.createDirectories(report.getParentFile().toPath());
        Files.writeString(report.toPath(), text, StandardCharsets.UTF_8);
        getLogger().lifecycle(text.toString().trim());
    }

    protected static String read(File file) {
        try {
            return Files.readString(file.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + file, e);
        }
    }

    /** Module folders such as fabric/v4325 that have sources, sorted by loader then data version. */
    protected List<File> modules(String... loaders) {
        var modules = new ArrayList<File>();
        for (var loader : loaders) {
            var versions = new File(root(), loader).listFiles(file -> file.isDirectory() && file.getName().matches("v\\d+") && new File(file, "src/main").isDirectory());
            if (versions == null) {
                continue;
            }
            java.util.Arrays.sort(versions, java.util.Comparator.comparingInt(StaticCheckTask::dataVersion));
            modules.addAll(List.of(versions));
        }
        return modules;
    }

    protected static int dataVersion(File module) {
        return Integer.parseInt(module.getName().substring(1));
    }

    /** A key from the module's gradle.properties, or null. */
    protected static String property(File module, String key) {
        var file = new File(module, "gradle.properties");
        if (!file.isFile()) {
            return null;
        }
        for (var line : read(file).split("\n")) {
            var trimmed = line.trim();
            if (trimmed.startsWith(key + "=")) {
                return trimmed.substring(key.length() + 1).trim();
            }
        }
        return null;
    }

}
