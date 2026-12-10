package dev.huskuraft.universal.vanilla.platform;

import java.util.Optional;

import com.google.auto.service.AutoService;
import com.mojang.datafixers.DSL;
import com.mojang.serialization.Dynamic;

import dev.huskuraft.universal.api.core.BlockState;
import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.core.Stat;
import dev.huskuraft.universal.api.core.StatType;
import dev.huskuraft.universal.api.core.StatTypes;
import dev.huskuraft.universal.api.core.fluid.Fluid;
import dev.huskuraft.universal.api.core.fluid.Fluids;
import dev.huskuraft.universal.api.platform.ContentFactory;
import dev.huskuraft.universal.api.platform.OperatingSystem;
import dev.huskuraft.universal.api.platform.PlatformReference;
import dev.huskuraft.universal.api.sound.Sound;
import dev.huskuraft.universal.api.sound.Sounds;
import dev.huskuraft.universal.api.tag.InputStreamTagReader;
import dev.huskuraft.universal.api.tag.OutputStreamTagWriter;
import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.universal.vanilla.core.MinecraftBlockState;
import dev.huskuraft.universal.vanilla.core.MinecraftFluid;
import dev.huskuraft.universal.vanilla.core.MinecraftItem;
import dev.huskuraft.universal.vanilla.core.MinecraftItemStack;
import dev.huskuraft.universal.vanilla.core.MinecraftResourceLocation;
import dev.huskuraft.universal.vanilla.core.MinecraftText;
import dev.huskuraft.universal.vanilla.sound.MinecraftSound;
import dev.huskuraft.universal.vanilla.tag.MinecraftRecordTag;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.level.block.EntityBlock;

@AutoService(ContentFactory.class)
public class MinecraftContentFactory implements ContentFactory {

