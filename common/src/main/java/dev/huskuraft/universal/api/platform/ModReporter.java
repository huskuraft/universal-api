package dev.huskuraft.universal.api.platform;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.json.JsonFormat;

// sends a bug report or feature request to mods.huskuraft.dev, the same way on every loader; the site keeps what the
// player wrote and only the details they chose to send, no IP or ID
public final class ModReporter {

    // a dev client can send to a local `wrangler dev` with -Duniversal.modsUrl=http://localhost:8787
    private static final String REPORTS_URL = System.getProperty("universal.modsUrl", "https://mods.huskuraft.dev") + "/api/mods/%s/reports";

    static final int MAX_LOG_LENGTH = 256 * 1024;
    static final int MAX_CRASH_REPORT_LENGTH = 128 * 1024;
    // an older crash report is from an earlier problem
    private static final Duration MAX_CRASH_REPORT_AGE = Duration.ofDays(1);

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private ModReporter() {
    }

    // the id the site gave the report, or empty when it cannot be sent
    public static CompletableFuture<Optional<String>> send(String modId, ModReport report) {
        var platform = Platform.getInstance();
        var version = platform.findMod(modId).map(Mod::getVersionStr).orElse("");
        var mods = report.includeMods() ? platform.getRunningMods() : null;
        var json = getJson(report, version, platform.getGameVersion(), platform.getLoaderType(), platform.getLoaderVersion(), mods);
        var gameDir = platform.getGameDir();
        return CompletableFuture.supplyAsync(() -> {
                    if (report.includeLogs()) {
                        readLog(gameDir.resolve("logs").resolve("latest.log"), MAX_LOG_LENGTH).ifPresent(log -> json.set("log", log));
                        findCrashReport(gameDir.resolve("crash-reports")).flatMap(file -> readLog(file, MAX_CRASH_REPORT_LENGTH)).ifPresent(crashReport -> json.set("crashReport", crashReport));
                    }
                    return JsonFormat.minimalInstance().createWriter().writeToString(json);
                })
                .thenCompose(body -> {
                    var request = HttpRequest.newBuilder(URI.create(REPORTS_URL.formatted(URLEncoder.encode(modId, StandardCharsets.UTF_8))))
                            .header("Content-Type", "application/json")
                            .header("User-Agent", modId + "/" + version)
                            .timeout(Duration.ofSeconds(30))
                            .POST(HttpRequest.BodyPublishers.ofString(body))
                            .build();
                    return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString());
                })
                .thenApply(response -> response.statusCode() == 201 ? Optional.of(getId(response.body())) : Optional.<String>empty())
                .exceptionally(e -> Optional.empty());
    }

    // mods is null when the player chose not to send them
    static Config getJson(ModReport report, String version, String gameVersion, LoaderType loaderType, String loaderVersion, List<Mod> mods) {
        var json = JsonFormat.minimalInstance().createConfig();
        json.set("type", report.type() == ModReport.Type.BUG ? "bug" : "feature");
        json.set("title", clean(report.title()));
        json.set("description", clean(report.description()));
        json.set("contact", clean(report.contact()));
        json.set("version", version);
        json.set("minecraft", gameVersion);
        json.set("loader", UpdateChecker.getLoaderName(loaderType));
        json.set("loaderVersion", loaderVersion);
        if (report.includeSystemInfo()) {
            json.set("system", getSystemInfo());
        }
        if (mods != null) {
            json.set("mods", getMods(mods));
        }
        return json;
    }

    // the end of a log from its first whole line, with the home folder and login details taken out
    static Optional<String> readLog(Path file, int maxLength) {
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        try (var input = new RandomAccessFile(file.toFile(), "r")) {
            var start = Math.max(0, input.length() - maxLength);
            var bytes = new byte[(int) (input.length() - start)];
            input.seek(start);
            input.readFully(bytes);
            var text = new String(bytes, StandardCharsets.UTF_8);
            if (start > 0) {
                text = text.substring(text.indexOf('\n') + 1);
            }
            var log = redact(clean(text), System.getProperty("user.home"));
            return Optional.of(log.length() > maxLength ? log.substring(log.length() - maxLength) : log);
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    // launchers pass the login as arguments, and some loaders log them
    static String redact(String log, String home) {
        var redacted = log.replaceAll("(--(?:accessToken|uuid|xuid|clientId)[\\s,]+)[^\\s,\\]]+", "$1[removed]");
        if (home == null || home.length() < 2) {
            return redacted;
        }
        return redacted.replace(home, "~").replace(home.replace('\\', '/'), "~");
    }

    // the site parses JSON strictly, and night-config writes control characters other than \n, \r and \t as they are
    static String clean(String text) {
        return text == null ? "" : text.replaceAll("[\\p{Cntrl}&&[^\\n\\r\\t]]", "");
    }

    static Optional<Path> findCrashReport(Path dir) {
        if (!Files.isDirectory(dir)) {
            return Optional.empty();
        }
        var since = Instant.now().minus(MAX_CRASH_REPORT_AGE);
        try (var files = Files.list(dir)) {
            return files.filter(file -> file.getFileName().toString().endsWith(".txt"))
                    .filter(file -> getModified(file).isAfter(since))
                    .max(Comparator.comparing(ModReporter::getModified));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static Instant getModified(Path file) {
        try {
            return Files.getLastModifiedTime(file).toInstant();
        } catch (IOException e) {
            return Instant.EPOCH;
        }
    }

    private static Config getSystemInfo() {
        var system = JsonFormat.minimalInstance().createConfig();
        system.set("os", System.getProperty("os.name") + " " + System.getProperty("os.version") + " (" + System.getProperty("os.arch") + ")");
        system.set("java", System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")");
        system.set("memory", Runtime.getRuntime().maxMemory() / 1024 / 1024 + " MB");
        return system;
    }

    private static List<Config> getMods(List<Mod> mods) {
        var list = new ArrayList<Config>();
        for (var mod : mods) {
            if (mod.getId() == null || mod.getVersionStr() == null) {
                continue;
            }
            var entry = JsonFormat.minimalInstance().createConfig();
            entry.set("id", mod.getId());
            entry.set("version", mod.getVersionStr());
            list.add(entry);
        }
        return list;
    }

    // a sent report always counts, even if its id cannot be read
    private static String getId(String body) {
        try {
            var json = JsonFormat.minimalInstance().createParser().parse(body);
            return json.get("id") instanceof String id ? id : "";
        } catch (RuntimeException e) {
            return "";
        }
    }

}
