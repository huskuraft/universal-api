package dev.huskuraft.universal.gradle.check;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;

/**
 * A Forge or NeoForge module serves every Minecraft version in its {@code minecraft_version_list}
 * but compiles against the newest only. Every loader class it references must also exist in the
 * loader release of each older version: NeoForge 21.6, for one, had no
 * {@code ConfigureGpuDeviceEvent}, so the 1.21.8 module would have failed to load on 1.21.6.
 *
 * <p>Covers classes in the loader's own jar ({@code net.minecraftforge.*} / {@code net.neoforged.neoforge.*});
 * FML, the event bus and the SPI ship in separate artifacts and are not checked. Release jars are
 * downloaded once into {@code ~/.gradle/caches/universal-static-check}.
 */
public abstract class LoaderApiCheckTask extends StaticCheckTask {

    private static final Pattern IMPORT = Pattern.compile("^\\s*import\\s+(static\\s+)?((?:net\\.minecraftforge|net\\.neoforged)[\\w.]*)\\s*;", Pattern.MULTILINE);
    private static final List<String> SEPARATE_ARTIFACTS = List.of(
            "net.minecraftforge.fml.", "net.minecraftforge.eventbus.", "net.minecraftforge.forgespi.", "net.minecraftforge.coremod.",
            "net.minecraftforge.api.distmarker.",
            "net.neoforged.fml.", "net.neoforged.bus.", "net.neoforged.neoforgespi.", "net.neoforged.api.distmarker.");

