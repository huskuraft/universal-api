package dev.huskuraft.universal.api.platform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.NoSuchElementException;

import org.junit.jupiter.api.Test;

import dev.huskuraft.universal.api.testing.FakeContentFactory;

class PlatformLoaderTest {

    private static PlatformLoader.Loader<Object> loader(String className) {
        return new PlatformLoader.Loader<>(Object.class, className, PlatformLoaderTest.class.getClassLoader());
    }

    /** The package decides which loader an implementation belongs to. */
    @Test
    void loaderTypeComesFromThePackage() {
        assertEquals(LoaderType.VANILLA, loader("dev.huskuraft.universal.vanilla.core.MinecraftText").getLoaderTypeByName());
        assertEquals(LoaderType.FABRIC, loader("dev.huskuraft.universal.fabric.platform.FabricPlatform").getLoaderTypeByName());
        assertEquals(LoaderType.QUILT, loader("dev.huskuraft.universal.quilt.platform.QuiltPlatform").getLoaderTypeByName());
        assertEquals(LoaderType.FORGE, loader("dev.huskuraft.universal.forge.platform.ForgePlatform").getLoaderTypeByName());
        assertEquals(LoaderType.NEO_FORGE, loader("dev.huskuraft.universal.neoforge.platform.NeoForgePlatform").getLoaderTypeByName());
        assertEquals(LoaderType.VANILLA, loader("dev.huskuraft.effortless.EffortlessClient").getLoaderTypeByName());
    }

    /**
     * ".neoforge." contains ".forge." only as "neo" + "forge.", never with a leading dot, so a
     * NeoForge class must not be taken for a Forge one.
     */
    @Test
    void neoForgeIsNotForge() {
        assertEquals(LoaderType.NEO_FORGE, loader("a.neoforge.B").getLoaderTypeByName());
    }

    @Test
    void unmarkedImplementationsAreAlwaysPresent() {
        assertTrue(loader("dev.huskuraft.universal.api.testing.FakeContentFactory").isPresent());
    }

    @Test
    void singletonComesFromServiceFiles() {
        var factory = PlatformLoader.getSingleton(ContentFactory.class);
        assertInstanceOf(FakeContentFactory.class, factory);
        assertSame(factory, PlatformLoader.getSingleton(ContentFactory.class), "cached");
    }

    @Test
    void missingServicesAreAbsentNotErrors() {
        assertFalse(PlatformLoader.findSingleton(Runnable.class).isPresent());
        assertThrows(NoSuchElementException.class, () -> PlatformLoader.getSingleton(Runnable.class));
    }

}
