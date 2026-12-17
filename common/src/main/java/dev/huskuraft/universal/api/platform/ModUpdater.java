package dev.huskuraft.universal.api.platform;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.DoubleConsumer;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.json.JsonParser;

// the file only comes from the mod's own Modrinth project, whose id is in the mod's jar, and must match Modrinth's hash
public final class ModUpdater {

    private static final String VERSIONS_URL = "https://api.modrinth.com/v2/project/%s/version?game_versions=%s&loaders=%s";
    private static final String DOWNLOAD_URL = "https://cdn.modrinth.com/";
    private static final String JAR_NAME = "[A-Za-z0-9._+-]+\\.jar";
    private static final String SHA512 = "[0-9a-f]{128}";
    // far more than any mod jar, so a wrong answer cannot fill the disk
    private static final long MAX_SIZE = 64L * 1024 * 1024;

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private static final Map<String, Pending> PENDING = new ConcurrentHashMap<>();
    private static final AtomicBoolean FINISH_REGISTERED = new AtomicBoolean();

    private ModUpdater() {
    }

    public enum Status {
        READY,
        // not a jar of its own, like in a dev run, or no file on Modrinth for this game
        UNAVAILABLE,
        FAILED
    }

    record File(String url, String filename, String sha512, long size) {
    }

    record Pending(String version, Path current, Path staged, Path target) {
    }

    public static boolean isPending(String modId) {
        return PENDING.containsKey(modId);
    }

    // progress, from 0 to 1, is reported on the download thread
    public static CompletableFuture<Status> update(String modId, String projectId, String version, DoubleConsumer progress) {
        var pending = PENDING.get(modId);
        if (pending != null) {
            return CompletableFuture.completedFuture(pending.version().equals(version) ? Status.READY : Status.UNAVAILABLE);
        }
        var platform = Platform.getInstance();
        var mod = platform.findMod(modId);
        var current = mod.flatMap(Mod::getPath).filter(ModUpdater::isJar).orElse(null);
        if (current == null) {
            return CompletableFuture.completedFuture(Status.UNAVAILABLE);
        }
        var gameVersions = asJsonList(List.of(platform.getGameVersion()));
        var loaders = asJsonList(getLoaderNames(platform.getLoaderType()));
        var request = HttpRequest.newBuilder(URI.create(VERSIONS_URL.formatted(encode(projectId), encode(gameVersions), encode(loaders))))
                .header("User-Agent", modId + "/" + mod.get().getVersionStr())
                .timeout(Duration.ofSeconds(10))
                .build();
        return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenCompose(response -> {
                    var file = response.statusCode() == 200 ? findFile(response.body(), version) : Optional.<File>empty();
                    if (file.isEmpty()) {
                        return CompletableFuture.completedFuture(Status.UNAVAILABLE);
                    }
                    return download(modId, version, current, file.get(), progress);
                })
                .exceptionally(e -> Status.FAILED);
    }

    private static CompletableFuture<Status> download(String modId, String version, Path current, File file, DoubleConsumer progress) {
        var dir = current.getParent();
        var staged = dir.resolve(file.filename() + ".update");
        var downloading = dir.resolve(file.filename() + ".download");
        var request = HttpRequest.newBuilder(URI.create(file.url())).timeout(Duration.ofMinutes(2)).build();
        return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofInputStream()).thenApply(response -> {
            try (var input = response.body()) {
                if (response.statusCode() != 200 || !save(input, downloading, file, progress)) {
                    Files.deleteIfExists(downloading);
                    return Status.FAILED;
                }
                Files.move(downloading, staged, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                return Status.FAILED;
            }
            PENDING.put(modId, new Pending(version, current, staged, dir.resolve(file.filename())));
            if (FINISH_REGISTERED.compareAndSet(false, true)) {
                Runtime.getRuntime().addShutdownHook(new Thread(ModUpdater::finishAll, "Mod Updater"));
            }
            return Status.READY;
        });
    }

    static Optional<File> findFile(String body, String version) {
        try {
            for (var entry : new JsonParser().<Object>parseList(body)) {
                if (!(entry instanceof Config versionJson) || !version.equals(getString(versionJson, "version_number"))) {
                    continue;
                }
                if (!(versionJson.get("files") instanceof List<?> files)) {
                    return Optional.empty();
                }
                for (var item : files) {
                    if (item instanceof Config fileJson && Boolean.TRUE.equals(fileJson.get("primary"))) {
                        return asFile(fileJson);
                    }
                }
                return Optional.empty();
            }
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        return Optional.empty();
    }

    private static Optional<File> asFile(Config json) {
        var url = getString(json, "url");
        if (url == null || !url.startsWith(DOWNLOAD_URL)) {
            return Optional.empty();
        }
        var filename = getString(json, "filename");
        if (filename == null || !filename.matches(JAR_NAME)) {
            return Optional.empty();
        }
        var sha512 = json.get("hashes") instanceof Config hashes ? getString(hashes, "sha512") : null;
        if (sha512 == null || !sha512.matches(SHA512)) {
            return Optional.empty();
        }
        var size = json.get("size") instanceof Number number ? number.longValue() : 0;
        if (size <= 0 || size > MAX_SIZE) {
            return Optional.empty();
        }
        return Optional.of(new File(url, filename, sha512, size));
    }

    static boolean save(InputStream input, Path path, File file, DoubleConsumer progress) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-512");
        } catch (NoSuchAlgorithmException e) {
            return false;
        }
        var written = 0L;
        try (var output = Files.newOutputStream(path)) {
            var buffer = new byte[64 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) {
                written += read;
                if (written > file.size()) {
                    return false;
                }
                digest.update(buffer, 0, read);
                output.write(buffer, 0, read);
                progress.accept((double) written / file.size());
            }
        }
        return written == file.size() && HexFormat.of().formatHex(digest.digest()).equals(file.sha512());
    }

    private static void finishAll() {
        for (var pending : PENDING.values()) {
            if (!ModUpdateFinisher.finish(pending.current(), pending.staged(), pending.target())) {
                // Windows keeps a running jar locked, so a process of its own finishes once the game has exited
                ModUpdateFinisher.start(pending.current(), pending.staged(), pending.target());
            }
        }
    }

    // Quilt runs the Fabric files too
    private static List<String> getLoaderNames(LoaderType loaderType) {
        if (loaderType == LoaderType.QUILT) {
            return List.of("quilt", "fabric");
        }
        return List.of(UpdateChecker.getLoaderName(loaderType));
    }

    // game versions and loader names have no quotes to escape
    static String asJsonList(List<String> values) {
        return "[\"" + String.join("\",\"", values) + "\"]";
    }

    // a jar on disk, not a dev run's folder or a jar inside another
    private static boolean isJar(Path path) {
        return path.getFileSystem() == FileSystems.getDefault() && Files.isRegularFile(path) && path.getParent() != null;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String getString(Config config, String key) {
        return config.get(key) instanceof String value ? value : null;
    }

}