    private final HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(30)).build();
    private final Map<String, List<String>> metadata = new HashMap<>();

    @Override
    protected void check() throws Exception {
        for (var module : modules("forge", "neoforge")) {
            var list = property(module, "minecraft_version_list");
            var own = property(module, "minecraft_version");
            if (list == null || !list.contains(",")) {
                continue;
            }
            var neoforge = module.getParentFile().getName().equals("neoforge");
            var refs = references(module);
            for (var version : list.split(",")) {
                version = version.trim();
                if (version.equals(own)) {
                    continue; // the module compiles against this one
                }
                var release = release(neoforge, version);
                if (release == null) {
                    note(relative(module) + ": no " + (neoforge ? "NeoForge" : "Forge") + " release for " + version + ", not checked");
                    continue;
                }
                var classes = classes(download(neoforge, release));
                var missing = new TreeSet<String>();
                for (var ref : refs) {
                    if (!resolves(ref, classes)) {
                        missing.add(ref);
                    }
                }
                for (var ref : missing) {
                    problem(relative(module) + ": " + ref + " does not exist in " + (neoforge ? "NeoForge " : "Forge ") + release + " (Minecraft " + version + ")");
                }
            }
        }
    }

    private Set<String> references(File module) throws IOException {
        var refs = new TreeSet<String>();
        try (var files = Files.walk(new File(module, "src/main/java").toPath())) {
            for (var path : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                var matcher = IMPORT.matcher(read(path.toFile()));
                while (matcher.find()) {
                    var name = matcher.group(2);
                    if (matcher.group(1) != null) {
                        name = name.substring(0, name.lastIndexOf('.'));
                    }
                    var covered = name;
                    if (SEPARATE_ARTIFACTS.stream().noneMatch(covered::startsWith)) {
                        refs.add(name);
                    }
                }
            }
        }
        return refs;
    }

    /** Package segments are lower case; the first capitalised one is the class, later ones nest. */
    private static boolean resolves(String name, Set<String> classes) {
        var parts = name.split("\\.");
        for (var i = 0; i < parts.length; i++) {
            if (!parts[i].isEmpty() && Character.isUpperCase(parts[i].charAt(0))) {
                var outer = String.join("/", List.of(parts).subList(0, i + 1));
                if (!classes.contains(outer)) {
                    return false;
                }
                var nested = outer;
                for (var j = i + 1; j < parts.length; j++) {
                    if (!Character.isUpperCase(parts[j].charAt(0))) {
                        return true; // a member: the class exists
                    }
                    nested += "$" + parts[j];
                    if (!classes.contains(nested)) {
                        return false;
                    }
                }
                return true;
            }
        }
        return true;
    }

    /** The newest release for a Minecraft version, preferring stable over beta. */
    private String release(boolean neoforge, String minecraft) throws Exception {
        var versions = versions(neoforge);
        String prefix;
        if (neoforge) {
            var parts = minecraft.split("\\.");
            prefix = parts[0].equals("1")
                    ? parts[1] + "." + (parts.length > 2 ? parts[2] : "0") + "."
                    : parts[0] + "." + parts[1] + "." + (parts.length > 2 ? parts[2] : "0") + ".";
        } else {
            prefix = minecraft + "-";
        }
        // maven-metadata.xml is not in release order (Forge's is not), so sort by version.
        var matching = versions.stream().filter(version -> version.startsWith(prefix)).sorted(LoaderApiCheckTask::compareVersions).toList();
        var stable = matching.stream().filter(version -> !version.contains("-beta") && !version.contains("-alpha")).toList();
        var pick = stable.isEmpty() ? matching : stable;
        return pick.isEmpty() ? null : pick.get(pick.size() - 1);
    }

    /** Numeric, part by part: 41.1.0 after 41.0.105, 21.1.10 after 21.1.9. */
    static int compareVersions(String a, String b) {
        var left = a.split("[.\\-+]");
        var right = b.split("[.\\-+]");
        for (var i = 0; i < Math.max(left.length, right.length); i++) {
            var x = i < left.length ? left[i] : "";
            var y = i < right.length ? right[i] : "";
            int result;
            if (x.matches("\\d+") && y.matches("\\d+")) {
                result = Long.compare(Long.parseLong(x), Long.parseLong(y));
            } else {
                result = x.compareTo(y);
            }
            if (result != 0) {
                return result;
            }
        }
        return 0;
    }

    private List<String> versions(boolean neoforge) throws Exception {
        var url = neoforge
                ? "https://maven.neoforged.net/releases/net/neoforged/neoforge/maven-metadata.xml"
                : "https://maven.minecraftforge.net/net/minecraftforge/forge/maven-metadata.xml";
        if (!metadata.containsKey(url)) {
            var xml = new String(get(url), java.nio.charset.StandardCharsets.UTF_8);
            var versions = new ArrayList<String>();
            var matcher = Pattern.compile("<version>([^<]+)</version>").matcher(xml);
            while (matcher.find()) {
                versions.add(matcher.group(1));
            }
            metadata.put(url, versions);
        }
        return metadata.get(url);
    }

    private File download(boolean neoforge, String version) throws Exception {
        var name = (neoforge ? "neoforge-" : "forge-") + version + "-universal.jar";
        var cache = new File(System.getProperty("user.home"), ".gradle/caches/universal-static-check/" + (neoforge ? "neoforge" : "forge"));
        var file = new File(cache, name);
        if (!file.isFile()) {
            Files.createDirectories(cache.toPath());
            var url = neoforge
                    ? "https://maven.neoforged.net/releases/net/neoforged/neoforge/" + version + "/" + name
                    : "https://maven.minecraftforge.net/net/minecraftforge/forge/" + version + "/" + name;
            var temp = new File(cache, name + ".part");
            Files.write(temp.toPath(), get(url));
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        return file;
    }

    private byte[] get(String url) throws Exception {
        Exception last = null;
        for (var attempt = 0; attempt < 5; attempt++) {
            try {
                var response = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(5)).build(), HttpResponse.BodyHandlers.ofByteArray());
                if (response.statusCode() == 200) {
                    return response.body();
                }
                last = new IOException("HTTP " + response.statusCode() + " for " + url);
            } catch (IOException e) {
                last = e;
            }
            Thread.sleep(2000L * (attempt + 1));
        }
        throw last;
    }

    private static Set<String> classes(File jar) throws IOException {
        var classes = new HashSet<String>();
        try (var zip = new ZipFile(jar)) {
            zip.stream().map(entry -> entry.getName()).filter(name -> name.endsWith(".class"))
                    .forEach(name -> classes.add(name.substring(0, name.length() - ".class".length())));
        }
        return classes;
    }

}
