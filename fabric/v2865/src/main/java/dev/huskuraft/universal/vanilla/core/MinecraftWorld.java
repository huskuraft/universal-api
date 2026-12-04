package dev.huskuraft.universal.vanilla.core;

import java.util.UUID;

import dev.huskuraft.universal.api.core.BlockEntity;
import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.BlockState;
import dev.huskuraft.universal.api.core.DimensionType;
import dev.huskuraft.universal.api.core.FluidState;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.ResourceKey;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.core.WorldBorder;
import net.minecraft.world.level.Level;

public record MinecraftWorld(Level refs) implements World {

    public static World ofNullable(Level refs) {
        if (refs == null) return null;
        return new MinecraftWorld(refs);
    }

    @Override
    public Player getPlayer(UUID uuid) {
        return MinecraftPlayer.ofNullable(refs.getPlayerByUUID(uuid));
    }

    @Override
    public BlockState getBlockState(BlockPosition blockPosition) {
        return MinecraftBlockState.ofNullable(refs.getBlockState(MinecraftConvertor.toPlatformBlockPosition(blockPosition)));
    }

    @Override
    public FluidState getFluidState(BlockPosition blockPosition) {
        return MinecraftFluidState.ofNullable(refs.getFluidState(MinecraftConvertor.toPlatformBlockPosition(blockPosition)));
    }

    @Override
    public BlockEntity getBlockEntity(BlockPosition blockPosition) {
        return MinecraftBlockEntity.ofNullable(refs.getBlockEntity(MinecraftConvertor.toPlatformBlockPosition(blockPosition)));
    }

    @Override
    public dev.huskuraft.universal.api.tag.RecordTag saveItemStack(dev.huskuraft.universal.api.core.ItemStack itemStack) {
        return dev.huskuraft.universal.vanilla.tag.MinecraftRecordTag.ofNullable(((net.minecraft.world.item.ItemStack) itemStack.reference()).save(new net.minecraft.nbt.CompoundTag()));
    }

    @Override
    public dev.huskuraft.universal.api.core.ItemStack loadItemStack(dev.huskuraft.universal.api.tag.RecordTag recordTag) {
        return MinecraftItemStack.ofNullable(net.minecraft.world.item.ItemStack.of((net.minecraft.nbt.CompoundTag) recordTag.reference()));
    }

    @Override
    public boolean setBlock(BlockPosition blockPosition, BlockState blockState, int flags, int recursionLeft) {
        return refs.setBlock(MinecraftConvertor.toPlatformBlockPosition(blockPosition), blockState.reference(), flags, recursionLeft);
    }

    @Override
    public boolean isClient() {
        return refs.isClientSide();
    }

    @Override
    public ResourceKey<World> getDimensionId() {
        return new MinecraftResourceKey<>(refs.dimension());
    }

    @Override
    public DimensionType getDimensionType() {
        return new MinecraftDimensionType(refs.dimensionType());
    }

    @Override
    public WorldBorder getWorldBorder() {
        return new MinecraftWorldBorder(refs.getWorldBorder());
    }

    @Override
    public boolean removeBlock(BlockPosition blockPosition, boolean moving) {
        return refs.removeBlock(MinecraftConvertor.toPlatformBlockPosition(blockPosition), moving);
    }
}
