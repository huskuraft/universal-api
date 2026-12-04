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

    /** Data components refer to registries (enchantments, banner patterns), so they go through this world's. */
    private net.minecraft.resources.RegistryOps<net.minecraft.nbt.Tag> itemStackOps() {
        return refs.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
    }

    @Override
    public dev.huskuraft.universal.api.tag.RecordTag saveItemStack(dev.huskuraft.universal.api.core.ItemStack itemStack) {
        var tag = net.minecraft.world.item.ItemStack.OPTIONAL_CODEC.encodeStart(itemStackOps(), (net.minecraft.world.item.ItemStack) itemStack.reference()).result().orElse(null);
        var compoundTag = tag instanceof net.minecraft.nbt.CompoundTag saved ? saved : new net.minecraft.nbt.CompoundTag();
        compoundTag.putInt(DATA_VERSION_KEY, getDataVersion());
        return dev.huskuraft.universal.vanilla.tag.MinecraftRecordTag.ofNullable(compoundTag);
    }

    @Override
    public dev.huskuraft.universal.api.core.ItemStack loadItemStack(dev.huskuraft.universal.api.tag.RecordTag recordTag) {
        var tag = upgradeItemStackTag(recordTag);
        return MinecraftItemStack.ofNullable(tag == null ? net.minecraft.world.item.ItemStack.EMPTY : net.minecraft.world.item.ItemStack.OPTIONAL_CODEC.parse(itemStackOps(), tag).result().orElse(net.minecraft.world.item.ItemStack.EMPTY));
    }

    @Override
    public int getDataVersion() {
        return net.minecraft.SharedConstants.getCurrentVersion().getDataVersion().getVersion();
    }

    /**
     * The stack tag in this game's format, without its data version: upgraded by vanilla's data
     * fixer if an older Minecraft saved it, null if a newer one did or the fixer fails.
     */
    private net.minecraft.nbt.CompoundTag upgradeItemStackTag(dev.huskuraft.universal.api.tag.RecordTag recordTag) {
        if (!canLoadItemStack(recordTag)) {
            return null;
        }
        var version = getDataVersion(recordTag);
        var tag = ((net.minecraft.nbt.CompoundTag) recordTag.reference()).copy();
        tag.remove(DATA_VERSION_KEY);
        if (version == getDataVersion()) {
            return tag;
        }
        try {
            var fixed = net.minecraft.util.datafix.DataFixers.getDataFixer().update(net.minecraft.util.datafix.fixes.References.ITEM_STACK, new com.mojang.serialization.Dynamic<>(net.minecraft.nbt.NbtOps.INSTANCE, (net.minecraft.nbt.Tag) tag), version, getDataVersion()).getValue();
            return fixed instanceof net.minecraft.nbt.CompoundTag compoundTag ? compoundTag : null;
        } catch (RuntimeException e) {
            return null;
        }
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
