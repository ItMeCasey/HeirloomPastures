package com.itmecasey.heirloompastures.neoforge;

import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.storage.BarelyCoreTank;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/** What a trough, nesting box or incubator holds, and its work on the animals around it. */
public final class CareBlockEntity extends BlockEntity {
    private int feed;
    private long filled = -1;
    /** One entry a slot; a slot a hopper emptied stays as an empty stack. */
    private final List<ItemStack> eggs = new ArrayList<>();
    private final List<Long> since = new ArrayList<>();
    /** Feed a hopper or pipe has handed a trough and it has not yet counted. */
    private ItemStack input = ItemStack.EMPTY;
    private final CareStorage items = new CareStorage(this);
    /** The water in a water trough. {@code filled} is when it last became full, which starts the time it lasts. */
    private final BarelyCoreTank tank = new BarelyCoreTank(BUCKET, fluid -> fluid == Fluids.WATER, this::setChanged);
    /** What players were last sent, so a resend only happens when something they can see changed. */
    private int sent;
    private static final int BUCKET = 1000;

    public CareBlockEntity(BlockPos pos, BlockState state) {
        super(Pastures.CARE.get(), pos, state);
    }

    public int feed() {
        return feed;
    }

    public int eggs() {
        return eggs.stream().mapToInt(ItemStack::getCount).sum();
    }

