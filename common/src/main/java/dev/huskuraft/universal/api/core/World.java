package dev.huskuraft.universal.api.core;

import java.util.UUID;

import dev.huskuraft.universal.api.platform.PlatformReference;

public interface World extends PlatformReference {

    Player getPlayer(UUID uuid);

    BlockState getBlockState(BlockPosition blockPosition);

    FluidState getFluidState(BlockPosition blockPosition);

    BlockEntity getBlockEntity(BlockPosition blockPosition);

    /**
     * The stack as a tag, data included, to store or send it. From 1.20.5 its data components
     * refer to this world's registries (enchantments, for one), hence a world.
     */
    default dev.huskuraft.universal.api.tag.RecordTag saveItemStack(ItemStack itemStack) {
        throw new UnsupportedOperationException("saveItemStack is not implemented for " + getClass().getName());
    }

    /** A stack from a tag written by {@link #saveItemStack}; an empty stack if it cannot be read. */
    default ItemStack loadItemStack(dev.huskuraft.universal.api.tag.RecordTag recordTag) {
        throw new UnsupportedOperationException("loadItemStack is not implemented for " + getClass().getName());
    }

    boolean setBlock(BlockPosition blockPosition, BlockState blockState, int flags, int recursionLeft);

    default boolean setBlock(BlockPosition blockPosition, BlockState blockState, int flags) {
        return setBlock(blockPosition, blockState, flags, 512);
    }

    default boolean setBlockAndUpdate(BlockPosition blockPosition, BlockState blockState) {
        return setBlock(blockPosition, blockState, 3);
    }

    default boolean removeBlock(BlockPosition blockPosition, boolean moving) {
        return setBlock(blockPosition, getFluidState(blockPosition).createLegacyBlock(), 3 | (moving ? 64 : 0));
    }

    boolean isClient();

    ResourceKey<World> getDimensionId();

    DimensionType getDimensionType();

    default int getMinBuildHeight() {
        return getDimensionType().minY();
    }

    default int getMaxBuildHeight() {
        return getDimensionType().minY() + getDimensionType().height();
    }

    WorldBorder getWorldBorder();

}
