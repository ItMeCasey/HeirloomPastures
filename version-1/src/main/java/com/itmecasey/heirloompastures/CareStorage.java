package com.itmecasey.heirloompastures;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What hoppers and pipes see of a care block, the same on every side. A feed trough and an incubator only take things in;
 * a nesting box only gives its eggs out.
 */
final class CareStorage implements WorldlyContainer {
    private final CareBlockEntity care;

    CareStorage(CareBlockEntity care) {
        this.care = care;
    }

    private boolean trough() {
        return care.kind() == CareBlock.Kind.FEED_TROUGH;
    }

    private boolean incubator() {
        return care.kind() == CareBlock.Kind.INCUBATOR;
    }

    @Override
    public int getContainerSize() {
        return trough() ? 1 : Math.max(care.slots(), incubator() ? Settings.incubatorCapacity.get() : Settings.nestCapacity.get());
    }

    @Override
    public boolean isEmpty() {
        return trough() ? care.input().isEmpty() : care.eggs() == 0;
    }

    @Override
    public ItemStack getItem(int slot) {
        return trough() ? care.input() : care.egg(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack held = getItem(slot);
        if (held.isEmpty() || count <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = held.split(count);
        if (!CareBlockEntity.transactions) {
            setChanged();
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack held = getItem(slot);
        setItem(slot, ItemStack.EMPTY);
        return held;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (trough()) {
            care.setInput(stack.copy());
        } else {
            care.setEgg(slot, stack.copy());
        }
        if (!CareBlockEntity.transactions) {
            setChanged();
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (trough()) {
            return (Husbandry.isFeed(stack) || stack.is(Items.WHEAT)) && care.feed() < Settings.troughCapacity.get();
        }
        return incubator() && CareBlockEntity.hatchOf(stack) != null && care.egg(slot).isEmpty()
                && care.eggs() < Settings.incubatorCapacity.get();
    }

    @Override
    public int getMaxStackSize() {
        if (trough()) {
            return Math.max(0, Settings.troughCapacity.get() - care.feed());
        }
        return incubator() ? 1 : WorldlyContainer.super.getMaxStackSize();
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return Math.min(getMaxStackSize(), stack.getMaxStackSize());
    }

    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return care.kind() == CareBlock.Kind.NESTING_BOX;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        int[] slots = new int[getContainerSize()];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = i;
        }
        return slots;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return care.kind() == CareBlock.Kind.NESTING_BOX;
    }

    @Override
    public void setChanged() {
        care.storageChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return !care.isRemoved();
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < getContainerSize(); i++) {
            setItem(i, ItemStack.EMPTY);
        }
        setChanged();
    }
}