    /** One stack for each egg, slot by slot, up to the limit: what the renderer draws. */
    public List<ItemStack> shownEggs(int limit) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack egg : eggs) {
            for (int i = 0; i < egg.getCount() && out.size() < limit; i++) {
                out.add(egg);
            }
        }
        return out;
    }

    /** How full a water trough is, from 0 to 1; piped water counts before it makes up a whole bucket. */
    public float water() {
        return Math.min(1.0F, tank.getStack(0).amount() / (float) BUCKET);
    }

    /** The share of its time a full water trough has left, or -1 when it is not full. */
    public double waterLeft() {
        return filled < 0 ? -1 : Math.clamp(1 - (level.getGameTime() - filled) / (double) Settings.ticks(Settings.waterDays.get()), 0.0, 1.0);
    }

    /** An egg in the incubator and how far along it is, from 0 to 1. */
    public record Warming(ItemStack egg, double done) {
    }

    public List<Warming> warming() {
        List<Warming> out = new ArrayList<>();
        for (int i = 0; i < eggs.size(); i++) {
            if (!eggs.get(i).isEmpty()) {
                double done = (level.getGameTime() - since.get(i)) / (double) Settings.ticks(Settings.incubateDays.get());
                out.add(new Warming(eggs.get(i), Math.clamp(done, 0.0, 1.0)));
            }
        }
        return out;
    }

    /** Sends the contents to players who can see the block, if they changed. */
    void sync() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (filled >= 0 && !full()) {
            // a pipe drew water out again
            filled = -1;
            changed();
            return;
        }
        int now = 31 * (31 * feed + Float.floatToIntBits(water()));
        for (ItemStack egg : eggs) {
            now = 31 * now + (egg.isEmpty() ? 0 : 31 * ItemStack.hashItemAndComponents(egg) + egg.getCount());
        }
        if (now != sent) {
            sent = now;
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    CareBlock.Kind kind() {
        return ((CareBlock) getBlockState().getBlock()).kind();
    }

    CareStorage items() {
        return kind() == CareBlock.Kind.WATER_TROUGH ? null : items;
    }

    BarelyCoreTank tank() {
        return kind() == CareBlock.Kind.WATER_TROUGH ? tank : null;
    }

    ItemStack input() {
        return input;
    }

    void setInput(ItemStack stack) {
        input = stack;
    }

    int slots() {
        return eggs.size();
    }

    ItemStack egg(int slot) {
        return slot < eggs.size() ? eggs.get(slot) : ItemStack.EMPTY;
    }

    void setEgg(int slot, ItemStack egg) {
        while (eggs.size() <= slot) {
            eggs.add(ItemStack.EMPTY);
            since.add(0L);
        }
        eggs.set(slot, egg);
        since.set(slot, level.getGameTime());
    }

    /** After a hopper or pipe moved something in or out. */
    void storageChanged() {
        if (!input.isEmpty()) {
            int taken = Math.max(0, Math.min(input.getCount(), Settings.troughCapacity.get() - feed));
            feed += taken;
            input.shrink(taken);
        }
        changed();
    }

    boolean addFeed() {
        if (feed >= Settings.troughCapacity.get()) {
            return false;
        }
        feed++;
        changed();
        return true;
    }

    private boolean full() {
        return tank.getStack(0).amount() >= BUCKET;
    }

    void fill() {
        tank.set(new BarelyCoreFluidStack(Fluids.WATER, BUCKET));
        filled = level.getGameTime();
        changed();
    }

    /** The animal an egg hatches, or null when the stack is not an egg. */
    static Hatch hatchOf(ItemStack stack) {
        Hatch hatch = stack.get(Pastures.HATCH.get());
        if (hatch != null) {
            return hatch;
        }
        if (stack.is(Items.EGG)) {
            return new Hatch("chicken", 0, Traits.WILD);
        }
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return switch (id) {
            case "brown_egg" -> new Hatch("chicken", 1, Traits.WILD);
            case "speckled_egg" -> new Hatch("chicken", 2, Traits.WILD);
            case "blue_egg" -> new Hatch("chicken", 3, Traits.WILD);
            case "duck_egg", "goose_egg", "turkey_egg", "quail_egg" -> new Hatch(id.substring(0, id.length() - 4), 0, Traits.WILD);
            default -> null;
        };
    }

    boolean addEgg(ItemStack egg, int capacity) {
        if (eggs() >= capacity) {
            return false;
        }
        boolean incubator = kind() == CareBlock.Kind.INCUBATOR;
        if (!incubator) {
            for (ItemStack held : eggs) {
                if (!held.isEmpty() && ItemStack.isSameItemSameComponents(held, egg) && held.getCount() < held.getMaxStackSize()) {
                    held.grow(1);
                    changed();
                    return true;
                }
            }
        }
        // the incubator times each egg by itself
        int slot = 0;
        while (slot < eggs.size() && !eggs.get(slot).isEmpty()) {
            slot++;
        }
        setEgg(slot, egg.copyWithCount(1));
        changed();
        return true;
    }

    List<ItemStack> takeAll() {
        List<ItemStack> out = new ArrayList<>(eggs.stream().filter(egg -> !egg.isEmpty()).toList());
        eggs.clear();
        since.clear();
        changed();
        return out;
    }

    private void changed() {
        setChanged();
        if (level == null || !(getBlockState().getBlock() instanceof CareBlock)) {
            return;
        }
        boolean holds = switch (kind()) {
            case FEED_TROUGH -> feed > 0;
            case WATER_TROUGH -> filled >= 0;
            default -> eggs() > 0;
        };
        if (getBlockState().getValue(CareBlock.STAGE) != (holds ? 1 : 0)) {
            level.setBlock(worldPosition, getBlockState().setValue(CareBlock.STAGE, holds ? 1 : 0), 3);
        }
        sync();
    }

    private List<Entity> nearby() {
        return level.getEntities((Entity) null, new AABB(worldPosition).inflate(Settings.troughRange.get()),
                e -> e.isAlive() && Husbandry.data(e) != null);
    }

    public void work() {
        long time = level.getGameTime();
        switch (kind()) {
            case FEED_TROUGH -> {
                // animals come to eat once half their time since the last feed has gone by
                long half = Settings.ticks(Settings.unfedDays.get()) / 2;
                for (Entity entity : nearby()) {
                    if (feed <= 0) {
                        break;
                    }
                    AnimalData data = Husbandry.data(entity);
                    if (Husbandry.species(entity).is(Species.Trait.FORAGES) || data.fed() >= 0 && time - data.fed() < half) {
                        continue;
                    }
                    Husbandry.feed(entity, data);
                    feed--;
                    if (level.getRandom().nextDouble() < Settings.manureChance.get()) {
                        drop(entity, "manure");
                    }
                    changed();
                }
            }
            case WATER_TROUGH -> {
                if (filled >= 0 && time - filled >= Settings.ticks(Settings.waterDays.get())) {
                    filled = -1;
                    tank.set(BarelyCoreFluidStack.EMPTY);
                    changed();
                }
                // piped water: here rather than as it arrives, so a transfer that is undone leaves no trace
                if (filled < 0 && full()) {
                    fill();
                }
            }
            case NESTING_BOX -> {
                for (Entity entity : nearby()) {
                    if (entity instanceof LivingEntity living && living.isBaby()) {
                        continue;
                    }
                    for (Species.Produce produce : Husbandry.species(entity).produce()) {
                        if (produce.kind() == Species.Kind.EGG && eggs() < Settings.nestCapacity.get()
                                && Husbandry.ready(entity, Husbandry.data(entity), produce.kind())) {
                            ItemStack laid = Husbandry.collect(entity, produce);
                            Husbandry.collected(entity, produce.kind(), laid.getItem(), laid.getCount());
                            // the whole laying goes in, even past full: a full box only stops taking more
                            for (int i = 0; i < laid.getCount(); i++) {
                                addEgg(laid, Integer.MAX_VALUE);
                            }
                        }
                    }
                }
            }
            case INCUBATOR -> {
                for (int i = eggs.size() - 1; i >= 0; i--) {
                    if (!eggs.get(i).isEmpty() && time - since.get(i) >= Settings.ticks(Settings.incubateDays.get()) && hatch(eggs.get(i))) {
                        eggs.set(i, ItemStack.EMPTY);
                        changed();
                    }
                }
            }
            default -> {
            }
        }
    }

    private void drop(Entity at, String item) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("heirloompastures", item)));
        level.addFreshEntity(new ItemEntity(level, at.getX(), at.getY() + 0.2, at.getZ(), stack));
    }

    private boolean hatch(ItemStack egg) {
        Hatch hatch = hatchOf(egg);
        Species species = hatch == null ? null : Species.byId(hatch.species());
        if (species == null) {
            return true;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.parse(species.typeId()));
        if (!(type.create((ServerLevel) level, EntitySpawnReason.BREEDING) instanceof AgeableMob young)) {
            return true;
        }
        BlockPos above = worldPosition.above();
        young.snapTo(above.getX() + 0.5, above.getY(), above.getZ() + 0.5, 0.0F, 0.0F);
        young.setAge(-(int) Settings.ticks(Settings.growDays.get()));
        RandomSource random = level.getRandom();
        AnimalData parent = AnimalData.of(hatch.breed(), hatch.traits());
        Husbandry.set(young, Husbandry.offspring(parent, parent, random));
        Husbandry.plainCoat(young);
        if (level.addFreshEntity(young)) {
            Husbandry.born(young);
        }
        level.playSound(null, worldPosition, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            eggs.forEach(egg -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), egg));
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), input);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        feed = input.getIntOr("feed", 0);
        filled = input.getLongOr("filled", -1L);
        eggs.clear();
        since.clear();
        eggs.addAll(input.read("eggs", ItemStack.CODEC.listOf()).orElse(List.of()));
        since.addAll(input.read("since", Codec.LONG.listOf()).orElse(List.of()));
        this.input = input.read("input", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        tank.load(input, "tank");
        if (filled >= 0) {
            // worlds from before the tank kept a full trough's water
            tank.set(new BarelyCoreFluidStack(Fluids.WATER, BUCKET));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("feed", feed);
        output.putLong("filled", full() ? filled : -1);
        // empty slots are not saved
        List<ItemStack> saved = new ArrayList<>();
        List<Long> times = new ArrayList<>();
        for (int i = 0; i < eggs.size(); i++) {
            if (!eggs.get(i).isEmpty()) {
                saved.add(eggs.get(i));
                times.add(since.get(i));
            }
        }
        output.store("eggs", ItemStack.CODEC.listOf(), saved);
        output.store("since", Codec.LONG.listOf(), times);
        if (!input.isEmpty()) {
            output.store("input", ItemStack.CODEC, input);
        }
        tank.save(output, "tank");
    }
}
