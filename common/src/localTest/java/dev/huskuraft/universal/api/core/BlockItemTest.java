package dev.huskuraft.universal.api.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class BlockItemTest {

    private static BlockItem blockItem(boolean override, List<Object[]> applied) {
        return (BlockItem) Proxy.newProxyInstance(BlockItem.class.getClassLoader(), new Class<?>[]{BlockItem.class}, (proxy, method, args) -> {
            if (override && method.getName().equals("applyItemData")) {
                applied.add(args);
                return true;
            }
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, args);
            }
            throw new UnsupportedOperationException(method.getName());
        });
    }

    @Test
    void applyItemDataDoesNothingByDefault() {
        assertFalse(blockItem(false, new ArrayList<>()).applyItemData(null, null, new BlockPosition(0, 0, 0), null));
    }

    // forwards without a player, so op-only data is refused
    @Test
    @SuppressWarnings("deprecation")
    void updateBlockEntityTagForwardsWithoutAPlayer() {
        var applied = new ArrayList<Object[]>();
        var position = new BlockPosition(1, 2, 3);
        assertTrue(blockItem(true, applied).updateBlockEntityTag(null, position, null, null));
        assertArrayEquals(new Object[]{null, null, position, null}, applied.get(0));
    }

}
