package dev.huskuraft.universal.gradle;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.imageio.ImageIO;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/**
 * Compares every module's visual test screenshots with a reference module's and writes
 * {@code build/visual-test/report/index.html}.
 *
 * <p>Minecraft's own textures and lighting drift between versions, so whole pictures never match.
 * What must match is what the API drew: for each scene the harness shoots the same view without
 * ({@code off}) and with ({@code on}) its content, and the pixels that differ between the two, in
 * either module, are the region compared. A pixel there counts as different when a channel is off
 * by more than {@link #TOLERANCE}; the share of such pixels decides PASS, WARN or FAIL.
 */
@UntrackedTask(because = "Reads whatever the visual test runs left in build/visual-test")
public abstract class VisualTestReportTask extends DefaultTask {

    static final int CONTENT_THRESHOLD = 8;
    static final int TOLERANCE = 32;
    static final double WARN_RATIO = 0.01;
    static final double FAIL_RATIO = 0.05;

    /** Options that change the picture; the report shows them so a version that read one differently stands out. */
    static final List<String> VISUAL_OPTIONS = List.of("version", "fov", "guiScale", "renderDistance", "gamma", "graphicsMode", "graphicsPreset", "renderClouds", "ao", "biomeBlendRadius", "mipmapLevels", "vignette", "chunkSectionFadeInTime", "preferredGraphicsBackend");

    @Internal
    public abstract DirectoryProperty getResultsDir();

    @Internal
    public abstract DirectoryProperty getReportDir();

    /** {@code <loader>/v<dataVersion>}, e.g. {@code fabric/v4325}. */
    @Internal
    public abstract Property<String> getReference();

    /**
     * The modules of this build ({@code <loader>/v<dataVersion>}); results left in the directory by
     * earlier runs of other modules are ignored. Empty reports everything found.
     */
    @Internal
    public abstract ListProperty<String> getModules();

    /** Fail the build when any scene fails, for CI. */
    @Internal
    public abstract Property<Boolean> getStrict();

    record Module(String id, File dir, JsonObject result) {
        String minecraft() {
            return result == null ? "?" : result.get("minecraft").getAsString();
        }

        String status() {
            return result == null ? "no result" : result.get("status").getAsString();
        }

        /** In-game checks: name -> {status, detail}. */
        Map<String, String[]> checks() {
            var checks = new LinkedHashMap<String, String[]>();
            if (result != null && result.has("checks")) {
                for (var element : result.getAsJsonArray("checks")) {
                    var check = element.getAsJsonObject();
                    checks.put(check.get("name").getAsString(), new String[]{check.get("status").getAsString(), check.get("detail").getAsString()});
                }
            }
            return checks;
        }

        Map<String, String[]> scenes() {
            var scenes = new LinkedHashMap<String, String[]>();
            if (result != null && result.has("scenes")) {
                for (var element : result.getAsJsonArray("scenes")) {
                    var scene = element.getAsJsonObject();
                    scenes.put(scene.get("name").getAsString(), new String[]{scene.get("off").getAsString(), scene.get("on").getAsString()});
                }
            }
            return scenes;
        }

        Map<String, String> options() {
            var options = new LinkedHashMap<String, String>();
            var file = new File(dir, "options.txt");
            if (file.isFile()) {
                try {
                    for (var line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
                        var colon = line.indexOf(':');
                        if (colon > 0) {
                            options.put(line.substring(0, colon), line.substring(colon + 1));
                        }
                    }
                } catch (IOException ignored) {
                }
            }
            return options;
        }
    }

    record Comparison(String status, double ratio, int region, String detail, String diffFile) {
    }

    @TaskAction
    public void report() throws IOException {
        var results = getResultsDir().get().getAsFile();
        var reportDir = getReportDir().get().getAsFile();
        Files.createDirectories(reportDir.toPath());

        var modules = findModules(results);
        if (modules.isEmpty()) {
            throw new GradleException("No visual test results in " + results + "; run ./gradlew visualTest first");
        }
        var referenceId = getReference().get();
        var reference = modules.stream().filter(module -> module.id().equals(referenceId)).findFirst()
                .orElseThrow(() -> new GradleException("Reference " + referenceId + " has no results; include it in the run (-Puniversal.devVersions=...)"));

        Set<String> sceneNames = new LinkedHashSet<>(reference.scenes().keySet());
        modules.forEach(module -> sceneNames.addAll(module.scenes().keySet()));

        var comparisons = new LinkedHashMap<String, Map<String, Comparison>>();
        var failures = 0;
        for (var module : modules) {
            var row = new LinkedHashMap<String, Comparison>();
            for (var scene : sceneNames) {
                var comparison = compare(module, reference, scene, reportDir);
                row.put(scene, comparison);
                if (comparison.status().equals("FAIL") || comparison.status().equals("MISSING")) {
                    failures++;
                }
            }
            comparisons.put(module.id(), row);
            failures += (int) module.checks().values().stream().filter(check -> !check[0].equals("PASS")).count();
        }

        writeHtml(reportDir, results, modules, reference, sceneNames, comparisons);
        writeSummary(reportDir, modules, sceneNames, comparisons);

        getLogger().lifecycle("Visual test report: {}", new File(reportDir, "index.html").toURI());
        if (failures > 0 && getStrict().getOrElse(false)) {
            throw new GradleException(failures + " visual test scene(s) or check(s) failed; see " + new File(reportDir, "index.html"));
        }
    }

