package com.itmecasey.heirloompastures.neoforge;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.neoforge.script.ScriptApi;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** The entity events Barely Core does not offer: joining the world, being clicked, having young and dropping loot. */
public final class Events {
    private record Born(AgeableMob child, Mob first, Mob second) {
    }

    private static final List<Born> BORN = new ArrayList<>();

    private Events() {
    }

    static void register() {
        // core-bypass: Core has no entity join, entity interact, breeding or drops events
        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, Events::join);
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.EntityInteract.class, Events::interact); // core-bypass: no entity interact event
        NeoForge.EVENT_BUS.addListener(BabyEntitySpawnEvent.class, Events::breed); // core-bypass: no breeding event
        NeoForge.EVENT_BUS.addListener(LivingDropsEvent.class, Events::drops); // core-bypass: no drops event
        BarelyCoreEvents.serverTick(server -> settle());
        BarelyCoreEvents.serverStopping(server -> BORN.clear());
    }

    private static void join(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide()) {
            Husbandry.assign(event.getEntity());
        }
    }

    private static void interact(PlayerInteractEvent.EntityInteract event) {
        if (!event.getEntity().isSpectator() && Husbandry.interact(event.getEntity(), event.getHand(), event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    private static void breed(BabyEntitySpawnEvent event) {
        AgeableMob child = event.getChild();
        if (child == null || Husbandry.species(child) == null) {
            return;
        }
        AnimalData a = Husbandry.assign(event.getParentA());
        AnimalData b = Husbandry.assign(event.getParentB());
        if (a == null || b == null) {
            return;
        }
        Husbandry.set(child, Husbandry.offspring(a, b, child.level().getRandom()));
        Husbandry.plainCoat(child);
        BORN.add(new Born(child, event.getParentA(), event.getParentB()));
        AnimalData born = Husbandry.data(child);
        Species species = Husbandry.species(child);
        ScriptApi.fire("born", java.util.Map.of("species", species.id(), "breed", species.breed(born.breed()), "animal", child));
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
            for (Mob parent : new Mob[] {birth.first, birth.second}) {
                if (parent instanceof AgeableMob ageable) {
                    ageable.setAge((int) Husbandry.restTicks(Husbandry.data(parent)));
                }
            }
            double twins = Settings.twinChancePerStar.get() * (first.traits().fertility() - 1);
            if (level.getRandom().nextDouble() < twins && birth.first instanceof AgeableMob mother && birth.second instanceof AgeableMob father) {
                AgeableMob twin = mother.getBreedOffspring(level, father);
                if (twin != null) {
                    twin.snapTo(mother.getX(), mother.getY(), mother.getZ(), 0.0F, 0.0F);
                    twin.setAge(grow);
                    Husbandry.set(twin, Husbandry.offspring(first, Husbandry.data(birth.second), level.getRandom()));
                    Husbandry.plainCoat(twin);
                    level.addFreshEntity(twin);
                }
            }
        }
    }

    /** A farm animal drops its extras (a loot table per species), and its meat grows with size and carries its grade. */
    private static void drops(LivingDropsEvent event) {
        LivingEntity animal = event.getEntity();
        Species species = Husbandry.species(animal);
        if (species == null || animal.isBaby() || !(animal.level() instanceof ServerLevel level)) {
            return;
        }
        AnimalData data = Husbandry.data(animal);
        if (data == null) {
            return;
        }
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, animal)
                .withParameter(LootContextParams.ORIGIN, animal.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, event.getSource()).create(LootContextParamSets.ENTITY);
        ResourceKey<LootTable> extra = ResourceKey.create(Registries.LOOT_TABLE,
                Identifier.fromNamespaceAndPath(ModInfo.ID, "extra/" + species.id()));
        for (ItemStack stack : level.getServer().reloadableRegistries().getLootTable(extra).getRandomItems(params)) {
            event.getDrops().add(new ItemEntity(level, animal.getX(), animal.getY(), animal.getZ(), stack));
        }
        int more = (int) (Settings.meatPerSizeStar.get() * (data.traits().size() - 1))
                + (species == Species.CATTLE && data.breed() == 1 || species == Species.PIG && data.breed() == 1 ? Settings.breedBonus.get() : 0);
        int grade = Husbandry.grade(animal, data);
        boolean grown = false;
        for (ItemEntity drop : event.getDrops()) {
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
    }
}
