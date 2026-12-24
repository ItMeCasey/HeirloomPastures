package com.itmecasey.heirloompastures.version;

import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.RegistryOps;

/** Saved data written the way later versions write it. */
public record ValueOutput(CompoundTag tag, HolderLookup.Provider registries) {
    public <T> void store(String key, Codec<T> codec, T value) {
        codec.encodeStart(RegistryOps.create(NbtOps.INSTANCE, registries), value).result().ifPresent(made -> tag.put(key, made));
    }

    public void putLong(String key, long value) {
        tag.putLong(key, value);
    }

    public void putInt(String key, int value) {
        tag.putInt(key, value);
    }

    public void putDouble(String key, double value) {
        tag.putDouble(key, value);
    }

    public void putBoolean(String key, boolean value) {
        tag.putBoolean(key, value);
    }

    public void putString(String key, String value) {
        tag.putString(key, value);
    }
}