    @Override
    public ResourceLocation newResourceLocation(String namespace, String path) {
        return new MinecraftResourceLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath(namespace, path));
    }

    @Override
    public Optional<Item> newOptionalItem(ResourceLocation location) {
        return BuiltInRegistries.ITEM.getOptional(location.<net.minecraft.resources.Identifier>reference()).map(MinecraftItem::ofNullable);
    }

    @Override
    public ItemStack newItemStack() {
        return new MinecraftItemStack(net.minecraft.world.item.ItemStack.EMPTY);
    }

    @Override
    public ItemStack newItemStack(Item item, int count) {
        return new MinecraftItemStack(new net.minecraft.world.item.ItemStack((net.minecraft.world.item.Item) item.reference(), count));
    }

    @Override
    public Text newText() {
        return new MinecraftText(Component.empty());
    }

    @Override
    public Text newText(String text) {
        return new MinecraftText(Component.literal(text));
    }

    @Override
    public Text newTranslatableText(String text) {
        return new MinecraftText(Component.translatable(text));
    }

    @Override
    public Text newTranslatableText(String text, Object... args) {
        return new MinecraftText(Component.translatable(text, args));
    }

    @Override
    public InputStreamTagReader getInputStreamTagReader() {
        return input -> new MinecraftRecordTag(NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap()));
    }

    @Override
    public OutputStreamTagWriter getOutputStreamTagWriter() {
        return (output, config) -> NbtIo.writeCompressed(config.reference(), output);
    }

    @Override
    public OperatingSystem getOperatingSystem() {
        return switch (Util.getPlatform()) {
            case LINUX -> OperatingSystem.LINUX;
            case SOLARIS -> OperatingSystem.SOLARIS;
            case WINDOWS -> OperatingSystem.WINDOWS;
            case OSX -> OperatingSystem.MACOS;
            case UNKNOWN -> OperatingSystem.UNKNOWN;
        };
    }

    @Override
    public Sound getSound(Sounds sounds) {
        var sound = switch (sounds) {
            case UI_BUTTON_CLICK -> SoundEvents.UI_BUTTON_CLICK.value();
            case UI_TOAST_IN -> SoundEvents.UI_TOAST_IN.value();
            case UI_TOAST_OUT -> SoundEvents.UI_TOAST_OUT.value();
        };
        return new MinecraftSound(sound);
    }

    @Override
    public Fluid getFluid(Fluids fluids) {
        var fluid = switch (fluids) {
            case EMPTY -> net.minecraft.world.level.material.Fluids.EMPTY;
            // 26.4 keeps flowing water and lava as states of the source fluid
            case FLOWING_WATER -> net.minecraft.world.level.material.Fluids.WATER;
            case WATER -> net.minecraft.world.level.material.Fluids.WATER;
            case FLOWING_LAVA -> net.minecraft.world.level.material.Fluids.LAVA;
            case LAVA -> net.minecraft.world.level.material.Fluids.LAVA;
        };
        return MinecraftFluid.ofNullable(fluid);
    }

    @Override
    public <T extends PlatformReference> StatType<T> getStatType(StatTypes statTypes) {
        var statType = switch (statTypes) {
            case ITEM_USED -> Stats.ITEM_USED;
            case ITEM_BROKEN -> Stats.ITEM_BROKEN;
            case ITEM_PICKED_UP -> Stats.ITEM_PICKED_UP;
            case ITEM_DROPPED -> Stats.ITEM_DROPPED;
        };
        return new StatType<T>() {
            @Override
            public Stat<T> get(T value) {
                return () -> statType.get(value.reference());
            }

            @Override
            public Object refs() {
                return statType;
            }
        };
    }

    @Override
    public int getDataVersion() {
        return SharedConstants.getCurrentVersion().dataVersion().version();
    }

    @Override
    public RecordTag saveBlockState(BlockState blockState) {
        return MinecraftRecordTag.ofNullable(NbtUtils.writeBlockState(blockState.reference()));
    }

    @Override
    public BlockState loadBlockState(RecordTag tag, int dataVersion) {
        var upgraded = upgrade(References.BLOCK_STATE, tag.reference(), dataVersion);
        if (upgraded == null) {
            return null;
        }
        return MinecraftBlockState.ofNullable(NbtUtils.readBlockState(BuiltInRegistries.BLOCK, upgraded));
    }

    @Override
    public RecordTag upgradeBlockEntityTag(BlockState blockState, RecordTag tag, int dataVersion) {
        CompoundTag data = ((CompoundTag) tag.reference()).copy();
        var id = getBlockEntityId((MinecraftBlockState) blockState);
        if (id != null) {
            data.putString("id", id);
        }
        var upgraded = upgrade(References.BLOCK_ENTITY, data, dataVersion);
        if (upgraded == null) {
            return null;
        }
        upgraded.remove("id");
        return MinecraftRecordTag.ofNullable(upgraded);
    }

    private static String getBlockEntityId(MinecraftBlockState blockState) {
        if (!(blockState.refs().getBlock() instanceof EntityBlock entityBlock)) {
            return null;
        }
        var blockEntity = entityBlock.newBlockEntity(BlockPos.ZERO, blockState.refs());
        if (blockEntity == null) {
            return null;
        }
        var id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(blockEntity.getType());
        return id == null ? null : id.toString();
    }

    private CompoundTag upgrade(DSL.TypeReference type, CompoundTag tag, int dataVersion) {
        if (dataVersion > getDataVersion()) {
            return null;
        }
        if (dataVersion == getDataVersion()) {
            return tag;
        }
        try {
            var upgraded = DataFixers.getDataFixer().update(type, new Dynamic<>(NbtOps.INSTANCE, (Tag) tag), dataVersion, getDataVersion()).getValue();
            return upgraded instanceof CompoundTag compoundTag ? compoundTag : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Override
    public boolean isItemInTag(Item item, ResourceLocation tag) {
        return item.<net.minecraft.world.item.Item>reference().builtInRegistryHolder().is(TagKey.create(Registries.ITEM, tag.reference()));
    }
}