    private List<Module> findModules(File results) throws IOException {
        var modules = new ArrayList<Module>();
        var loaders = results.listFiles(File::isDirectory);
        if (loaders == null) {
            return modules;
        }
        var gson = new Gson();
        for (var loader : loaders) {
            if (loader.getName().equals("report")) {
                continue;
            }
            var versions = loader.listFiles(file -> file.isDirectory() && file.getName().matches("v\\d+"));
            if (versions == null) {
                continue;
            }
            for (var version : versions) {
                var resultFile = new File(version, "result.json");
                JsonObject result = null;
                if (resultFile.isFile()) {
                    try (Reader reader = Files.newBufferedReader(resultFile.toPath(), StandardCharsets.UTF_8)) {
                        result = gson.fromJson(reader, JsonObject.class);
                    }
                }
                modules.add(new Module(loader.getName() + "/" + version.getName(), version, result));
            }
        }
        var included = getModules().getOrElse(List.of());
        if (!included.isEmpty()) {
            modules.removeIf(module -> !included.contains(module.id()));
        }
        modules.sort(Comparator.comparing((Module module) -> module.id().substring(0, module.id().indexOf('/')))
                .thenComparingInt(module -> Integer.parseInt(module.id().substring(module.id().indexOf("/v") + 2))));
        return modules;
    }

    private Comparison compare(Module module, Module reference, String scene, File reportDir) throws IOException {
        var files = module.scenes().get(scene);
        var referenceFiles = reference.scenes().get(scene);
        if (files == null) {
            return new Comparison("MISSING", 1, 0, "not shot (" + module.status() + ")", null);
        }
        if (referenceFiles == null) {
            return new Comparison("NO REF", 0, 0, "reference has no " + scene, null);
        }
        var off = read(new File(module.dir(), files[0]));
        var on = read(new File(module.dir(), files[1]));
        var referenceOff = read(new File(reference.dir(), referenceFiles[0]));
        var referenceOn = read(new File(reference.dir(), referenceFiles[1]));
        if (off == null || on == null || referenceOff == null || referenceOn == null) {
            return new Comparison("MISSING", 1, 0, "screenshot file missing", null);
        }
        var width = on.getWidth();
        var height = on.getHeight();
        if (referenceOn.getWidth() != width || referenceOn.getHeight() != height || off.getWidth() != width || off.getHeight() != height) {
            return new Comparison("FAIL", 1, 0, "size " + width + "x" + height + " vs " + referenceOn.getWidth() + "x" + referenceOn.getHeight(), null);
        }

        var diff = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var region = 0;
        var drawn = 0;
        var referenceDrawn = 0;
        var mismatched = 0;
        for (var y = 0; y < height; y++) {
            for (var x = 0; x < width; x++) {
                var pixel = on.getRGB(x, y);
                var content = distance(pixel, off.getRGB(x, y)) > CONTENT_THRESHOLD;
                var referenceContent = distance(referenceOn.getRGB(x, y), referenceOff.getRGB(x, y)) > CONTENT_THRESHOLD;
                drawn += content ? 1 : 0;
                referenceDrawn += referenceContent ? 1 : 0;
                var dimmed = dim(pixel);
                if (content || referenceContent) {
                    region++;
                    if (distance(pixel, referenceOn.getRGB(x, y)) > TOLERANCE) {
                        mismatched++;
                        diff.setRGB(x, y, 0xFF0000);
                        continue;
                    }
                }
                diff.setRGB(x, y, dimmed);
            }
        }

        var diffFile = module.id().replace('/', '_') + "_" + scene + "_diff.png";
        ImageIO.write(diff, "png", new File(reportDir, diffFile));

        if (drawn == 0 && referenceDrawn > 0) {
            return new Comparison("FAIL", 1, region, "nothing drawn", diffFile);
        }
        var ratio = region == 0 ? 0 : (double) mismatched / region;
        var status = ratio >= FAIL_RATIO ? "FAIL" : ratio >= WARN_RATIO ? "WARN" : "PASS";
        return new Comparison(status, ratio, region, String.format("%.2f%% of %d px", ratio * 100, region), diffFile);
    }

    private static BufferedImage read(File file) throws IOException {
        return file.isFile() ? ImageIO.read(file) : null;
    }

    private static int distance(int a, int b) {
        var red = Math.abs((a >> 16 & 0xFF) - (b >> 16 & 0xFF));
        var green = Math.abs((a >> 8 & 0xFF) - (b >> 8 & 0xFF));
        var blue = Math.abs((a & 0xFF) - (b & 0xFF));
        return Math.max(red, Math.max(green, blue));
    }

