package dev.huskuraft.universal.vanilla.core;

import dev.huskuraft.universal.api.core.BlockEntity;
import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.BlockState;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.universal.vanilla.tag.MinecraftRecordTag;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;

public record MinecraftBlockEntity(net.minecraft.world.level.block.entity.BlockEntity refs) implements BlockEntity {

    public static BlockEntity ofNullable(net.minecraft.world.level.block.entity.BlockEntity refs) {
        if (refs == null) return null;
        if (refs instanceof BaseContainerBlockEntity baseContainerBlockEntity) return new MinecraftContainerBlockEntity(baseContainerBlockEntity);
        return new MinecraftBlockEntity(refs);
    }

    @Override
    public BlockState getBlockState() {
        return MinecraftBlockState.ofNullable(refs.getBlockState());
    }

    @Override
    public BlockPosition getBlockPosition() {
        return MinecraftConvertor.toPlatformBlockPosition(refs.getBlockPos());
    }

    @Override
    public World getWorld() {
        return MinecraftWorld.ofNullable(refs.getLevel());
    }

    @Override
    public RecordTag getTag() {
        return MinecraftRecordTag.ofNullable(refs.saveWithoutMetadata(getRegistries()));
    }

    @Override
    public void setTag(RecordTag recordTag) {
        refs.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, getRegistries(), recordTag.<net.minecraft.nbt.CompoundTag>reference()));
    }

    private net.minecraft.core.RegistryAccess getRegistries() {
        return refs.getLevel() == null ? net.minecraft.core.RegistryAccess.EMPTY : refs.getLevel().registryAccess();
    }

    @Override
    public boolean onlyOpCanSetTag() {
        return refs.getType().onlyOpCanSetNbt();
    }
}
