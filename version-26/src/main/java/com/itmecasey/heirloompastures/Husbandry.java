package com.itmecasey.heirloompastures;

import com.itmecasey.heirloompastures.compat.Mc;
import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.script.ScriptApi;
import java.util.ArrayList;
import java.util.List;
import com.itmecasey.barelycore.api.entity.BarelyCoreEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.chicken.ChickenVariants;
import net.minecraft.world.entity.animal.cow.CowVariants;
import net.minecraft.world.entity.animal.pig.PigVariants;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;

/** The care, produce and breeding of farm animals. */
public final class Husbandry {
    private static BarelyCoreEntities.Data<AnimalData> DATA;

    static void register() {
        DATA = BarelyCoreEntities.data(ModInfo.ID, "animal", AnimalData.CODEC, AnimalData.STREAM_CODEC);
    }

    private Husbandry() {
    }

    public static Species species(Entity entity) {
        return Species.of(entity.getType());
    }

    public static AnimalData data(Entity entity) {
        return DATA.get(entity);
    }

    /** The breed's own name for an animal ("Hereford Cow"), or null when it has no breed. */
    public static Component breedName(Entity entity) {
        AnimalData data = data(entity);
        Species species = data == null ? null : species(entity);
        return species == null ? null : breedName(species, data.breed());
    }

    static Component breedName(Species species, int breed) {
        return Component.translatable("animal." + ModInfo.ID + "." + species.id() + "." + species.breed(breed));
    }

    public static void set(Entity entity, AnimalData data) {
        DATA.set(entity, data);
    }

    /** Changes a farm animal's data on the server; false when there is none to change. */
    public static boolean change(Entity entity, java.util.function.UnaryOperator<AnimalData> change) {
        AnimalData data = data(entity);
        if (data == null || entity.level().isClientSide()) {
            return false;
        }
        set(entity, change.apply(data));
        return true;
    }

    /** Gives a farm animal that has none yet a breed and traits, as a wild one would have. */
    static AnimalData assign(Entity entity) {
        AnimalData data = data(entity);
        Species species = species(entity);
        if (data != null || species == null) {
            return data;
        }
        RandomSource random = entity.level().getRandom();
        int breed = random.nextDouble() < Settings.rareSpawnChance.get() ? 3 : random.nextInt(3);
        data = AnimalData.of(breed, new Traits(wildStar(random), wildStar(random), wildStar(random), wildStar(random)));
        set(entity, data);
        plainCoat(entity);
        return data;
    }

    private static int wildStar(RandomSource random) {
        return random.nextDouble() < Settings.wildStarChance.get() ? 2 : 1;
    }

    /** Our coats are drawn for vanilla's temperate models, so a breed animal takes the temperate one. */
    static void plainCoat(Entity entity) {
        var registries = entity.level().registryAccess();
        Species species = species(entity);
        if (species == Species.CATTLE) {
            entity.setComponent(DataComponents.COW_VARIANT, registries.lookupOrThrow(Registries.COW_VARIANT).getOrThrow(CowVariants.TEMPERATE));
        } else if (species == Species.PIG) {
            entity.setComponent(DataComponents.PIG_VARIANT, registries.lookupOrThrow(Registries.PIG_VARIANT).getOrThrow(PigVariants.TEMPERATE));
        } else if (species == Species.CHICKEN) {
            entity.setComponent(DataComponents.CHICKEN_VARIANT,
                    registries.lookupOrThrow(Registries.CHICKEN_VARIANT).getOrThrow(ChickenVariants.TEMPERATE));
        }
    }

    // --- care

    public static boolean hungry(Entity entity, AnimalData data) {
        Species species = species(entity);
        if (species.is(Species.Trait.FORAGES)) {
            return false;
        }
        return data.fed() < 0 || entity.level().getGameTime() - data.fed() >= Settings.ticks(Settings.unfedDays.get());
    }

