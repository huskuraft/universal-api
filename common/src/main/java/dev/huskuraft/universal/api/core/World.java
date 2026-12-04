package dev.huskuraft.universal.api.core;

import java.util.UUID;

import dev.huskuraft.universal.api.platform.PlatformReference;

public interface World extends PlatformReference {

    Player getPlayer(UUID uuid);

    BlockState getBlockState(BlockPosition blockPosition);

    FluidState getFluidState(BlockPosition blockPosition);

    BlockEntity getBlockEntity(BlockPosition blockPosition);

    // as vanilla stamps its own saves
    String DATA_VERSION_KEY = "DataVersion";

    // 3465 for 1.20.1
    default int getDataVersion() {
        throw new UnsupportedOperationException("getDataVersion is not implemented for " + getClass().getName());
    }

    // this game's for a tag that carries none
    default int getDataVersion(dev.huskuraft.universal.api.tag.RecordTag itemStackTag) {
        return itemStackTag.getIntOrElse(DATA_VERSION_KEY, getDataVersion());
    }

    // not when a newer Minecraft saved it: saved data only upgrades
    default boolean canLoadItemStack(dev.huskuraft.universal.api.tag.RecordTag itemStackTag) {
        return getDataVersion(itemStackTag) <= getDataVersion();
    }

    // stamped with this game's data version, so a newer Minecraft can upgrade it
    default dev.huskuraft.universal.api.tag.RecordTag saveItemStack(ItemStack itemStack) {
        throw new UnsupportedOperationException("saveItemStack is not implemented for " + getClass().getName());
    }

    // older data goes through vanilla's data fixer; newer data loads as an empty stack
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
