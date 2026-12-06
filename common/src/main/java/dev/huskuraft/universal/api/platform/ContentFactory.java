package dev.huskuraft.universal.api.platform;

import java.util.Locale;
import java.util.Optional;

import dev.huskuraft.universal.api.core.BlockState;
import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.Items;
import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.core.StatType;
import dev.huskuraft.universal.api.core.StatTypes;
import dev.huskuraft.universal.api.core.fluid.Fluid;
import dev.huskuraft.universal.api.core.fluid.Fluids;
import dev.huskuraft.universal.api.sound.Sound;
import dev.huskuraft.universal.api.sound.Sounds;
import dev.huskuraft.universal.api.tag.InputStreamTagReader;
import dev.huskuraft.universal.api.tag.OutputStreamTagWriter;
import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.universal.api.text.Text;

public interface ContentFactory {

    static ContentFactory getInstance() {
        return PlatformLoader.getSingleton();
    }

    ResourceLocation newResourceLocation(String namespace, String path);

    Optional<Item> newOptionalItem(ResourceLocation location);

    default Item newItem(ResourceLocation location) {
        return newOptionalItem(location).orElseThrow();
    }

    ItemStack newItemStack();

    ItemStack newItemStack(Item item, int count);

    Text newText();

    Text newText(String text);

    Text newTranslatableText(String text);

    Text newTranslatableText(String text, Object... args);

    InputStreamTagReader getInputStreamTagReader();

    OutputStreamTagWriter getOutputStreamTagWriter();

    OperatingSystem getOperatingSystem();

    Sound getSound(Sounds sounds);

    default Optional<Item> getOptionalItem(Items items) {
        return newOptionalItem(ResourceLocation.of("minecraft", items.name().toLowerCase(Locale.ROOT)));
    }

    default Item getItem(Items items) {
        return getOptionalItem(items).orElseThrow();
    }

    Fluid getFluid(Fluids fluids);

    <T extends PlatformReference> StatType<T> getStatType(StatTypes statTypes);

    default boolean isItemInTag(Item item, ResourceLocation tag) {
        throw new UnsupportedOperationException("isItemInTag is not implemented for " + getClass().getName());
    }

    // the data version this game saves in, as vanilla stamps its saves (3465 for 1.20.1)
    default int getDataVersion() {
        throw new UnsupportedOperationException("getDataVersion is not implemented for " + getClass().getName());
    }

    default RecordTag saveBlockState(BlockState blockState) {
        throw new UnsupportedOperationException("saveBlockState is not implemented for " + getClass().getName());
    }

    // upgraded by vanilla's data fixer if an older Minecraft saved it; null if a newer one did
    default BlockState loadBlockState(RecordTag tag, int dataVersion) {
        throw new UnsupportedOperationException("loadBlockState is not implemented for " + getClass().getName());
    }

    // upgraded like loadBlockState, as the data of blockState's block entity
    default RecordTag upgradeBlockEntityTag(BlockState blockState, RecordTag tag, int dataVersion) {
        throw new UnsupportedOperationException("upgradeBlockEntityTag is not implemented for " + getClass().getName());
    }

}
