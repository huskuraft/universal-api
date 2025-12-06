package dev.huskuraft.universal.vanilla.tag;

import dev.huskuraft.universal.api.tag.NumericTag;

public record MinecraftNumericTag(net.minecraft.nbt.NumericTag refs) implements NumericTag {

    @Override
    public byte getId() {
        return new MinecraftTag(refs).getId();
    }

    @Override
    public String getAsString() {
        return new MinecraftTag(refs).getAsString();
    }

    @Override
    public long getAsLong() {
        return refs.asLong().get();
    }

    @Override
    public int getAsInt() {
        return refs.asInt().get();
    }

    @Override
    public short getAsShort() {
        return refs.asShort().get();
    }

    @Override
    public byte getAsByte() {
        return refs.asByte().get();
    }

    @Override
    public double getAsDouble() {
        return refs.asDouble().get();
    }

    @Override
    public float getAsFloat() {
        return refs.asFloat().get();
    }

    @Override
    public Number getAsNumber() {
        return refs.asNumber().get();
    }

}
