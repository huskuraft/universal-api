package dev.huskuraft.universal.api.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import dev.huskuraft.universal.api.tag.NumericTag;
import dev.huskuraft.universal.api.tag.RecordTag;

/**
 * Saved item data carries the data version that saved it, under vanilla's own key, and only data
 * from this or an older Minecraft can be loaded: data only ever upgrades.
 */
class WorldDataVersionTest {

    /** The data version the fake world runs (1.20.1). */
    private static final int CURRENT = 3465;

    /** A fake answering {@code answers} by method name, running the interface's defaults otherwise. */
    @SuppressWarnings("unchecked")
    private static <T> T fake(Class<T> type, Map<String, Function<Object[], Object>> answers) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (answers.containsKey(method.getName())) {
                return answers.get(method.getName()).apply(args == null ? new Object[0] : args);
            }
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, args);
            }
            throw new UnsupportedOperationException(method.getName());
        });
    }

    /** A world running {@link #CURRENT}; everything else, getDataVersion(tag) included, is the API's default. */
    private static World world() {
        return (World) Proxy.newProxyInstance(World.class.getClassLoader(), new Class<?>[]{World.class}, (proxy, method, args) -> {
            if (method.getName().equals("getDataVersion") && method.getParameterCount() == 0) {
                return CURRENT;
            }
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, args);
            }
            throw new UnsupportedOperationException(method.getName());
        });
    }

    /** A saved stack tag, stamped with {@code version}, or carrying no version when null. */
    private static RecordTag savedIn(Integer version) {
        var versionTag = version == null ? null : fake(NumericTag.class, Map.of("getAsInt", args -> version));
        return fake(RecordTag.class, Map.of("getTag", args -> World.DATA_VERSION_KEY.equals(args[0]) ? versionTag : null));
    }

    /** The key vanilla stamps its own saves with, so the data reads like any other saved data. */
    @Test
    void versionIsStoredUnderVanillasKey() {
        assertEquals("DataVersion", World.DATA_VERSION_KEY);
    }

    @Test
    void stampedVersionIsRead() {
        assertEquals(2730, world().getDataVersion(savedIn(2730)));
    }

    /** Data saved before versions were stamped counts as this game's. */
    @Test
    void missingVersionCountsAsThisGames() {
        assertEquals(CURRENT, world().getDataVersion(savedIn(null)));
        assertTrue(world().canLoadItemStack(savedIn(null)));
    }

    @Test
    void thisAndOlderVersionsLoad() {
        assertTrue(world().canLoadItemStack(savedIn(CURRENT)));
        assertTrue(world().canLoadItemStack(savedIn(2730)));
    }

    /** Data never downgrades: what a newer Minecraft saved cannot be loaded here. */
    @Test
    void newerVersionDoesNotLoad() {
        assertFalse(world().canLoadItemStack(savedIn(CURRENT + 1)));
        assertFalse(world().canLoadItemStack(savedIn(5023)));
    }

}
