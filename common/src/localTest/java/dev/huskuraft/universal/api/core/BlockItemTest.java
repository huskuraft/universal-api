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

    /** A BlockItem whose abstract methods are not needed; records applyItemData if {@code override}. */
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

    /** An implementation that does not copy item data says so, rather than claiming success. */
    @Test
    void applyItemDataDoesNothingByDefault() {
        assertFalse(blockItem(false, new ArrayList<>()).applyItemData(null, null, new BlockPosition(0, 0, 0), null));
    }

    /**
     * The old entry point stays usable for consumers built against it, and now does the work: it
     * forwards without a player, so op-only data (a spawner's) is refused, as vanilla does then.
     */
    @Test
    @SuppressWarnings("deprecation")
    void updateBlockEntityTagForwardsWithoutAPlayer() {
        var applied = new ArrayList<Object[]>();
        var position = new BlockPosition(1, 2, 3);
        assertTrue(blockItem(true, applied).updateBlockEntityTag(null, position, null, null));
        assertArrayEquals(new Object[]{null, null, position, null}, applied.get(0));
    }

}