    private static int dim(int pixel) {
        var gray = ((pixel >> 16 & 0xFF) + (pixel >> 8 & 0xFF) + (pixel & 0xFF)) / 3 / 3;
        return gray << 16 | gray << 8 | gray;
    }

    private void writeSummary(File reportDir, List<Module> modules, Set<String> scenes, Map<String, Map<String, Comparison>> comparisons) throws IOException {
        var summary = new StringBuilder();
        for (var module : modules) {
            summary.append(String.format("%-16s %-8s %-10s", module.id(), module.minecraft(), module.status()));
            for (var scene : scenes) {
                var comparison = comparisons.get(module.id()).get(scene);
                summary.append(String.format("  %s=%s", scene, comparison.status()));
            }
            for (var check : module.checks().entrySet()) {
                summary.append(String.format("  %s=%s", check.getKey(), check.getValue()[0]));
            }
            summary.append('\n');
        }
        Files.writeString(new File(reportDir, "summary.txt").toPath(), summary, StandardCharsets.UTF_8);
        getLogger().lifecycle(summary.toString().trim());
    }

    private void writeHtml(File reportDir, File results, List<Module> modules, Module reference, Set<String> scenes, Map<String, Map<String, Comparison>> comparisons) throws IOException {
        var html = new StringBuilder();
        html.append("<!doctype html><meta charset=utf-8><title>Visual test</title><style>")
                .append("body{font:13px system-ui;background:#1b1d21;color:#ddd;margin:16px}table{border-collapse:collapse}")
                .append("td,th{border:1px solid #333;padding:4px;vertical-align:top;text-align:left}img{width:214px;display:block}")
                .append(".PASS{color:#6c6}.WARN{color:#fc3}.FAIL,.MISSING{color:#f55}.ref{background:#24303a}.diff{color:#f55}")
                .append("</style>");
        html.append("<h1>Visual test</h1><p>Reference <b>").append(reference.id()).append("</b> (").append(reference.minecraft())
                .append("). Compared: pixels the API drew in either module; a pixel differs when a channel is off by more than ")
                .append(TOLERANCE).append(". WARN from ").append(WARN_RATIO * 100).append("%, FAIL from ").append(FAIL_RATIO * 100).append("%. Diff: red = different.</p>");

        html.append("<table><tr><th>scene</th>");
        for (var module : modules) {
            html.append("<th").append(module == reference ? " class=ref" : "").append(">").append(module.id()).append("<br>")
                    .append(module.minecraft()).append("<br>").append(module.status());
            if (module.result() != null && module.result().has("errors")) {
                JsonArray errors = module.result().getAsJsonArray("errors");
                errors.forEach(error -> html.append("<br><span class=FAIL>").append(escape(error.getAsString())).append("</span>"));
            }
            for (var check : module.checks().entrySet()) {
                html.append("<br><span class=").append(check.getValue()[0]).append(" title=\"").append(escape(check.getValue()[1]).replace("\"", "&quot;")).append("\">")
                        .append(escape(check.getKey())).append(" ").append(check.getValue()[0]).append("</span>");
            }
            html.append("</th>");
        }
        html.append("</tr>");
        for (var scene : scenes) {
            html.append("<tr><th>").append(scene).append("</th>");
            for (var module : modules) {
                var comparison = comparisons.get(module.id()).get(scene);
                html.append("<td").append(module == reference ? " class=ref" : "").append(">");
                var files = module.scenes().get(scene);
                if (files != null) {
                    var path = relative(reportDir, new File(module.dir(), files[1]));
                    html.append("<a href='").append(path).append("'><img src='").append(path).append("'></a>");
                }
                if (comparison.diffFile() != null && module != reference) {
                    html.append("<a href='").append(comparison.diffFile()).append("'><img src='").append(comparison.diffFile()).append("'></a>");
                }
                html.append("<span class=").append(comparison.status().replace(' ', '_')).append(">").append(comparison.status()).append("</span> ")
                        .append(escape(comparison.detail())).append("</td>");
            }
            html.append("</tr>");
        }

        html.append("<tr><th>options</th>");
        var referenceOptions = reference.options();
        for (var module : modules) {
            var options = module.options();
            html.append("<td").append(module == reference ? " class=ref" : "").append("><small>");
            for (var key : VISUAL_OPTIONS) {
                if (options.containsKey(key)) {
                    var differs = !key.equals("version") && referenceOptions.containsKey(key) && !referenceOptions.get(key).equals(options.get(key));
                    html.append(differs ? "<span class=diff>" : "").append(key).append(": ").append(escape(options.get(key))).append(differs ? "</span>" : "").append("<br>");
                }
            }
            html.append("</small></td>");
        }
        html.append("</tr></table>");
        Files.writeString(new File(reportDir, "index.html").toPath(), html, StandardCharsets.UTF_8);
    }

    private static String relative(File from, File to) {
        return from.toPath().relativize(to.toPath()).toString().replace(File.separatorChar, '/');
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

}
