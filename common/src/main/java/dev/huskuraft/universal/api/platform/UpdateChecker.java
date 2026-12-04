package dev.huskuraft.universal.api.platform;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.json.JsonFormat;

// asks mods.huskuraft.dev for the newest version of a mod, the same way on every loader; the site records each check
// with only these versions, no IP or ID
public final class UpdateChecker {

    private static final String UPDATES_URL = "https://mods.huskuraft.dev/api/mods/%s/updates?version=%s&minecraft=%s&loader=%s&loaderVersion=%s";

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private UpdateChecker() {
    }

    // empty when the mod is up to date, not on the site, or the site cannot be reached
    public static CompletableFuture<Optional<ModUpdate>> check(String modId) {
        var platform = Platform.getInstance();
        var current = platform.findMod(modId).map(Mod::getVersionStr).orElse(null);
        if (current == null) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        var gameVersion = platform.getGameVersion();
        var loaderType = platform.getLoaderType();
        var url = UPDATES_URL.formatted(encode(modId), encode(current), encode(gameVersion), encode(getLoaderName(loaderType)), encode(platform.getLoaderVersion()));
        var request = HttpRequest.newBuilder(URI.create(url))
                .header("User-Agent", modId + "/" + current)
                .timeout(Duration.ofSeconds(10))
                .build();
        return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        return Optional.<ModUpdate>empty();
                    }
                    return find(response.body(), gameVersion, loaderType, current);
                })
                .exceptionally(e -> Optional.empty());
    }

    static Optional<ModUpdate> find(String body, String gameVersion, LoaderType loaderType, String current) {
        try {
            var json = JsonFormat.minimalInstance().createParser().parse(body);
            var entry = getEntry(json, gameVersion, getLoaderName(loaderType));
            if (entry == null && loaderType == LoaderType.QUILT) {
                // Quilt runs Fabric mods
                entry = getEntry(json, gameVersion, getLoaderName(LoaderType.FABRIC));
            }
            // someone on a beta wants the next beta; everyone else only full releases
            var newest = entry == null ? null : getString(entry, current.contains("-") ? "latest" : "release");
            if (newest == null || compareVersions(newest, current) <= 0) {
                return Optional.empty();
            }
            return Optional.of(new ModUpdate(newest, getString(json, "homepage")));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private static Config getEntry(Config json, String gameVersion, String loader) {
        if (!(json.get("updates") instanceof List<?> updates)) {
            return null;
        }
        for (var update : updates) {
            if (update instanceof Config entry && gameVersion.equals(getString(entry, "minecraft")) && loader.equals(getString(entry, "loader"))) {
                return entry;
            }
        }
        return null;
    }

    // 3.10.0 > 3.9.1 > 3.9.1-beta.10 > 3.9.1-beta.2; build metadata (+...) does not count
    static int compareVersions(String a, String b) {
        var splitA = a.split("\\+", 2)[0].split("-", 2);
        var splitB = b.split("\\+", 2)[0].split("-", 2);
        var result = compareParts(splitA[0], splitB[0]);
        if (result != 0) {
            return result;
        }
        if (splitA.length != splitB.length) {
            // a pre-release comes before its release
            return splitA.length < splitB.length ? 1 : -1;
        }
        return splitA.length == 1 ? 0 : compareParts(splitA[1], splitB[1]);
    }

    private static int compareParts(String a, String b) {
        var partsA = a.split("\\.");
        var partsB = b.split("\\.");
        for (var i = 0; i < Math.max(partsA.length, partsB.length); i++) {
            var partA = i < partsA.length ? partsA[i] : "0";
            var partB = i < partsB.length ? partsB[i] : "0";
            var result = isNumber(partA) && isNumber(partB) ? Integer.compare(getNumber(partA), getNumber(partB)) : partA.compareTo(partB);
            if (result != 0) {
                return result;
            }
        }
        return 0;
    }

    private static boolean isNumber(String part) {
        return part.matches("\\d+.*");
    }

    // "1rc" is 1
    private static int getNumber(String part) {
        try {
            return Integer.parseInt(part.replaceAll("\\D.*", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String encode(String value) {
        return value == null ? "" : URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String getLoaderName(LoaderType loaderType) {
        return switch (loaderType) {
            case FABRIC -> "fabric";
            case QUILT -> "quilt";
            case FORGE -> "forge";
            case NEO_FORGE -> "neoforge";
            case VANILLA -> "vanilla";
        };
    }

    // null for a missing key and for JSON null, which night-config reads as a placeholder object
    private static String getString(Config config, String key) {
        return config.get(key) instanceof String value ? value : null;
    }

}
