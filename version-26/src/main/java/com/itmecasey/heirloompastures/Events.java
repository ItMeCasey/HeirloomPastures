package com.itmecasey.heirloompastures;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import com.itmecasey.barelycore.api.entity.BarelyCoreEntities;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * What the mod does when an animal joins the world, is clicked, has young or drops loot. Barely Core has no events for these
 * four, so each loader calls in here from its own.
 */
public final class Events {
    private record Born(AgeableMob child, Mob first, Mob second) {
    }

    private static final List<Born> BORN = new ArrayList<>();

    private Events() {
    }

    static void register() {
        Husbandry.register();
        BarelyCoreEntities.onJoin(Events::join);
        BarelyCoreEntities.onInteract(Events::interact);
        BarelyCoreEntities.onBred(Events::breed);
        BarelyCoreEntities.onDrops(Events::drops);
        BarelyCoreEvents.serverTick(server -> settle());
        BarelyCoreEvents.serverStopping(server -> BORN.clear());
    }

    /** An entity was added to a world. */
    static void join(Entity entity) {
        if (!entity.level().isClientSide()) {
            Husbandry.assign(entity);
        }
    }

    /** True when the mod handled the click, so vanilla must not also act. */
    static boolean interact(Player player, InteractionHand hand, Entity target) {
        return !player.isSpectator() && Husbandry.interact(player, hand, target);
    }

    static void breed(AgeableMob child, Mob first, Mob second) {
        if (child == null || Husbandry.species(child) == null) {
            return;
        }
        AnimalData a = Husbandry.assign(first);
        AnimalData b = Husbandry.assign(second);
        if (a == null || b == null) {
            return;
        }
        Husbandry.set(child, Husbandry.offspring(a, b, child.level().getRandom()));
        Husbandry.plainCoat(child);
        BORN.add(new Born(child, first, second));
        Husbandry.born(child);
    }

    /** Runs the tick after a birth, once vanilla has set its own ages: young grow slower and parents rest longer. */
    private static void settle() {
        if (BORN.isEmpty()) {
            return;
        }
        List<Born> born = List.copyOf(BORN);
        BORN.clear();
        for (Born birth : born) {
            if (!(birth.child.level() instanceof ServerLevel level) || !birth.child.isAlive()) {
                continue;
            }
            int grow = -(int) Settings.ticks(Settings.growDays.get());
            birth.child.setAge(grow);
            AnimalData first = Husbandry.data(birth.first);
            AnimalData second = Husbandry.data(birth.second);
            for (Mob parent : new Mob[] {birth.first, birth.second}) {
                AnimalData parentData = parent == birth.first ? first : second;
                if (parent instanceof AgeableMob ageable && parentData != null) {
                    ageable.setAge((int) Husbandry.restTicks(parentData));
                }
            }
            if (first == null || second == null) {
                continue;
            }
            double twins = Settings.twinChancePerStar.get() * (first.traits().fertility() - 1);
            if (level.getRandom().nextDouble() < twins && birth.first instanceof AgeableMob mother && birth.second instanceof AgeableMob father) {
                AgeableMob twin = mother.getBreedOffspring(level, father);
                if (twin != null) {
                    twin.snapTo(mother.getX(), mother.getY(), mother.getZ(), 0.0F, 0.0F);
                    twin.setAge(grow);
                    Husbandry.set(twin, Husbandry.offspring(first, second, level.getRandom()));
                    Husbandry.plainCoat(twin);
                    if (level.addFreshEntity(twin)) {
                        Husbandry.born(twin);
                    }
                }
            }
        }
    }

    /**
     * A farm animal drops its extras (a loot table per species), and its meat grows with size and carries its grade. Changes
     * the stacks already in {@code drops} and returns the further item entities, which the caller adds to the world.
     */
    static List<ItemEntity> drops(LivingEntity animal, DamageSource source, Collection<ItemEntity> drops) {
        Species species = Husbandry.species(animal);
        if (species == null || animal.isBaby() || !(animal.level() instanceof ServerLevel level)
                || !level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_DROPS)) {
            return List.of();
        }
        AnimalData data = Husbandry.data(animal);
        if (data == null) {
            return List.of();
        }
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, animal)
                .withParameter(LootContextParams.ORIGIN, animal.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, source).create(LootContextParamSets.ENTITY);
        ResourceKey<LootTable> extra = ResourceKey.create(Registries.LOOT_TABLE,
                Identifier.fromNamespaceAndPath(ModInfo.ID, "extra/" + species.id()));
        List<ItemEntity> added = new ArrayList<>();
        for (ItemStack stack : level.getServer().reloadableRegistries().getLootTable(extra).getRandomItems(params)) {
            added.add(new ItemEntity(level, animal.getX(), animal.getY(), animal.getZ(), stack));
        }
        int more = (int) (Settings.meatPerSizeStar.get() * (data.traits().size() - 1))
                + (species == Species.CATTLE && data.breed() == 1 || species == Species.PIG && data.breed() == 1 ? Settings.breedBonus.get() : 0);
        int grade = Husbandry.grade(animal, data);
        boolean grown = false;
        List<ItemEntity> all = new ArrayList<>(drops);
        all.addAll(added);
        for (ItemEntity drop : all) {
            ItemStack stack = drop.getItem();
            if (!stack.has(DataComponents.FOOD)) {
                continue;
            }
            if (!grown) {
                stack.grow(more);
                grown = true;
            }
            Husbandry.graded(stack, grade);
            drop.setItem(stack);
        }
        return added;
    }
}
