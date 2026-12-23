package com.itmecasey.heirloompastures.neoforge.dev;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.config.ConfigEntry;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.neoforge.AnimalData;
import com.itmecasey.heirloompastures.neoforge.CareBlock;
import com.itmecasey.heirloompastures.neoforge.CareBlockEntity;
import com.itmecasey.heirloompastures.neoforge.Content;
import com.itmecasey.heirloompastures.neoforge.Husbandry;
import com.itmecasey.heirloompastures.neoforge.Ledger;
import com.itmecasey.heirloompastures.neoforge.Pastures;
import com.itmecasey.heirloompastures.neoforge.Sounds;
import com.itmecasey.heirloompastures.neoforge.Species;
import com.itmecasey.heirloompastures.neoforge.Traits;
import com.itmecasey.heirloompastures.neoforge.compat.LookAt;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Headless self test: runs on a real server a few ticks after startup, prints SELFTEST lines and stops the server. */
public final class SelfTest {
    private static int failures;
    private static int ticks;
    private static ServerLevel level;
    private static Player player;
    private static final int Y = 100;
    private static final Map<String, Entity> SPAWNED = new HashMap<>();
    private static Entity calfMother;
    private static Entity calfFather;

    private SelfTest() {
    }

    public static void install() {
        BarelyCoreEvents.serverStarted(server -> {
            ticks = 0;
            failures = 0;
            SPAWNED.clear();
            for (int x = -2; x <= 8; x++) {
                server.overworld().setChunkForced(x, 0, true);
                server.overworld().setChunkForced(x, 1, true);
            }
        });
        BarelyCoreEvents.serverTick(SelfTest::tick);
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        System.out.println("SELFTEST " + (ok ? "PASS " : "FAIL ") + name);
    }

    private static void tick(MinecraftServer server) {
        ticks++;
        try {
            if (ticks == 40) {
                level = server.overworld();
                player = FakePlayerFactory.getMinecraft(level);
                clear();
                registration(server);
                spawnAll();
                sounds();
                names();
                shapes();
                sizes();
                art();
            } else if (ticks == 60) {
                care();
                produce();
                blocks();
                tools();
                scripts();
                breedStart();
            } else if (ticks == 65) {
                breedCheck();
                hatchCheck();
                drops();
            } else if (ticks == 70) {
                dropCheck();
                hoppersStart();
            } else if (ticks == 210) {
                hoppersCheck();
                lookAt();
            } else if (ticks == 320) {
                check("a drained water trough is empty", level.getBlockState(WATER).getValue(CareBlock.STAGE) == 0
                        && ((CareBlockEntity) level.getBlockEntity(WATER)).water() == 0);
                // past a hundredth of a day, the shortest the incubator allows
                ((CareBlockEntity) level.getBlockEntity(INCUBATOR)).work();
                check("the incubator hatches a duckling", level.getEntities((Entity) null, new AABB(INCUBATOR).inflate(3),
                        e -> e instanceof Animal animal && animal.isBaby() && Husbandry.species(e) == Species.DUCK).size() == 1);
                check("a script hears of the hatchling " + BORN, BORN.equals(List.of("duck")));
                reset();
                System.out.println("SELFTEST DONE failures=" + failures);
                server.halt(false);
            }
        } catch (Throwable t) {
            t.printStackTrace();
            check("self test threw " + t, false);
            System.out.println("SELFTEST DONE failures=" + failures);
            server.halt(false);
        }
    }

    private static void clear() {
        level.getEntities((Entity) null, new AABB(-32, Y - 5, -8, 140, Y + 10, 32), e -> !(e instanceof Player)).forEach(Entity::discard);
        for (BlockPos pos : BlockPos.betweenClosed(-32, Y - 1, -8, 135, Y + 4, 24)) {
            level.setBlock(pos, pos.getY() == Y - 1 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
    }

    private static void config(String name, Object value) {
        for (ConfigEntry entry : BarelyCoreConfigs.entries(ModInfo.ID)) {
            if (entry.name().endsWith(name)) {
                entry.set(value == null ? entry.defaultValue() : value);
                return;
            }
        }
        check("config value " + name, false);
    }

    private static final String[] CHANGED = {"rareBreedChance", "twinChancePerStar", "manureChance", "netCatchChance", "happyExtraChance",
            "stoolExtraChance", "incubateDays", "nestCapacity"};

    private static void reset() {
        for (String name : CHANGED) {
            config(name, null);
        }
    }

    private static Entity spawn(String type, int x, int z) {
        EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(type));
        Entity entity = entityType.create(level, EntitySpawnReason.COMMAND);
        entity.snapTo(x + 0.5, Y, z + 0.5, 0.0F, 0.0F);
        entity.setNoGravity(true);
        if (entity instanceof net.minecraft.world.entity.Mob mob) {
            mob.setNoAi(true);
            mob.setPersistenceRequired();
        }
        level.addFreshEntity(entity);
        return entity;
    }

    private static void registration(MinecraftServer server) {
        check(Content.BLOCKS.size() + " blocks registered", Content.BLOCKS.size() == 8);
        check(Content.ITEMS.size() + " items registered (with 10 spawn eggs)", Content.ITEMS.size() == 76);
        check("10 new animal types registered", Pastures.ANIMALS.size() == 10);
        check("geese and quail spawn in plains", level.environmentAttributes()
                .getValue(net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS, new BlockPos(0, Y, 0))
                .getMobsToSpawn(MobCategory.CREATURE).unwrap().stream()
                .filter(w -> BuiltInRegistries.ENTITY_TYPE.getKey(w.value().type()).getNamespace().equals(ModInfo.ID)).count() == 2);
        long recipes = server.getRecipeManager().getRecipes().stream()
                .filter(r -> r.id().identifier().getNamespace().equals(ModInfo.ID)).count();
        check(recipes + " recipes loaded", recipes == 80);
        long tables = 0;
        for (var block : Content.BLOCKS) {
            tables += Block.getDrops(block.get().defaultBlockState(), level, new BlockPos(0, Y, 0), null).size();
        }
        check("every care block drops itself", tables == 8);
    }

    private static void spawnAll() {
        int i = 0;
        for (Species species : Species.values()) {
            // spread out, so companions and crowding do not muddle the checks
            SPAWNED.put(species.id(), spawn(species.typeId(), (i % 7) * 12, (i / 7) * 8));
            i++;
        }
        for (Species species : Species.values()) {
            Entity entity = SPAWNED.get(species.id());
            AnimalData data = Husbandry.data(entity);
            check(species.id() + " joins with a breed: " + (data == null ? "none" : species.breed(data.breed())),
                    data != null && data.breed() >= 0 && data.breed() <= 3);
        }
    }

    /** Every care block, in every state, is outlined and solid as one box around its model, built once. */
    private static void shapes() {
        for (var holder : Content.BLOCKS) {
            Block block = holder.get();
            String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
            var variants = asset("blockstates/" + id).getAsJsonObject("variants");
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                int stage = state.getValue(CareBlock.STAGE);
                var variant = variants.has("") ? variants.get("") : variants.get("stage=" + stage);
                String model = variant.getAsJsonObject().get("model").getAsString();
                var outline = state.getShape(level, BlockPos.ZERO);
                List<AABB> boxes = new ArrayList<>();
                for (var element : asset("models/" + model.substring(model.indexOf(':') + 1)).getAsJsonArray("elements")) {
                    var from = element.getAsJsonObject().getAsJsonArray("from");
                    var to = element.getAsJsonObject().getAsJsonArray("to");
                    boxes.add(new AABB(from.get(0).getAsDouble() / 16, from.get(1).getAsDouble() / 16, from.get(2).getAsDouble() / 16,
                            to.get(0).getAsDouble() / 16, to.get(1).getAsDouble() / 16, to.get(2).getAsDouble() / 16));
                }
                AABB around = boxes.stream().reduce(AABB::minmax).orElseThrow();
                check(id + " stage " + stage + " is one box around " + model + " (" + outline.toAabbs() + ")",
                        outline.toAabbs().equals(List.of(around)));
                check(id + " stage " + stage + " keeps its shape", outline == state.getShape(level, BlockPos.ZERO));
                check(id + " stage " + stage + " collides where it is outlined", !net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(
                        outline, state.getCollisionShape(level, BlockPos.ZERO), net.minecraft.world.phys.shapes.BooleanOp.NOT_SAME));
            }
        }
    }