    public static boolean isFeed(ItemStack stack) {
        return stack.is(TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(ModInfo.ID, "feed")));
    }

    static boolean eats(Entity entity, ItemStack stack) {
        Species species = species(entity);
        if (species.is(Species.Trait.FISH)) {
            return isFeed(stack);
        }
        return isFeed(stack) || entity instanceof Animal animal && animal.isFood(stack);
    }

    public static int happiness(Entity entity, AnimalData data) {
        Species species = species(entity);
        ServerLevel level = (ServerLevel) entity.level();
        if (hungry(entity, data)) {
            return 0;
        }
        int bonus = Settings.comfortBonus.get();
        int range = Settings.comfortRange.get();
        long time = level.getGameTime();
        BlockPos pos = entity.blockPosition();
        int happiness = Settings.baseHappiness.get() + Settings.temperamentBonus.get() * (data.traits().temperament() - 1);
        // the heightmap changes at once, where sky light takes a moment
        if (level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY() + 1) {
            happiness += bonus;
        }
        List<Entity> kin = level.getEntities(entity, entity.getBoundingBox().inflate(range), e -> e.getType() == entity.getType());
        if (!kin.isEmpty()) {
            happiness += bonus;
        }
        if (kin.stream().filter(e -> e.distanceToSqr(entity) <= 16).count() >= Settings.crowdLimit.get()) {
            happiness -= Settings.crowdPenalty.get();
        }
        boolean water = false;
        boolean salt = false;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-range, -2, -range), pos.offset(range, 2, range))) {
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof CareBlock care) {
                water |= care.kind() == CareBlock.Kind.WATER_TROUGH && state.getValue(care.stage()) > 0;
                salt |= care.kind() == CareBlock.Kind.SALT_LICK;
            }
        }
        happiness += (water ? bonus : 0) + (salt ? bonus : 0);
        if (data.groomed() >= 0 && time - data.groomed() < Settings.ticks(Settings.groomDays.get())) {
            happiness += bonus;
        }
        if (species.is(Species.Trait.HOOFED) && data.clipped() >= 0 && time - data.clipped() < Settings.ticks(Settings.clipDays.get())) {
            happiness += bonus;
        }
        return Math.clamp(happiness, 0, 100);
    }

    public static boolean happy(Entity entity, AnimalData data) {
        return happiness(entity, data) >= Settings.happyThreshold.get();
    }

    static void feed(Entity entity, AnimalData data) {
        set(entity, data.withFed(entity.level().getGameTime()));
    }

    // --- produce

    private static boolean bottled(Species.Kind kind) {
        return kind == Species.Kind.MILK || kind == Species.Kind.HONEY;
    }

    /** True when there is something to collect: it has refilled, or bottles of it are still waiting. */
    public static boolean ready(Entity entity, AnimalData data, Species.Kind kind) {
        return bottled(kind) && data.left() > 0 || refilled(entity, data, kind);
    }

    private static boolean refilled(Entity entity, AnimalData data, Species.Kind kind) {
        long last = data.given(kind);
        return !hungry(entity, data) && (last < 0 || entity.level().getGameTime() - last >= Settings.refillTicks(kind));
    }

    private static boolean adult(Entity entity) {
        return !(entity instanceof LivingEntity living) || !living.isBaby();
    }

    private static int breedSpecialty(Species species, int breed, Species.Kind kind) {
        boolean known = switch (species) {
            case CATTLE -> breed == 0 && kind == Species.Kind.MILK;
            case SHEEP -> breed == 0 && kind == Species.Kind.FIBER;
            case CHICKEN -> breed == 0 && kind == Species.Kind.EGG;
            case GOAT -> breed == 0 && kind == Species.Kind.MILK;
            case DUCK -> breed == 1 && kind == Species.Kind.EGG;
            case GOOSE -> breed == 2 && kind == Species.Kind.FEATHER;
            case QUAIL -> breed == 0 && kind == Species.Kind.EGG;
            case ALPACA -> breed == 0 && kind == Species.Kind.FIBER;
            case WATER_BUFFALO -> breed == 0 && kind == Species.Kind.MILK;
            case SILKWORM -> breed == 0 && kind == Species.Kind.SILK;
            default -> false;
        };
        // the rare coat is better at everything
        return known || breed == 3 ? Settings.breedBonus.get() : 0;
    }

    /** Stars on what an animal gives: the average of yield and size, more when it is happy. */
    static int grade(Entity entity, AnimalData data) {
        int stars = (data.traits().yield() + data.traits().size()) / 2;
        return Math.clamp(stars + (happy(entity, data) ? Settings.happyGradeBonus.get() : 0), 1, 5);
    }

    public static ItemStack graded(ItemStack stack, int grade) {
        if (grade > 1) {
            stack.set(Pastures.GRADE.get(), grade);
            stack.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("trait.heirloompastures.grade", Traits.stars(grade))
                    .withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY)))));
        }
        return stack;
    }

    private static int count(Entity entity, AnimalData data, Species.Kind kind, boolean stool) {
        RandomSource random = entity.level().getRandom();
        int count = 1 + (int) (Settings.produceStarsPerExtra.get() * (data.traits().yield() - 1))
                + breedSpecialty(species(entity), data.breed(), kind);
        if (happy(entity, data) && random.nextDouble() < Settings.happyExtraChance.get()) {
            count++;
        }
        if (stool && random.nextDouble() < Settings.stoolExtraChance.get()) {
            count++;
        }
        return count;
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    /** Honey takes after the flowers around the bee. */
    private static String honey(Entity bee) {
        BlockPos pos = bee.blockPosition();
        for (String kind : new String[] {"orchard", "lavender", "clover", "buckwheat"}) {
            TagKey<Block> tag = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(ModInfo.ID, "honey/" + kind));
            for (BlockPos at : BlockPos.betweenClosed(pos.offset(-5, -3, -5), pos.offset(5, 3, 5))) {
                if (bee.level().getBlockState(at).is(tag)) {
                    return ModInfo.ID + ":" + kind + "_honey";
                }
            }
        }
        return ModInfo.ID + ":wildflower_honey";
    }

    private static boolean nearStool(Entity entity) {
        BlockPos pos = entity.blockPosition();
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) {
            if (entity.level().getBlockState(at).getBlock() instanceof CareBlock care && care.kind() == CareBlock.Kind.MILKING_STOOL) {
                return true;
            }
        }
        return false;
    }

    /**
     * The stack one collection gives: a new yield once it has refilled, plus any bottles still waiting. Marks the animal as
     * having given it; the caller reports it to scripts with what it actually handed over.
     */
    static ItemStack collect(Entity entity, Species.Produce produce) {
        AnimalData data = data(entity);
        Species species = species(entity);
        Species.Kind kind = produce.kind();
        String id = species == Species.BEE ? honey(entity) : produce.item(data.breed());
        int grade = grade(entity, data);
        int count = bottled(kind) ? data.left() : 0;
        if (refilled(entity, data, kind)) {
            count += count(entity, data, kind, kind == Species.Kind.MILK && nearStool(entity));
            data = data.withGiven(kind, entity.level().getGameTime());
        }
        // a pail holds the whole fresh milking in one; bottles already waiting stay for bottles
        ItemStack stack = new ItemStack(item(id), produce.tool() == Species.Tool.PAIL ? 1 : count);
        set(entity, bottled(kind) && produce.tool() != Species.Tool.PAIL ? data.withLeft(0) : data);
        if (kind == Species.Kind.EGG) {
            stack.set(Pastures.HATCH.get(), new Hatch(species.id(), data.breed(), data.traits()));
        }
        return graded(stack, grade);
    }

    /** Tells scripts what an animal has just given. */
    static void collected(Entity entity, Species.Kind kind, Item item, int count) {
        ScriptApi.fire("collect", java.util.Map.of("species", species(entity).id(), "kind", kind.name().toLowerCase(java.util.Locale.ROOT),
                "item", BuiltInRegistries.ITEM.getKey(item).toString(), "count", count, "animal", entity));
    }

    /** Tells scripts about a young animal: bred, a twin, hatched or a fish. */
    static void born(Entity young) {
        AnimalData data = data(young);
        Species species = species(young);
        ScriptApi.fire("born", java.util.Map.of("species", species.id(), "breed", species.breed(data.breed()), "animal", young));
    }

    private static Species.Tool tool(ItemStack held) {
        if (held.isEmpty()) {
            return Species.Tool.HAND;
        }
        if (held.is(Items.SHEARS)) {
            return Species.Tool.SHEARS;
        }
        if (held.is(Items.GLASS_BOTTLE)) {
            return Species.Tool.BOTTLE;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(held.getItem());
        if (!id.getNamespace().equals(ModInfo.ID)) {
            return null;
        }
        return switch (id.getPath()) {
            case "grooming_brush" -> Species.Tool.BRUSH;
            case "empty_milk_pail" -> Species.Tool.PAIL;
            default -> null;
        };
    }

    private static void sound(Entity entity, net.minecraft.sounds.SoundEvent sound) {
        entity.level().playSound(null, entity.blockPosition(), sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
    }

    private static void give(Player player, ItemStack stack) {
        Mc.give(player, stack);
    }

    private static String held(ItemStack stack) {
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals(ModInfo.ID) ? id.getPath() : "";
    }

    /**
     * A player using an item (or an empty hand) on a farm animal. Returns true when the mod handled it, so vanilla does not
     * also act. Runs on both sides; only the server changes anything.
     */
    public static boolean interact(Player player, net.minecraft.world.InteractionHand hand, Entity target) {
        Species species = species(target);
        if (species == null || !target.isAlive()) {
            return false;
        }
        ItemStack stack = player.getItemInHand(hand);
        boolean server = !target.level().isClientSide();
        String held = held(stack);
        AnimalData data = data(target);
        if (data == null) {
            return false;
        }
        long time = target.level().getGameTime();
        switch (held) {
            case "lineage_ledger" -> {
                if (server) {
                    Ledger.open((net.minecraft.server.level.ServerPlayer) player, target, data);
                }
                return true;
            }
            case "animal_crate" -> {
                if (stack.has(Pastures.CRATE.get())) {
                    return false;
                }
                if (server) {
                    capture(player, stack, target);
                }
                return true;
            }
            case "lead_rope" -> {
                if (!(target instanceof Mob mob) || mob.isLeashed()) {
                    return false;
                }
                if (server) {
                    mob.setLeashedTo(player, true);
                    stack.consume(1, player);
                }
                return true;
            }
            case "ear_tag" -> {
                if (server && target instanceof Mob mob) {
                    mob.setPersistenceRequired();
                    mob.setCustomName(breedName(species, data.breed()).copy()
                            .append(" #" + String.format("%04d", Math.floorMod(mob.getUUID().hashCode(), 10000))));
                    stack.consume(1, player);
                }
                return true;
            }
            case "hoof_clippers" -> {
                if (!species.is(Species.Trait.HOOFED)) {
                    return false;
                }
                if (server) {
                    set(target, data.withClipped(time));
                    sound(target, Sounds.HOOF_CLIP.get());
                }
                return true;
            }
            case "prize_ribbon" -> {
                if (data.champion() || data.traits().total() < Settings.championStars.get()) {
                    return false;
                }
                if (server) {
                    set(target, data.asChampion());
                    target.setCustomName(Component.translatable("entity.heirloompastures.champion", breedName(species, data.breed())));
                    if (target instanceof Mob mob) {
                        mob.setPersistenceRequired();
                    }
                    stack.consume(1, player);
                    sound(target, SoundEvents.PLAYER_LEVELUP);
                }
                return true;
            }
            case "fishing_net" -> {
                if (species != Species.CARP && species != Species.TROUT && species != Species.CRAYFISH && species != Species.SNAIL) {
                    return false;
                }
                if (server) {
                    String id = switch (species) {
                        case CARP -> "raw_carp";
                        case TROUT -> "raw_trout";
                        case CRAYFISH -> "raw_crayfish";
                        default -> "snail";
                    };
                    give(player, graded(new ItemStack(item(ModInfo.ID + ":" + id)), grade(target, data)));
                    sound(target, SoundEvents.FISHING_BOBBER_RETRIEVE);
                    target.discard();
                }
                return true;
            }
            default -> {
            }
        }
        // feeding comes first for a hungry animal; a fed one goes on to vanilla breeding
        boolean fish = species.is(Species.Trait.FISH);
        if (eats(target, stack) && (hungry(target, data) || fish || species.is(Species.Trait.FORAGES) && isFeed(stack))) {
            if (server) {
                stack.consume(1, player);
                feed(target, data);
                sound(target, SoundEvents.GENERIC_EAT.value());
                hearts(target);
                if (fish) {
                    spawnFish((ServerLevel) target.level(), (Mob) target);
                }
            }
            return true;
        }
        if (isFeed(stack) && !hungry(target, data) && target instanceof Animal animal && !animal.isBaby() && !animal.isFood(stack)) {
            // our feed also brings fed animals together to breed
            if (animal.getAge() == 0 && animal.canFallInLove()) {
                if (server) {
                    stack.consume(1, player);
                    animal.setInLove(player);
                }
                return true;
            }
            return false;
        }
        Species.Tool tool = tool(stack);
        if (tool == null || !adult(target)) {
            return false;
        }
        if (tool == Species.Tool.BRUSH) {
            for (Species.Produce produce : species.produce()) {
                if (produce.tool() == Species.Tool.BRUSH && ready(target, data, produce.kind())) {
                    if (server) {
                        hand(player, target, produce);
                    }
                }
            }
            if (server) {
                set(target, data(target).withGroomed(time));
                sound(target, SoundEvents.BRUSH_GENERIC);
                hearts(target);
            }
            return true;
        }
        for (Species.Produce produce : species.produce()) {
            // a pail takes a fresh milking only; bottles still waiting go into bottles
            if (produce.tool() != tool || produce.item(data.breed()).isEmpty()
                    || !(tool == Species.Tool.PAIL ? refilled(target, data, produce.kind()) : ready(target, data, produce.kind()))) {
                continue;
            }
            if (produce.tool() == Species.Tool.SHEARS && target instanceof Sheep sheep) {
                // the breed's fiber comes with vanilla's wool; vanilla still does the shearing
                if (sheep.readyForShearing() && server) {
                    hand(player, target, produce);
                }
                return false;
            }
            if (server) {
                if (tool == Species.Tool.BOTTLE || tool == Species.Tool.PAIL) {
                    ItemStack result = collect(target, produce);
                    int extra = result.getCount() - 1;
                    ItemStack more = extra > 0 ? result.split(extra) : ItemStack.EMPTY;
                    Item filled = result.getItem();
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, result));
                    // further bottles need their own empty ones; the rest waits in the animal
                    int handed = 1;
                    while (handed <= extra && take(player, Items.GLASS_BOTTLE)) {
                        give(player, more.copyWithCount(1));
                        handed++;
                    }
                    if (handed <= extra) {
                        set(target, data(target).withLeft(extra + 1 - handed));
                    }
                    collected(target, produce.kind(), filled, handed);
                    sound(target, produce.kind() == Species.Kind.HONEY ? SoundEvents.BOTTLE_FILL : SoundEvents.COW_MILK);
                } else {
                    hand(player, target, produce);
                    sound(target, produce.kind() == Species.Kind.EGG ? SoundEvents.CHICKEN_EGG : SoundEvents.ITEM_PICKUP);
                }
            }
            return true;
        }
        return false;
    }

    private static void hand(Player player, Entity animal, Species.Produce produce) {
        ItemStack stack = collect(animal, produce);
        collected(animal, produce.kind(), stack.getItem(), stack.getCount());
        give(player, stack);
    }

    private static boolean take(Player player, Item item) {
        if (player.hasInfiniteMaterials()) {
            return true;
        }
        int slot = player.getInventory().findSlotMatchingItem(new ItemStack(item));
        if (slot < 0) {
            return false;
        }
        player.getInventory().removeItem(slot, 1);
        return true;
    }

    private static void hearts(Entity entity) {
        Visuals.cheer((ServerLevel) entity.level(), entity);
    }

    // --- breeding

    /** Data for the young of two animals. */
    static AnimalData offspring(AnimalData a, AnimalData b, RandomSource random) {
        double rare = Settings.rareBreedChance.get();
        int breed;
        if (a.breed() == 3 && b.breed() == 3 || random.nextDouble() < rare) {
            breed = 3;
        } else {
            breed = random.nextBoolean() ? a.breed() : b.breed();
        }
        return AnimalData.child(a, b, breed, a.traits().cross(b.traits(), random), Settings.ledgerDepth.get());
    }

    public static long restTicks(AnimalData data) {
        double cut = Settings.fertilityRestCut.get() * (data.traits().fertility() - 1);
        return Settings.ticks(Settings.breedRestDays.get() * Math.max(0.05, 1 - cut));
    }

    /** Fish do not breed in vanilla: two fed fish of a kind near each other in water have young. */
    private static void spawnFish(ServerLevel level, Mob fish) {
        AnimalData data = data(fish);
        long time = level.getGameTime();
        if (data.clipped() > time) {
            return;
        }
        for (Entity other : level.getEntities(fish, new AABB(fish.blockPosition()).inflate(6), e -> e.getType() == fish.getType())) {
            AnimalData partner = data(other);
            if (partner == null || partner.fed() < 0 || time - partner.fed() > 1200 || partner.clipped() > time) {
                continue;
            }
            if (fish.getType().create(level, EntitySpawnReason.BREEDING) instanceof Mob young) {
                young.snapTo(fish.getX(), fish.getY(), fish.getZ(), 0.0F, 0.0F);
                young.setPersistenceRequired();
                set(young, offspring(data, partner, level.getRandom()));
                if (level.addFreshEntity(young)) {
                    born(young);
                }
                // fish have no hooves, so the trim time holds their rest instead
                set(fish, data.withClipped(time + restTicks(data)));
                set(other, partner.withClipped(time + restTicks(partner)));
            }
            return;
        }
    }

    // --- crate

    private static void capture(Player player, ItemStack crates, Entity animal) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, animal.registryAccess());
        animal.saveWithoutId(output);
        CompoundTag tag = new CompoundTag();
        tag.putString("type", BuiltInRegistries.ENTITY_TYPE.getKey(animal.getType()).toString());
        tag.put("data", output.buildResult());
        ItemStack filled = crates.copyWithCount(1);
        filled.set(Pastures.CRATE.get(), tag);
        filled.set(DataComponents.MAX_STACK_SIZE, 1);
        filled.set(DataComponents.LORE, new ItemLore(List.of(animal.getDisplayName().copy()
                .withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY)))));
        crates.consume(1, player);
        animal.discard();
        give(player, filled);
    }

    static boolean release(ServerLevel level, ItemStack crate, BlockPos pos) {
        CompoundTag tag = crate.get(Pastures.CRATE.get());
        if (tag == null) {
            return false;
        }
        Identifier typeId = Identifier.tryParse(tag.getStringOr("type", "minecraft:pig"));
        if (typeId == null) {
            return false;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(typeId);
        Entity entity = type.create(level, EntitySpawnReason.BUCKET);
        if (entity == null) {
            return false;
        }
        entity.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag.getCompoundOrEmpty("data")));
        entity.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, entity.getYRot(), 0.0F);
        return level.addFreshEntity(entity);
    }
}
