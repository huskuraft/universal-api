package dev.huskuraft.universal.api.core;

public interface BlockItem extends Item {

    Block getBlock();

    InteractionResult useOnBlock(Player player, BlockInteraction blockInteraction);

    InteractionResult placeOnBlock(Player player, BlockInteraction blockInteraction);

    default boolean setBlockOnly(World world, Player player, BlockInteraction blockInteraction, BlockState blockState) {
        return world.setBlockAndUpdate(blockInteraction.getBlockPosition(), blockState);
    }

    /**
     * Copies what the item carries into the block just placed from it, as vanilla's
     * {@code BlockItem#place} does after setting the block: its block entity data (a filled shulker
     * box before 1.20.5, a package from the Packages mod) and, from 1.20.5, its components (a
     * shulker box's contents, banner patterns). {@link #setBlockOnly} does not, so a block placed
     * through it used to come out empty and the data was lost with the consumed item. Call it before
     * {@code Block#place}, which is vanilla's order. The player decides op-only data such as a
     * spawner's; without one that data is not applied.
     */
    default boolean applyItemData(World world, Player player, BlockPosition blockPosition, ItemStack itemStack) {
        return false;
    }

    /** @deprecated Use {@link #applyItemData}, which also knows the player. */
    @Deprecated
    default boolean updateBlockEntityTag(World world, BlockPosition blockPosition, BlockState blockState, ItemStack itemStack) {
        return applyItemData(world, null, blockPosition, itemStack);
    }

    BlockState getPlacementState(Player player, BlockInteraction interaction);


}
