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

class WorldDataVersionTest {

    // 1.20.1
    private static final int CURRENT = 3465;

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

    private static RecordTag savedIn(Integer version) {
        var versionTag = version == null ? null : fake(NumericTag.class, Map.of("getAsInt", args -> version));
        return fake(RecordTag.class, Map.of("getTag", args -> World.DATA_VERSION_KEY.equals(args[0]) ? versionTag : null));
    }

    @Test
    void versionIsStoredUnderVanillasKey() {
        assertEquals("DataVersion", World.DATA_VERSION_KEY);
    }

    @Test
    void stampedVersionIsRead() {
        assertEquals(2730, world().getDataVersion(savedIn(2730)));
    }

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

    @Test
    void newerVersionDoesNotLoad() {
        assertFalse(world().canLoadItemStack(savedIn(CURRENT + 1)));
        assertFalse(world().canLoadItemStack(savedIn(5023)));
    }

}
