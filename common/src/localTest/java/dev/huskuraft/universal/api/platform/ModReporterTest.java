package dev.huskuraft.universal.api.platform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.electronwill.nightconfig.json.JsonFormat;

class ModReporterTest {

    private static final ModReport BUG = new ModReport(ModReport.Type.BUG, "Crash \u001b[31mwhen\u001b[0m pasting", "It says \"no\"\nthen closes", "", true, true, true);

    @Test
    void jsonHoldsOnlyEscapedText() {
        var json = ModReporter.getJson(BUG, "4.1.1", "1.21.1", LoaderType.QUILT, "0.27.1", List.of(Mod.create("effortless", "4.1.1", "", "Effortless")));
        var body = JsonFormat.minimalInstance().createWriter().writeToString(json);
        assertTrue(body.chars().allMatch(c -> c >= 0x20), body);

        var parsed = JsonFormat.minimalInstance().createParser().parse(body);
        assertEquals("bug", parsed.get("type"));
        assertEquals("Crash [31mwhen[0m pasting", parsed.get("title"));
        assertEquals("It says \"no\"\nthen closes", parsed.get("description"));
        assertEquals("quilt", parsed.get("loader"));
        assertEquals(1, parsed.<List<?>>get("mods").size());
        assertTrue(parsed.contains("system"));
    }

    @Test
    void sendsOnlyWhatThePlayerChose() {
        var feature = new ModReport(ModReport.Type.FEATURE, "More shapes", "", "", false, false, false);
        var json = ModReporter.getJson(feature, "4.1.1", "1.21.1", LoaderType.FABRIC, "0.16.10", null);
        assertEquals("feature", json.get("type"));
        assertFalse(json.contains("mods"));
        assertFalse(json.contains("system"));
    }

    @Test
    void readsTheEndOfALogFromAWholeLine(@TempDir Path dir) throws IOException {
        var file = dir.resolve("latest.log");
        Files.writeString(file, "first line\nsecond line\nthird line\n");
        assertEquals(Optional.of("third line\n"), ModReporter.readLog(file, 15));
        assertEquals(Optional.of("first line\nsecond line\nthird line\n"), ModReporter.readLog(file, 1024));
        assertTrue(ModReporter.readLog(dir.resolve("missing.log"), 1024).isEmpty());
    }

    // "--accessToken 0" in a dev run becomes longer once redacted
    @Test
    void redactedLogStaysWithinItsLength(@TempDir Path dir) throws IOException {
        var file = dir.resolve("latest.log");
        Files.writeString(file, "a\n--accessToken 0 --uuid 1\n");
        var log = ModReporter.readLog(file, 28).orElseThrow();
        assertTrue(log.length() <= 28, log);
        assertTrue(log.endsWith("--uuid [removed]\n"), log);
    }

    @Test
    void takesOutLoginAndHomeFolder() {
        assertEquals("--accessToken [removed] --uuid [removed] --xuid [removed] ~/minecraft", ModReporter.redact("--accessToken eyJhbGci.x --uuid 1234 --xuid 99 /Users/steve/minecraft", "/Users/steve"));
        assertEquals("[--username, Dev, --accessToken, [removed], --clientId, [removed]]", ModReporter.redact("[--username, Dev, --accessToken, ❄❄❄❄, --clientId, abc]", "/home/x"));
        assertEquals("~\\.minecraft and ~/.minecraft", ModReporter.redact("C:\\Users\\Steve\\.minecraft and C:/Users/Steve/.minecraft", "C:\\Users\\Steve"));
        assertEquals("/a/b", ModReporter.redact("/a/b", "/"));
    }

    @Test
    void findsOnlyARecentCrashReport(@TempDir Path dir) throws IOException {
        var old = Files.writeString(dir.resolve("crash-2026-12-01_10.00.00-client.txt"), "old");
        Files.setLastModifiedTime(old, FileTime.from(Instant.now().minus(Duration.ofDays(2))));
        assertTrue(ModReporter.findCrashReport(dir).isEmpty());

        var older = Files.writeString(dir.resolve("crash-2026-12-11_09.00.00-client.txt"), "older");
        Files.setLastModifiedTime(older, FileTime.from(Instant.now().minus(Duration.ofHours(2))));
        var newer = Files.writeString(dir.resolve("crash-2026-12-11_10.00.00-client.txt"), "newer");
        Files.writeString(dir.resolve("notes.md"), "not a crash report");
        assertEquals(Optional.of(newer), ModReporter.findCrashReport(dir));
        assertTrue(ModReporter.findCrashReport(dir.resolve("missing")).isEmpty());
    }

}
