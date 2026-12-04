package dev.huskuraft.universal.api.core;

import java.util.UUID;

import dev.huskuraft.universal.api.platform.PlatformReference;

public interface World extends PlatformReference {

    Player getPlayer(UUID uuid);

    BlockState getBlockState(BlockPosition blockPosition);

    FluidState getFluidState(BlockPosition blockPosition);

    BlockEntity getBlockEntity(BlockPosition blockPosition);

    /** The key saved data carries its data version under, as vanilla stamps its own saves. */
    String DATA_VERSION_KEY = "DataVersion";

    /** The data version this game saves in, the number vanilla stamps into its saves (3465 for 1.20.1). */
    default int getDataVersion() {
        throw new UnsupportedOperationException("getDataVersion is not implemented for " + getClass().getName());
    }

    /**
     * The data version a tag from {@link #saveItemStack} was saved in; this game's for a tag that
     * carries none.
     */
    default int getDataVersion(dev.huskuraft.universal.api.tag.RecordTag itemStackTag) {
        return itemStackTag.getIntOrElse(DATA_VERSION_KEY, getDataVersion());
    }

    /**
     * Whether {@link #loadItemStack} can read the tag: not when a newer Minecraft saved it, since
     * saved data only ever upgrades.
     */
    default boolean canLoadItemStack(dev.huskuraft.universal.api.tag.RecordTag itemStackTag) {
        return getDataVersion(itemStackTag) <= getDataVersion();
    }

    /**
     * The stack as a tag, data included, to store or send it, stamped with this game's data version
     * ({@link #DATA_VERSION_KEY}) so a newer Minecraft can upgrade it. From 1.20.5 its data
     * components refer to this world's registries (enchantments, for one), hence a world.
     */
    default dev.huskuraft.universal.api.tag.RecordTag saveItemStack(ItemStack itemStack) {
        throw new UnsupportedOperationException("saveItemStack is not implemented for " + getClass().getName());
    }

    /**
     * A stack from a tag written by {@link #saveItemStack}, in this or an older Minecraft: older data
     * goes through vanilla's data fixer first, as worlds and saved hotbars do. An empty stack if it
     * cannot be read, including a tag a newer Minecraft saved ({@link #canLoadItemStack}).
     */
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