    /** Every breed has its coat, grown and young, and every mooshroom its own mushrooms. */
    private static void art() {
        for (Species species : Species.values()) {
            for (int breed = 0; breed < 4; breed++) {
                String name = species.breed(breed);
                boolean young = !species.isOurs() && species != Species.CARP && species != Species.TROUT;
                check(species.id() + " " + name + " has its coat", picture(species.id() + "_" + name)
                        && (!young || picture(species.id() + "_" + name + "_baby")));
                if (species == Species.MOOSHROOM) {
                    check(name + " grows its own mushrooms", picture("mushroom_" + name)
                            && !asset("geo/mushroom/" + name).getAsJsonArray("boxes").isEmpty());
                }
            }
        }
    }

    private static boolean picture(String name) {
        return SelfTest.class.getResource("/assets/" + ModInfo.ID + "/textures/entity/" + name + ".png") != null;
    }

    /** Every animal of ours is as tall as its head, looks out of its own eyes and, young, is half of all that. */
    private static void sizes() {
        for (Species species : Species.values()) {
            if (!species.isOurs()) {
                continue;
            }
            double head = 0;
            double length = 0;
            double breadth = 16;
            for (var element : asset("geo/" + species.id()).getAsJsonArray("boxes")) {
                var box = element.getAsJsonObject();
                String part = box.get("part").getAsString();
                var at = box.getAsJsonArray("origin");
                var size = box.getAsJsonArray("size");
                if (part.equals("head") || part.equals("body") || part.equals("shell")) {
                    head = Math.max(head, (at.get(1).getAsDouble() + size.get(1).getAsDouble()) / 16);
                    breadth = Math.min(breadth, Math.min(size.get(0).getAsDouble(), size.get(2).getAsDouble()) / 16);
                }
                length = Math.max(length, (at.get(2).getAsDouble() + size.get(2).getAsDouble()) / 8);
            }
            var animal = (net.minecraft.world.entity.LivingEntity) spawn(species.typeId(), 100, 20);
            float width = animal.getBbWidth();
            float height = animal.getBbHeight();
            float eye = animal.getEyeHeight();
            check(species.id() + " has a box to see and touch", width > 0.15F && height > 0.15F);
            check(species.id() + " is " + width + " wide, " + height + " tall, eyes at " + eye,
                    height >= head - 0.001 && height <= head + 0.25 && eye > height * 0.4F && eye <= height
                            && width >= breadth && width <= Math.max(1.3, length));
            ((net.minecraft.world.entity.AgeableMob) animal).setBaby(true);
            check("a young " + species.id() + " is half the size", Math.abs(animal.getBbWidth() - width / 2) < 0.001F
                    && Math.abs(animal.getBbHeight() - height / 2) < 0.001F && Math.abs(animal.getEyeHeight() - eye / 2) < 0.001F);
            animal.discard();
        }
    }

