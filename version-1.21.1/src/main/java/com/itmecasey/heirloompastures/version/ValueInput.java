package com.itmecasey.heirloompastures.version;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.RegistryOps;

/** Saved data read the way later versions read it. */
public record ValueInput(CompoundTag tag, HolderLookup.Provider registries) {
    public <T> Optional<T> read(String key, Codec<T> codec) {
        return tag.contains(key) ? codec.parse(RegistryOps.create(NbtOps.INSTANCE, registries), tag.get(key)).result() : Optional.empty();
    }

    public long getLongOr(String key, long other) {
        return tag.contains(key) ? tag.getLong(key) : other;
    }

    public int getIntOr(String key, int other) {
        return tag.contains(key) ? tag.getInt(key) : other;
    }

    public double getDoubleOr(String key, double other) {
        return tag.contains(key) ? tag.getDouble(key) : other;
    }

    public boolean getBooleanOr(String key, boolean other) {
        return tag.contains(key) ? tag.getBoolean(key) : other;
    }

    public String getStringOr(String key, String other) {
        return tag.contains(key) ? tag.getString(key) : other;
    }
}
