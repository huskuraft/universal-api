package dev.huskuraft.universal.api.platform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

class UpdateCheckerTest {

    // as mods.huskuraft.dev serves /api/mods/effortless/updates
    private static final String UPDATES = """
            {
              "slug": "effortless",
              "homepage": "https://mods.huskuraft.dev/effortless",
              "updates": [
                { "minecraft": "1.21.1", "loader": "fabric", "release": "3.5.0", "latest": "3.6.0-beta.1" },
                { "minecraft": "1.21.1", "loader": "neoforge", "release": "3.5.0", "latest": "3.5.0" },
                { "minecraft": "1.20.1", "loader": "forge", "release": null, "latest": "3.5.0-beta.2" }
              ]
            }
            """;

    private static Optional<ModUpdate> find(String gameVersion, LoaderType loaderType, String current) {
        return UpdateChecker.find(UPDATES, gameVersion, loaderType, current);
    }

    @Test
    void newerReleaseIsAnUpdate() {
        assertEquals(Optional.of(new ModUpdate("3.5.0", "https://mods.huskuraft.dev/effortless")), find("1.21.1", LoaderType.NEO_FORGE, "3.4.0"));
    }

    @Test
    void sameOrOlderReleaseIsNot() {
        assertTrue(find("1.21.1", LoaderType.FABRIC, "3.5.0").isEmpty());
        assertTrue(find("1.21.1", LoaderType.FABRIC, "3.6.0").isEmpty());
    }

    // a full release never suggests a beta
    @Test
    void releaseIgnoresNewerBetas() {
        assertEquals("3.5.0", find("1.21.1", LoaderType.FABRIC, "3.4.0").orElseThrow().version());
        assertTrue(find("1.20.1", LoaderType.FORGE, "3.4.0").isEmpty());
    }

    @Test
    void betaFollowsTheNewestOfAnyChannel() {
        assertEquals("3.6.0-beta.1", find("1.21.1", LoaderType.FABRIC, "3.6.0-alpha.1").orElseThrow().version());
        assertEquals("3.5.0-beta.2", find("1.20.1", LoaderType.FORGE, "3.5.0-beta.1").orElseThrow().version());
    }

    @Test
    void quiltFallsBackToFabric() {
        assertEquals("3.5.0", find("1.21.1", LoaderType.QUILT, "3.4.0").orElseThrow().version());
    }

    @Test
    void unlistedVersionOrLoaderIsNoUpdate() {
        assertTrue(find("1.19.2", LoaderType.FABRIC, "3.4.0").isEmpty());
        assertTrue(find("1.21.1", LoaderType.FORGE, "3.4.0").isEmpty());
    }

    @Test
    void unreadableAnswerIsNoUpdate() {
        assertTrue(UpdateChecker.find("<html>", "1.21.1", LoaderType.FABRIC, "3.4.0").isEmpty());
        assertTrue(UpdateChecker.find("{}", "1.21.1", LoaderType.FABRIC, "3.4.0").isEmpty());
    }

    @Test
    void comparesVersionsPartByPart() {
        assertTrue(UpdateChecker.compareVersions("3.10.0", "3.9.1") > 0);
        assertTrue(UpdateChecker.compareVersions("3.9.1", "3.9.1-beta.10") > 0);
        assertTrue(UpdateChecker.compareVersions("3.9.1-beta.10", "3.9.1-beta.2") > 0);
        assertTrue(UpdateChecker.compareVersions("3.9", "3.9.0") == 0);
        assertTrue(UpdateChecker.compareVersions("3.4.0+mc1.21", "3.4.0") == 0);
    }

}