    private static JsonObject asset(String file) {
        try (var reader = new InputStreamReader(SelfTest.class.getResourceAsStream("/assets/" + ModInfo.ID + "/" + file + ".json"),
                StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Our events are registered, each with a subtitle and clips that are in the mod or a vanilla event, and every animal of ours returns its own. */
    private static void sounds() throws Exception {
        JsonObject json;
        try (var reader = new InputStreamReader(SelfTest.class.getResourceAsStream("/assets/" + ModInfo.ID + "/sounds.json"),
                StandardCharsets.UTF_8)) {
            json = JsonParser.parseReader(reader).getAsJsonObject();
        }
        check(Sounds.ALL.size() + " sound events, the same as sounds.json", Sounds.ALL.size() == 36 && json.keySet().equals(Sounds.ALL.keySet()));
        List<String> wrong = new ArrayList<>();
        for (String path : Sounds.ALL.keySet()) {
            Identifier id = Identifier.fromNamespaceAndPath(ModInfo.ID, path);
            JsonObject entry = json.getAsJsonObject(path);
            boolean found = entry != null && !entry.getAsJsonArray("sounds").isEmpty();
            for (int i = 0; found && i < entry.getAsJsonArray("sounds").size(); i++) {
                JsonObject sound = entry.getAsJsonArray("sounds").get(i).getAsJsonObject();
                Identifier name = Identifier.parse(sound.get("name").getAsString());
                found = sound.has("type") ? BuiltInRegistries.SOUND_EVENT.containsKey(name)
                        : SelfTest.class.getResource("/assets/" + ModInfo.ID + "/sounds/" + name.getPath() + ".ogg") != null;
            }
            if (!BuiltInRegistries.SOUND_EVENT.containsKey(id) || !found
                    || net.minecraft.network.chat.Component.translatable(entry.get("subtitle").getAsString()).getString()
                            .startsWith("subtitles.")) {
                wrong.add(path);
            }
        }
        check("every sound event is registered, has its clips and has a subtitle " + wrong, wrong.isEmpty());
        for (Species species : Species.values()) {
            if (!species.isOurs()) {
                continue;
            }
            Entity animal = SPAWNED.get(species.id());
            List<Object> returned = java.util.Arrays.asList(voice(animal, "getAmbientSound"),
                    voice(animal, "getHurtSound", level.damageSources().generic()), voice(animal, "getDeathSound"),
                    voice(animal, "getStepSound"));
            List<Object> expected = new ArrayList<>();
            for (Sounds.Voice voice : Sounds.Voice.values()) {
                var event = Sounds.ALL.get(Sounds.path(species, voice));
                expected.add(event == null ? null : event.get());
            }
            check(species.id() + " has its own sounds, or none where it is silent", returned.equals(expected));
        }
    }

    private static Object voice(Entity animal, String method, Object... args) throws Exception {
        var found = args.length == 0 ? animal.getClass().getDeclaredMethod(method)
                : animal.getClass().getDeclaredMethod(method, net.minecraft.world.damagesource.DamageSource.class);
        found.setAccessible(true);
        return found.invoke(animal, args);
    }

    /** Every breed of every animal, young and saved ones too, is called by its breed; a custom name still wins. */
    private static void names() {
        List<String> wrong = new ArrayList<>();
        for (Species species : Species.values()) {
            Entity entity = spawn(species.typeId(), 100, 16);
            AnimalData was = Husbandry.data(entity);
            for (int breed = 0; breed < 4; breed++) {
                set(entity, breed, was.traits());
                String key = "animal.heirloompastures." + species.id() + "." + species.breed(breed);
                String name = entity.getName().getString();
                if (name.equals(key) || !name.equals(net.minecraft.network.chat.Component.translatable(key).getString())
                        || !entity.getDisplayName().getString().equals(name)) {
                    wrong.add(key + " = " + name);
                }
            }
            entity.discard();
        }
        check("every breed is in its animal's name " + wrong, wrong.isEmpty());
        Entity cow = spawn("minecraft:cow", 100, 16);
        set(cow, 1, Traits.WILD);
        check("a cow is a Hereford Cow: " + cow.getName().getString(), cow.getName().getString().equals("Hereford Cow"));
        ((net.minecraft.world.entity.AgeableMob) cow).setBaby(true);
        check("a calf keeps the breed in its name", cow.getName().getString().equals("Hereford Cow"));
        var saved = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess());
        cow.saveWithoutId(saved);
        Entity loaded = net.minecraft.world.entity.EntityTypes.COW.create(level, EntitySpawnReason.LOAD);
        loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,
                level.registryAccess(), saved.buildResult()));
        check("a saved cow is named by its breed when loaded", loaded.getName().getString().equals("Hereford Cow"));
        String death = level.damageSources().generic().getLocalizedDeathMessage((net.minecraft.world.entity.LivingEntity) cow).getString();
        check("a death message has the breed: " + death, death.contains("Hereford Cow"));
        cow.setCustomName(net.minecraft.network.chat.Component.literal("Bessie"));
        check("a name tag wins", cow.getName().getString().equals("Bessie"));
        cow.discard();
    }

    private static void set(Entity entity, int breed, Traits traits) {
        entity.setData(Pastures.DATA.get(), AnimalData.of(breed, traits));
    }

    private static boolean use(Entity target, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        return Husbandry.interact(player, InteractionHand.MAIN_HAND, target);
    }

