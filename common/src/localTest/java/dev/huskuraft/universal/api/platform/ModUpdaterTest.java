package dev.huskuraft.universal.api.platform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.function.DoubleConsumer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModUpdaterTest {

    private static final String SHA512 = "a".repeat(128);
    private static final DoubleConsumer NO_PROGRESS = value -> {
    };

    // as Modrinth answers /v2/project/<id>/version, newest first
    private static String versions(String url, String filename, String sha512, long size) {
        return """
                [
                  { "version_number": "4.2.0", "files": [
                    { "url": "https://cdn.modrinth.com/data/EF68hjiy/versions/a/effortless-26.4-4.2.0-sources.jar", "filename": "effortless-26.4-4.2.0-sources.jar",
                      "hashes": { "sha512": "%s" }, "size": 10, "primary": false },
                    { "url": "%s", "filename": "%s", "hashes": { "sha512": "%s" }, "size": %d, "primary": true }
                  ] },
                  { "version_number": "4.1.1", "files": [
                    { "url": "https://cdn.modrinth.com/data/EF68hjiy/versions/b/effortless-26.4-4.1.1.jar", "filename": "effortless-26.4-4.1.1.jar",
                      "hashes": { "sha512": "%s" }, "size": 20, "primary": true }
                  ] }
                ]
                """.formatted(SHA512, url, filename, sha512, size, SHA512);
    }

    private static String versions() {
        return versions("https://cdn.modrinth.com/data/EF68hjiy/versions/c/effortless-26.4-4.2.0.jar", "effortless-26.4-4.2.0.jar", SHA512, 30);
    }

    @Test
    void picksThePrimaryFileOfTheVersion() {
        assertEquals(Optional.of(new ModUpdater.File("https://cdn.modrinth.com/data/EF68hjiy/versions/c/effortless-26.4-4.2.0.jar", "effortless-26.4-4.2.0.jar", SHA512, 30)),
                ModUpdater.findFile(versions(), "4.2.0"));
        assertEquals("effortless-26.4-4.1.1.jar", ModUpdater.findFile(versions(), "4.1.1").orElseThrow().filename());
    }

    @Test
    void noFileForAnotherVersionOrABadAnswer() {
        assertTrue(ModUpdater.findFile(versions(), "4.3.0").isEmpty());
        assertTrue(ModUpdater.findFile("not json", "4.2.0").isEmpty());
        assertTrue(ModUpdater.findFile("{}", "4.2.0").isEmpty());
    }

    @Test
    void refusesFilesThatAreNotPlainModrinthJars() {
        for (var answer : List.of(
                versions("https://example.com/effortless-26.4-4.2.0.jar", "effortless-26.4-4.2.0.jar", SHA512, 30),
                versions("http://cdn.modrinth.com/data/x/effortless-26.4-4.2.0.jar", "effortless-26.4-4.2.0.jar", SHA512, 30),
                versions("https://cdn.modrinth.com/data/x/a.jar", "../effortless-26.4-4.2.0.jar", SHA512, 30),
                versions("https://cdn.modrinth.com/data/x/a.zip", "effortless-26.4-4.2.0.zip", SHA512, 30),
                versions("https://cdn.modrinth.com/data/x/a.jar", "a.jar", "abc", 30),
                versions("https://cdn.modrinth.com/data/x/a.jar", "a.jar", SHA512, 0),
                versions("https://cdn.modrinth.com/data/x/a.jar", "a.jar", SHA512, 1024L * 1024 * 1024))) {
            assertTrue(ModUpdater.findFile(answer, "4.2.0").isEmpty(), answer);
        }
    }

    @Test
    void keepsOnlyTheExpectedBytes(@TempDir Path dir) throws IOException, NoSuchAlgorithmException {
        var bytes = "a new version".getBytes(StandardCharsets.UTF_8);
        var hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512").digest(bytes));
        var path = dir.resolve("a.jar.download");

        assertTrue(ModUpdater.save(new ByteArrayInputStream(bytes), path, new ModUpdater.File("", "a.jar", hash, bytes.length), NO_PROGRESS));
        assertArrayEquals(bytes, Files.readAllBytes(path));

        assertFalse(ModUpdater.save(new ByteArrayInputStream(bytes), path, new ModUpdater.File("", "a.jar", SHA512, bytes.length), NO_PROGRESS));
        assertFalse(ModUpdater.save(new ByteArrayInputStream(bytes), path, new ModUpdater.File("", "a.jar", hash, bytes.length - 1), NO_PROGRESS));
        assertFalse(ModUpdater.save(new ByteArrayInputStream(bytes), path, new ModUpdater.File("", "a.jar", hash, bytes.length + 1), NO_PROGRESS));
    }

    @Test
    void reportsProgressUpToTheWholeFile(@TempDir Path dir) throws IOException, NoSuchAlgorithmException {
        var bytes = new byte[200 * 1024];
        var hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512").digest(bytes));
        var reported = new ArrayList<Double>();

        assertTrue(ModUpdater.save(new ByteArrayInputStream(bytes), dir.resolve("a.jar.download"), new ModUpdater.File("", "a.jar", hash, bytes.length), reported::add));
        assertTrue(reported.size() > 1);
        assertEquals(1.0, reported.get(reported.size() - 1));
    }

    @Test
    void finishReplacesTheOldJar(@TempDir Path dir) throws IOException {
        var current = Files.writeString(dir.resolve("effortless-26.4-4.1.1.jar"), "old");
        var staged = Files.writeString(dir.resolve("effortless-26.4-4.2.0.jar.update"), "new");
        var target = dir.resolve("effortless-26.4-4.2.0.jar");

        assertTrue(ModUpdateFinisher.finish(current, staged, target));
        assertFalse(Files.exists(current));
        assertFalse(Files.exists(staged));
        assertEquals("new", Files.readString(target));
    }

    @Test
    void finishReplacesAJarOfTheSameName(@TempDir Path dir) throws IOException {
        var current = Files.writeString(dir.resolve("effortless.jar"), "old");
        var staged = Files.writeString(dir.resolve("effortless.jar.update"), "new");

        assertTrue(ModUpdateFinisher.finish(current, staged, current));
        assertEquals("new", Files.readString(current));
    }

    // no process has this pid, so the finisher does not wait
    @Test
    void finisherSwapsOnceTheGameIsGone(@TempDir Path dir) throws IOException, InterruptedException {
        var current = Files.writeString(dir.resolve("effortless-26.4-4.1.1.jar"), "old");
        var staged = Files.writeString(dir.resolve("effortless-26.4-4.2.0.jar.update"), "new");
        var target = dir.resolve("effortless-26.4-4.2.0.jar");

        ModUpdateFinisher.main(new String[]{String.valueOf(Long.MAX_VALUE), current.toString(), staged.toString(), target.toString()});
        assertFalse(Files.exists(current));
        assertEquals("new", Files.readString(target));
    }

    @Test
    void filtersAreJsonLists() {
        assertEquals("[\"26.4\"]", ModUpdater.asJsonList(List.of("26.4")));
        assertEquals("[\"quilt\",\"fabric\"]", ModUpdater.asJsonList(List.of("quilt", "fabric")));
    }

}
