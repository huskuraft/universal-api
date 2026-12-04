package dev.huskuraft.universal.api.core;

public interface BlockItem extends Item {

    Block getBlock();

    InteractionResult useOnBlock(Player player, BlockInteraction blockInteraction);

    InteractionResult placeOnBlock(Player player, BlockInteraction blockInteraction);

    default boolean setBlockOnly(World world, Player player, BlockInteraction blockInteraction, BlockState blockState) {
        return world.setBlockAndUpdate(blockInteraction.getBlockPosition(), blockState);
    }

    // as BlockItem#place: block entity data, and components from 1.20.5; call before Block#place
    default boolean applyItemData(World world, Player player, BlockPosition blockPosition, ItemStack itemStack) {
        return false;
    }

    // use applyItemData, which also knows the player
    @Deprecated
    default boolean updateBlockEntityTag(World world, BlockPosition blockPosition, BlockState blockState, ItemStack itemStack) {
        return applyItemData(world, null, blockPosition, itemStack);
    }

    BlockState getPlacementState(Player player, BlockInteraction interaction);


}
