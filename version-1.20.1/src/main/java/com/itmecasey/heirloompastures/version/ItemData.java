package com.itmecasey.heirloompastures.version;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A value an item carries: a component on later versions, part of the item's tag here. */
public record ItemData<T>(String key, Codec<T> codec) {
    private static final String PREFIX = "heirloompastures:";

    public boolean has(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().contains(PREFIX + key);
    }

    public T get(ItemStack stack) {
        return has(stack) ? codec.parse(NbtOps.INSTANCE, stack.getTag().get(PREFIX + key)).result().orElse(null) : null;
    }

    public T getOrDefault(ItemStack stack, T other) {
        T value = get(stack);
        return value == null ? other : value;
    }

    public void set(ItemStack stack, T value) {
        codec.encodeStart(NbtOps.INSTANCE, value).result().ifPresent(made -> stack.getOrCreateTag().put(PREFIX + key, made));
    }

    /** The grey line under an item's name. */
    public static void lore(ItemStack stack, Component line) {
        ListTag lines = new ListTag();
        lines.add(StringTag.valueOf(Component.Serializer.toJson(line)));
        CompoundTag display = stack.getOrCreateTagElement("display");
        display.put("Lore", lines);
    }

    /** Which of the item model's looks to draw. */
    public static void look(ItemStack stack, int number) {
        stack.getOrCreateTag().putInt("CustomModelData", number);
    }
}