    private static int has(String item) {
        Item wanted = BuiltInRegistries.ITEM.getValue(Identifier.parse(item));
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(wanted)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void empty() {
        player.getInventory().clearContent();
    }

    private static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id.contains(":") ? id : ModInfo.ID + ":" + id)));
    }

    private static void fed(Entity entity) {
        entity.setData(Pastures.DATA.get(), Husbandry.data(entity).withFed(level.getGameTime()));
    }

    private static void care() {
        empty();
        Entity cow = SPAWNED.get("cattle");
        set(cow, 0, new Traits(3, 3, 1, 1));
        check("an unfed cow is hungry and gives nothing", Husbandry.hungry(cow, Husbandry.data(cow))
                && !use(cow, stack("minecraft:glass_bottle")) && has("heirloompastures:cow_milk_bottle") == 0);
        ItemStack feed = stack("animal_feed");
        check("feeding takes one feed and the cow is no longer hungry",
                use(cow, feed) && feed.isEmpty() && !Husbandry.hungry(cow, Husbandry.data(cow)));
        int happiness = Husbandry.happiness(cow, Husbandry.data(cow));
        level.setBlock(cow.blockPosition().above(3), Blocks.STONE.defaultBlockState(), 2);
        int sheltered = Husbandry.happiness(cow, Husbandry.data(cow));
        check("shelter raises happiness (" + happiness + " to " + sheltered + ")", sheltered > happiness);
        use(cow, stack("hoof_clippers"));
        use(cow, stack("grooming_brush"));
        int groomed = Husbandry.happiness(cow, Husbandry.data(cow));
        check("brushing and trimming raise happiness (" + groomed + ")", groomed >= sheltered + 20 && Husbandry.happy(cow, Husbandry.data(cow)));
    }

    private static void produce() {
        config("happyExtraChance", 0.0);
        config("stoolExtraChance", 1.0);
        empty();
        Entity cow = SPAWNED.get("cattle");
        ItemStack bottles = stack("minecraft:glass_bottle");
        bottles.setCount(8);
        check("milking a fed cow", use(cow, bottles));
        // 1 + yield stars 3 (+1) + holstein (+1)
        int milk = has("heirloompastures:cow_milk_bottle");
        check("a yield 3 holstein gives " + milk + " bottles", milk == 3);
        ItemStack graded = find(x -> x.has(Pastures.GRADE.get()));
        check("happy milk is graded " + graded.getOrDefault(Pastures.GRADE.get(), 1) + " stars with a lore line",
                graded.getOrDefault(Pastures.GRADE.get(), 1) == 4 && graded.has(net.minecraft.core.component.DataComponents.LORE));
        check("the cow cannot be milked twice in a day", !use(cow, stack("minecraft:glass_bottle")));
        cow.setData(Pastures.DATA.get(), Husbandry.data(cow).withGiven(Species.Kind.MILK, level.getGameTime() - 24001));
        level.setBlock(cow.blockPosition().offset(1, 0, 0), block("milking_stool"), 3);
        empty();
        bottles.setCount(8);
        use(cow, bottles);
        check("beside a milking stool she gives one more", has("heirloompastures:cow_milk_bottle") == 4);
        bottles();
        config("stoolExtraChance", null);

        for (Species species : Species.values()) {
            Entity animal = SPAWNED.get(species.id());
            for (Species.Produce produce : species.produce()) {
                if (species == Species.CATTLE) {
                    continue;
                }
                int breed = species == Species.RABBIT ? 2 : 0;
                set(animal, breed, Traits.WILD);
                fed(animal);
                empty();
                ItemStack tool = switch (produce.tool()) {
                    case HAND -> ItemStack.EMPTY;
                    case SHEARS -> stack("minecraft:shears");
                    case BRUSH -> stack("grooming_brush");
                    // enough bottles for the whole milking
                    case BOTTLE -> new ItemStack(Items.GLASS_BOTTLE, 8);
                    case PAIL -> stack("empty_milk_pail");
                };
                use(animal, tool);
                String item = species == Species.BEE ? "heirloompastures:wildflower_honey" : produce.item(breed);
                check(species.id() + " gives " + item + " to " + produce.tool().name().toLowerCase(java.util.Locale.ROOT), has(item) > 0);
                check(species.id() + " then has to refill its " + produce.kind().name().toLowerCase(java.util.Locale.ROOT),
                        !Husbandry.ready(animal, Husbandry.data(animal), produce.kind()));
            }
        }
        Entity bee = SPAWNED.get("bee");
        level.setBlock(bee.blockPosition().offset(2, 0, 0), Blocks.LILAC.defaultBlockState(), 2);
        set(bee, 0, Traits.WILD);
        empty();
        use(bee, stack("minecraft:glass_bottle"));
        check("a bee by lilac gives lavender honey", has("heirloompastures:lavender_honey") > 0);
        ItemStack honey = stack("lavender_honey");
        check("honey and raw meat are food", honey.has(net.minecraft.core.component.DataComponents.FOOD)
                && stack("raw_venison").has(net.minecraft.core.component.DataComponents.FOOD));
        config("happyExtraChance", null);
        orchardHoney(bee);
        for (var milky : level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ITEM)
                .getTagOrEmpty(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                        Identifier.parse("c:drinks/milk")))) {
            ItemStack drink = new ItemStack(milky);
            check(BuiltInRegistries.ITEM.getKey(drink.getItem()) + " in the milk drinks tag can be drunk",
                    drink.has(net.minecraft.core.component.DataComponents.CONSUMABLE));
        }
    }

    /** Milk that finds no empty bottle waits in the animal; a stool is beside her and always gives its extra one. */
    private static void bottles() {
        config("stoolExtraChance", 1.0);
        Entity cow = SPAWNED.get("cattle");
        cow.setData(Pastures.DATA.get(), Husbandry.data(cow).withGiven(Species.Kind.MILK, level.getGameTime() - 24001));
        List<Object> counts = new ArrayList<>();
        com.itmecasey.heirloompastures.neoforge.script.ScriptBridges.startupScripts().on("collect", info -> counts.add(info.get("count")));
        empty();
        use(cow, stack("minecraft:glass_bottle"));
        check("one empty bottle takes one of 4 and the rest waits (" + Husbandry.data(cow).left() + ")",
                has("heirloompastures:cow_milk_bottle") == 1 && Husbandry.data(cow).left() == 3);
        check("a pail does not take the waiting bottles", !use(cow, stack("empty_milk_pail")));
        empty();
        ItemStack two = stack("minecraft:glass_bottle");
        two.setCount(2);
        use(cow, two);
        check("two more bottles take two", has("heirloompastures:cow_milk_bottle") == 2 && Husbandry.data(cow).left() == 1);
        cow.setData(Pastures.DATA.get(), Husbandry.data(cow).withGiven(Species.Kind.MILK, level.getGameTime() - 24001));
        empty();
        ItemStack eight = stack("minecraft:glass_bottle");
        eight.setCount(8);
        use(cow, eight);
        check("the next milking adds to what waited", has("heirloompastures:cow_milk_bottle") == 5 && Husbandry.data(cow).left() == 0
                && !use(cow, stack("minecraft:glass_bottle")));
        check("scripts hear what was handed over " + counts, counts.equals(List.of(1, 2, 5)));
        cow.setData(Pastures.DATA.get(), Husbandry.data(cow).withLeft(3).withGiven(Species.Kind.MILK, level.getGameTime() - 24001));
        empty();
        check("a fresh milking still goes into a pail", use(cow, stack("empty_milk_pail")) && has("heirloompastures:milk_pail") == 1);
        check("and the bottles that were waiting stay (" + Husbandry.data(cow).left() + ")", Husbandry.data(cow).left() == 3);
        empty();
        eight = stack("minecraft:glass_bottle");
        eight.setCount(8);
        use(cow, eight);
        check("they come out by bottle afterwards", has("heirloompastures:cow_milk_bottle") == 3 && Husbandry.data(cow).left() == 0);
        com.itmecasey.heirloompastures.neoforge.script.ScriptBridges.startupScripts();
    }

    /** The tag names Orchards' own fruit blocks; with Orchards installed a bee beside one gives orchard honey. */
    private static void orchardHoney(Entity bee) {
        String json;
        try (var in = SelfTest.class.getResourceAsStream("/data/heirloompastures/tags/block/honey/orchard.json")) {
            json = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        check("orchard honey lists every apple and cherry", List.of("apple_crab", "apple_green", "apple_red", "apple_russet",
                "apple_yellow", "sour_cherry", "sweet_cherry").stream().allMatch(f -> json.contains("heirloomorchards:hanging_" + f + "\"")));
        BlockPos beside = bee.blockPosition().offset(2, 0, 0);
        level.setBlock(beside, Blocks.AIR.defaultBlockState(), 2);
        for (String fruit : new String[] {"apple_red", "sweet_cherry"}) {
            var block = BuiltInRegistries.BLOCK.getOptional(Identifier.parse("heirloomorchards:hanging_" + fruit));
            if (block.isEmpty()) {
                System.out.println("SELFTEST SKIP orchard honey by " + fruit + ": Orchards is not installed");
                continue;
            }
            level.setBlock(beside, block.get().defaultBlockState(), 2 | 16);
            set(bee, 0, Traits.WILD);
            empty();
            use(bee, stack("minecraft:glass_bottle"));
            check("a bee by " + fruit + " gives orchard honey", has("heirloompastures:orchard_honey") > 0);
            level.setBlock(beside, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    private static BlockState block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(ModInfo.ID, id)).defaultBlockState();
    }

    private static CareBlockEntity place(String id, BlockPos pos) {
        level.setBlock(pos, block(id), 3);
        return (CareBlockEntity) level.getBlockEntity(pos);
    }

    private static InteractionHand click(BlockPos pos, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
        BlockState state = level.getBlockState(pos);
        var result = state.useItemOn(held, level, player, InteractionHand.MAIN_HAND, hit);
        if (result instanceof net.minecraft.world.InteractionResult.TryEmptyHandInteraction) {
            state.useWithoutItem(level, player, hit);
        }
        return InteractionHand.MAIN_HAND;
    }

    private static final BlockPos NEST = new BlockPos(100, Y, 2);
    private static final BlockPos INCUBATOR = new BlockPos(112, Y, 2);

    private static void blocks() {
        config("manureChance", 1.0);
        BlockPos troughPos = new BlockPos(90, Y, 2);
        CareBlockEntity trough = place("feed_trough", troughPos);
        ItemStack feed = stack("hay_bundle");
        feed.setCount(3);
        click(troughPos, feed);
        click(troughPos, feed);
        check("a trough takes feed by hand and shows it", trough.feed() == 2 && level.getBlockState(troughPos).getValue(CareBlock.STAGE) == 1);
        Entity goose = spawn("heirloompastures:goose", 92, 2);
        workAfterJoin(trough, goose);

        BlockPos water = new BlockPos(90, Y, 8);
        place("water_trough", water);
        click(water, stack("minecraft:water_bucket"));
        check("a water trough fills from a bucket", level.getBlockState(water).getValue(CareBlock.STAGE) == 1);

        CareBlockEntity nest = place("nesting_box", NEST);
        Entity duck = spawn("heirloompastures:duck", 102, 2);
        set(duck, 2, new Traits(1, 3, 1, 1));
        fed(duck);
        nest.work();
        check("a nesting box collects a fed duck's eggs (" + nest.eggs() + ")", nest.eggs() == 2
                && level.getBlockState(NEST).getValue(CareBlock.STAGE) == 1);
        empty();
        click(NEST, ItemStack.EMPTY);
        check("the eggs come out by hand", nest.eggs() == 0 && has("heirloompastures:duck_egg") == 2);
        ItemStack eggOfDuck = find(x -> x.has(Pastures.HATCH.get())).copy();

        config("nestCapacity", 1);
        Entity second = spawn("heirloompastures:duck", 98, 2);
        for (Entity bird : new Entity[] {duck, second}) {
            set(bird, 2, new Traits(1, 3, 1, 1));
            fed(bird);
        }
        nest.work();
        check("a nearly full nesting box keeps the whole laying (" + nest.eggs() + ")", nest.eggs() == 2);
        check("and a full one leaves the other duck its eggs", java.util.stream.Stream.of(duck, second)
                .filter(bird -> Husbandry.ready(bird, Husbandry.data(bird), Species.Kind.EGG)).count() == 1);
        duck.discard();
        second.discard();
        click(NEST, ItemStack.EMPTY);
        empty();
        config("nestCapacity", null);
        // the incubator takes the first egg the player holds
        player.getInventory().add(eggOfDuck);

        config("incubateDays", 0.01);
        CareBlockEntity incubator = place("incubator", INCUBATOR);
        ItemStack egg = find(x -> x.has(Pastures.HATCH.get()));
        click(INCUBATOR, egg);
        check("the incubator takes an egg", incubator.eggs() == 1);
    }

    private static ItemStack find(java.util.function.Predicate<ItemStack> wanted) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (wanted.test(player.getInventory().getItem(i))) {
                return player.getInventory().getItem(i);
            }
        }
        return ItemStack.EMPTY;
    }

    private static void workAfterJoin(CareBlockEntity trough, Entity goose) {
        trough.work();
        AnimalData data = Husbandry.data(goose);
        check("a trough feeds a hungry goose nearby", data != null && data.fed() >= 0 && trough.feed() == 1);
        check("and leaves manure", !level.getEntitiesOfClass(ItemEntity.class, new AABB(goose.blockPosition()).inflate(2),
                e -> e.getItem().is(stack("manure").getItem())).isEmpty());
        config("manureChance", null);
    }

    private static void tools() {
        Entity deer = SPAWNED.get("deer");
        set(deer, 3, new Traits(2, 3, 4, 5));
        empty();
        check("an ear tag names an animal", use(deer, stack("ear_tag")) && deer.getCustomName() != null);
        check("a ribbon goes to a fine animal", use(deer, stack("prize_ribbon")) && Husbandry.data(deer).champion());
        var page = Ledger.page(deer, Husbandry.data(deer));
        check("the ledger lists breed and traits (" + page.lines().size() + " lines)", page.lines().size() >= 7);

        ItemStack crate = stack("animal_crate");
        check("a crate takes an animal in", use(deer, crate) && deer.isRemoved() && has("heirloompastures:animal_crate") == 1);
        ItemStack full = find(x -> x.has(Pastures.CRATE.get()));
        BlockPos ground = new BlockPos(60, Y - 1, 20);
        player.setItemInHand(InteractionHand.MAIN_HAND, full);
        full.getItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(ground), net.minecraft.core.Direction.UP, ground, false)));
        releasedAt = ground.above();

        config("netCatchChance", 1.0);
        Entity crayfish = SPAWNED.get("crayfish");
        empty();
        check("the net picks up a crayfish", use(crayfish, stack("fishing_net")) && crayfish.isRemoved()
                && has("heirloompastures:raw_crayfish") == 1);
        config("netCatchChance", null);

        Entity alpaca = SPAWNED.get("alpaca");
        check("a lead rope leashes an animal", use(alpaca, stack("lead_rope")) && ((net.minecraft.world.entity.Mob) alpaca).isLeashed());

        Entity cod = SPAWNED.get("trout");
        Entity mate = spawn("minecraft:cod", ((int) cod.getX()) + 1, (int) cod.getZ());
        fishA = cod;
        fishB = mate;
    }

    private static BlockPos releasedAt;
    private static Entity fishA;
    private static Entity fishB;

    private static void scripts() {
        List<Object> reloaded = new ArrayList<>();
        for (int load = 0; load < 3; load++) {
            com.itmecasey.heirloompastures.neoforge.script.ScriptBridges.serverScripts().on("born", info -> reloaded.add("server"));
        }
        com.itmecasey.heirloompastures.neoforge.script.ScriptApi.fire("born", Map.of());
        check("a script reload drops the old listeners " + reloaded, reloaded.size() == 1);
        com.itmecasey.heirloompastures.neoforge.script.ScriptBridges.serverScripts();
        var api = com.itmecasey.heirloompastures.neoforge.script.ScriptBridges.startupScripts();
        Entity pig = SPAWNED.get("pig");
        check("a script reads and sets an animal", api.setBreed(pig, "tamworth") && "tamworth".equals(api.breed(pig))
                && api.setTraits(pig, 5, 4, 3, 2) && api.traits(pig).get("size") == 5 && api.feed(pig) && !api.hungry(pig));
        Entity goat = SPAWNED.get("goat");
        fed(goat);
        set(goat, 1, Traits.WILD);
        fed(goat);
        List<Object> heard = new ArrayList<>();
        api.on("born", info -> BORN.add(info.get("species")));
        api.on("collect", info -> heard.add(info.get("item")));
        use(goat, stack("minecraft:glass_bottle"));
        check("a script hears what an animal gives " + heard, heard.contains("heirloompastures:goat_milk_bottle"));
    }

    /** Species of every birth scripts heard of. */
    private static final List<Object> BORN = new ArrayList<>();

    private static final BlockPos HOPPED_TROUGH = new BlockPos(-20, Y, 4);
    private static final BlockPos SIDE_TROUGH = new BlockPos(-20, Y, 18);
    private static final BlockPos CHAIN_NEST = new BlockPos(-28, Y + 1, 12);
    private static final BlockPos WATER = new BlockPos(-12, Y, 12);

    private static net.minecraft.world.level.block.entity.HopperBlockEntity hopper(BlockPos pos, net.minecraft.core.Direction facing) {
        level.setBlock(pos, Blocks.HOPPER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.HopperBlock.FACING, facing), 3);
        return (net.minecraft.world.level.block.entity.HopperBlockEntity) level.getBlockEntity(pos);
    }

    private static int count(net.minecraft.world.Container container) {
        int count = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            count += container.getItem(i).getCount();
        }
        return count;
    }

    /** Real hoppers: into a trough from above and the side, and eggs from a nesting box on into an incubator. */
    private static void hoppersStart() {
        CareBlockEntity trough = place("feed_trough", HOPPED_TROUGH);
        ItemStack hay = stack("hay_bundle");
        hay.setCount(5);
        hopper(HOPPED_TROUGH.above(), net.minecraft.core.Direction.DOWN).setItem(0, hay);
        place("feed_trough", SIDE_TROUGH);
        var side = hopper(SIDE_TROUGH.west(), net.minecraft.core.Direction.EAST);
        side.setItem(0, new ItemStack(Items.COBBLESTONE, 3));
        side.setItem(1, new ItemStack(Items.WHEAT, 4));

        CareBlockEntity nest = place("nesting_box", CHAIN_NEST);
        Entity duck = spawn("heirloompastures:duck", CHAIN_NEST.getX() + 3, CHAIN_NEST.getZ());
        set(duck, 2, new Traits(1, 3, 1, 1));
        fed(duck);
        nest.work();
        duck.discard();
        check("a nesting box has eggs for the hopper (" + nest.eggs() + ")", nest.eggs() == 2);
        place("incubator", CHAIN_NEST.below().east());
        hopper(CHAIN_NEST.below(), net.minecraft.core.Direction.EAST);

        place("water_trough", WATER);
        var side2 = net.minecraft.core.Direction.NORTH;
        var tank = com.itmecasey.barelycore.api.compat.BarelyCoreTransfers.fluids(level, WATER, side2);
        check("a pipe finds the water trough", tank != null);
        if (tank != null) {
            var water = new com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack(net.minecraft.world.level.material.Fluids.WATER, 400);
            var lava = new com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack(net.minecraft.world.level.material.Fluids.LAVA, 1000);
            check("it takes water and nothing else", tank.insert(lava, false) == 0 && tank.insert(water, false) == 400);
            tank.insert(water, false);
            check("and no more than a bucket", tank.insert(water, false) == 200);
            ((CareBlockEntity) level.getBlockEntity(WATER)).work();
            check("a piped bucket fills the water trough", level.getBlockState(WATER).getValue(CareBlock.STAGE) == 1);
            CareBlockEntity filled = (CareBlockEntity) level.getBlockEntity(WATER);
            check("a full trough holds its bucket and takes no more", filled.water() == 1 && tank.getStack(0).amount() == 1000
                    && tank.insert(water, false) == 0);
        }
    }

    private static List<String> text(List<LookAt.Row> rows) {
        return rows.stream().map(row -> row.text().getString()).toList();
    }

    /** What info overlays say, worked out whether or not one is installed, then through each overlay that is. */
    private static void lookAt() {
        CareBlockEntity trough = (CareBlockEntity) level.getBlockEntity(HOPPED_TROUGH);
        check("a feed trough says its feed " + text(LookAt.block(trough, false)), text(LookAt.block(trough, false)).equals(List.of("Feed: 5 / 16"))
                && LookAt.block(trough, false).get(0).fraction() == 5 / 16F);
        CareBlockEntity incubator = (CareBlockEntity) level.getBlockEntity(CHAIN_NEST.below().east());
        List<String> warming = text(LookAt.block(incubator, false));
        check("an incubator says its eggs and how far each is " + warming, warming.size() == 3 && warming.get(0).equals("Eggs: 2 / 4")
                && warming.get(1).matches("Duck Egg: \\d+%"));
        CareBlockEntity nest = (CareBlockEntity) level.getBlockEntity(CHAIN_NEST);
        check("an empty nesting box says so " + text(LookAt.block(nest, false)), text(LookAt.block(nest, false)).equals(List.of("Eggs: 0 / 16")));
        CareBlockEntity water = (CareBlockEntity) level.getBlockEntity(WATER);
        List<String> left = text(LookAt.block(water, false));
        check("a full water trough says how long it lasts " + left, left.equals(List.of("Days left: 3.0")));

        Entity cow = spawn("minecraft:cow", -20, 8);
        set(cow, 1, new Traits(2, 3, 4, 5));
        List<String> hungry = text(LookAt.animal(cow));
        check("a hungry cow " + hungry, hungry.size() == 7 && hungry.contains("Hungry") && hungry.contains("Milk: not yet")
                && hungry.contains("Breeding: not yet"));
        fed(cow);
        check("a fed cow is ready to breed", text(LookAt.animal(cow)).contains("Breeding: ready"));
        cow.setCustomName(net.minecraft.network.chat.Component.literal("Bessie"));
        ((Animal) cow).setAge(600);
        List<String> named = text(LookAt.animal(cow));
        check("a fed, named and resting cow " + named, named.get(0).equals("Breed: Hereford") && named.contains("Milk: ready")
                && named.stream().noneMatch(line -> line.startsWith("Breeding")));
        ((Animal) cow).setBaby(true);
        check("a calf gives nothing yet " + text(LookAt.animal(cow)), text(LookAt.animal(cow)).stream().noneMatch(line -> line.startsWith("Milk")));
        Entity horse = spawn("minecraft:horse", -24, 8);
        check("a wild horse is not ready to breed", text(LookAt.animal(horse)).stream().noneMatch(line -> line.startsWith("Breeding")));
        check("nothing for an animal that is not ours", LookAt.animal(spawn("minecraft:wolf", -24, 12)).isEmpty());

        boolean smwti = net.neoforged.fml.ModList.get().isLoaded("smwti");
        System.out.println("SELFTEST overlays: smwti " + smwti + ", jade " + net.neoforged.fml.ModList.get().isLoaded("jade"));
        if (smwti) {
            Overlay.smwti(cow, trough);
        }

        // a pump takes the water back out
        var tank = com.itmecasey.barelycore.api.compat.BarelyCoreTransfers.fluids(level, WATER, net.minecraft.core.Direction.NORTH);
        check("a pump draws a bucket and no more", tank.extract(0, 1000, false).amount() == 1000 && tank.extract(0, 1000, false).isEmpty());
    }

    /** Only touched when Show Me What This Is is installed. */
    private static final class Overlay {
        static void smwti(Entity animal, CareBlockEntity trough) {
            var tooltip = new com.itmecasey.smwti.api.Tooltip();
            com.itmecasey.smwti.api.SmwtiApi.serverEntityProviders().forEach(provider -> provider.collect(tooltip, level, animal, false));
            com.itmecasey.smwti.api.SmwtiApi.serverBlockProviders()
                    .forEach(provider -> provider.collect(tooltip, level, trough.getBlockPos(), trough, false));
            List<String> lines = tooltip.lines().stream().map(line -> line.text().getString()).toList();
            check("SMWTI lists our lines " + lines, lines.contains("Breed: Hereford") && lines.contains("Feed: 5 / 16"));
        }
    }

    private static void hoppersCheck() {
        CareBlockEntity trough = (CareBlockEntity) level.getBlockEntity(HOPPED_TROUGH);
        check("a hopper above feeds a trough (" + trough.feed() + ")", trough.feed() == 5
                && level.getBlockState(HOPPED_TROUGH).getValue(CareBlock.STAGE) == 1);
        var side = (net.minecraft.world.level.block.entity.HopperBlockEntity) level.getBlockEntity(SIDE_TROUGH.west());
        check("a hopper at the side gives it wheat and keeps the cobblestone",
                ((CareBlockEntity) level.getBlockEntity(SIDE_TROUGH)).feed() == 4 && count(side) == 3);
        CareBlockEntity nest = (CareBlockEntity) level.getBlockEntity(CHAIN_NEST);
        CareBlockEntity incubator = (CareBlockEntity) level.getBlockEntity(CHAIN_NEST.below().east());
        check("a hopper takes eggs from the nesting box into an incubator (" + nest.eggs() + " left, " + incubator.eggs() + " warming)",
                nest.eggs() == 0 && incubator.eggs() == 2 && level.getBlockState(CHAIN_NEST).getValue(CareBlock.STAGE) == 0
                        && level.getBlockState(CHAIN_NEST.below().east()).getValue(CareBlock.STAGE) == 1);
        var under = hopper(CHAIN_NEST.below().east().below(), net.minecraft.core.Direction.DOWN);
        var pipe = com.itmecasey.barelycore.api.compat.BarelyCoreTransfers.items(level, CHAIN_NEST.below().east(),
                net.minecraft.core.Direction.DOWN);
        check("a pipe finds the incubator", pipe != null);
        check("nothing takes an egg back out of the incubator", count(under) == 0 && pipe != null
                && java.util.stream.IntStream.range(0, pipe.size()).allMatch(i -> pipe.extract(i, 1, false).isEmpty()));
    }

    private static void breedStart() {
        BORN.clear();
        List<Entity> released = level.getEntities((Entity) null, new AABB(releasedAt).inflate(1.5), e -> Husbandry.species(e) == Species.DEER);
        check("and lets it out with its breed", released.size() == 1 && Husbandry.data(released.get(0)).breed() == 3
                && Husbandry.data(released.get(0)).champion());

        use(fishB, stack("animal_feed"));
        use(fishA, stack("animal_feed"));
        List<Entity> fish = level.getEntities((Entity) null, new AABB(fishA.blockPosition()).inflate(3), e -> e.getType() == fishA.getType());
        check("two fed fish have young (" + fish.size() + ")", fish.size() == 3);
        check("a script hears of a fish born " + BORN, BORN.equals(List.of("trout")));
        BORN.clear();

        config("rareBreedChance", 0.0);
        // five fertility stars make twins certain
        config("twinChancePerStar", 0.25);
        calfMother = spawn("minecraft:cow", 40, 18);
        calfFather = spawn("minecraft:cow", 41, 18);
        set(calfMother, 1, new Traits(5, 5, 5, 5));
        set(calfFather, 1, new Traits(5, 5, 5, 5));
        ((Animal) calfMother).spawnChildFromBreeding(level, (Animal) calfFather);
    }

    private static void breedCheck() {
        List<Entity> calves = level.getEntities((Entity) null, new AABB(calfMother.blockPosition()).inflate(3),
                e -> e instanceof Animal animal && animal.isBaby());
        check("cattle breed a calf and its twin (" + calves.size() + ")", calves.size() == 2);
        check("a script hears of both " + BORN, BORN.equals(List.of("cattle", "cattle")));
        BORN.clear();
        Animal calf = (Animal) calves.get(0);
        AnimalData data = Husbandry.data(calf);
        check("the calf takes its parents' breed and traits " + data.traits(), data.breed() == 1 && data.traits().total() >= 16);
        check("the ledger remembers both parents", data.line().size() == 2);
        check("the calf takes two days to grow (" + calf.getAge() + ")", calf.getAge() < -47000);
        int rest = ((Animal) calfMother).getAge();
        check("the parents rest longer than vanilla, less for fertility (" + rest + ")", rest > 14000 && rest <= 14400);
        config("rareBreedChance", null);
        config("twinChancePerStar", null);
    }

    private static void hatchCheck() {
        CareBlockEntity incubator = (CareBlockEntity) level.getBlockEntity(INCUBATOR);
        incubator.work();
        check("an egg takes its time in the incubator", incubator.eggs() == 1);
    }

    private static void drops() {
        for (String id : new String[] {"sheep", "pig", "water_buffalo", "duck", "goat"}) {
            Species species = Species.byId(id);
            Entity animal = spawn(species.typeId(), 30 + 14 * List.of("sheep", "pig", "water_buffalo", "duck", "goat").indexOf(id), 22);
            set(animal, 0, new Traits(5, 5, 1, 1));
            VICTIMS.add(animal);
        }
        for (Entity animal : VICTIMS) {
            animal.hurtServer(level, level.damageSources().genericKill(), 1000.0F);
        }
    }

    private static final List<Entity> VICTIMS = new ArrayList<>();

    private static int dropped(Entity at, String item) {
        Item wanted = BuiltInRegistries.ITEM.getValue(Identifier.parse(item));
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(at.blockPosition()).inflate(3), e -> e.getItem().is(wanted))
                .stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static void dropCheck() {
        check("sheep drop sheepskin or nothing, and mutton", dropped(VICTIMS.get(0), "minecraft:mutton") >= 3);
        check("a water buffalo drops " + dropped(VICTIMS.get(2), "heirloompastures:raw_buffalo") + " meat, more for size",
                dropped(VICTIMS.get(2), "heirloompastures:raw_buffalo") >= 3);
        check("a duck drops duck", dropped(VICTIMS.get(3), "heirloompastures:raw_duck") >= 3);
        check("a goat drops goat", dropped(VICTIMS.get(4), "heirloompastures:raw_goat") >= 3);
        check("meat is graded", level.getEntitiesOfClass(ItemEntity.class, new AABB(VICTIMS.get(3).blockPosition()).inflate(3))
                .stream().anyMatch(e -> e.getItem().getOrDefault(Pastures.GRADE.get(), 1) == 5));
    }
}
