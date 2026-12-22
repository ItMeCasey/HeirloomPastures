package com.itmecasey.heirloompastures.neoforge.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloompastures.neoforge.AnimalData;
import com.itmecasey.heirloompastures.neoforge.Ledger;
import com.itmecasey.heirloompastures.neoforge.Pastures;
import com.itmecasey.heirloompastures.neoforge.Sounds;
import com.itmecasey.heirloompastures.neoforge.Species;
import com.itmecasey.heirloompastures.neoforge.Traits;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;

/** Dev only: lines up every breed of every animal, saves screenshots and quits. */
public final class Tour {
    private static final String WORLD = "pastures_tour";
    private static final int GAP = 24;
    private static boolean loading;
    private static int step;
    private static int ticks;
    private static int y;
    /** Two species to a picture, small ones together. */
    private static final Species[][] GROUPS = {
            {Species.CATTLE, Species.SHEEP}, {Species.PIG, Species.GOAT}, {Species.HORSE, Species.MOOSHROOM},
            {Species.CHICKEN, Species.RABBIT}, {Species.BEE, Species.CARP}, {Species.TROUT, Species.CRAYFISH},
            {Species.WATER_BUFFALO, Species.ALPACA}, {Species.DEER, Species.GOOSE}, {Species.TURKEY, Species.DUCK},
            {Species.QUAIL, Species.SNAIL}, {Species.SILKWORM, null}};
    private static final int SCENES = GROUPS.length + 2;

    private Tour() {
    }

    public static void install() {
        BarelyCoreClient.tick(Tour::tick);
    }

    private static boolean small(Species species) {
        return switch (species) {
            case CHICKEN, RABBIT, BEE, CARP, TROUT, CRAYFISH, QUAIL, SNAIL, SILKWORM, DUCK, TURKEY -> true;
            default -> false;
        };
    }

    private static void tick(Minecraft mc) {
        if (!loading) {
            if (mc.gui.overlay() == null && mc.level == null && mc.gui.screen() != null && ++ticks > 20) {
                start(mc);
            }
            return;
        }
        var server = mc.getSingleplayerServer();
        if (mc.level == null || mc.player == null || server == null) {
            return;
        }
        ticks++;
        if ("sounds".equals(System.getenv("HEIRLOOMPASTURES_TOUR"))) {
            sounds(mc);
            return;
        }
        if ("viewer".equals(System.getenv("HEIRLOOMPASTURES_TOUR"))) {
            viewer(mc);
            return;
        }
        if ("names".equals(System.getenv("HEIRLOOMPASTURES_TOUR"))) {
            names(mc);
            return;
        }
        if ("shapes".equals(System.getenv("HEIRLOOMPASTURES_TOUR"))) {
            shapes(mc);
            return;
        }
        if ("ledger".equals(System.getenv("HEIRLOOMPASTURES_TOUR"))) {
            ledger(mc);
            return;
        }
        if (step == 0) {
            if (ticks > 60 && mc.gui.screen() == null) {
                y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                mc.gui.hud.toggle();
                server.execute(() -> build(server.overworld()));
                camera(0);
                next();
            }
            return;
        }
        int scene = (step - 1) / 2;
        if (scene >= SCENES) {
            System.out.println("PASTURES-TOUR DONE");
            mc.stop();
            return;
        }
        if ((step - 1) % 2 == 0) {
            if (ticks > 40 && mc.levelRenderer.hasRenderedAllSections()) {
                shot(mc, "tour_" + String.format("%02d", scene));
                next();
            }
        } else if (ticks > 4) {
            if (scene + 1 < GROUPS.length + 1) {
                camera(scene + 1);
            } else if (scene + 1 == GROUPS.length + 1) {
                server.execute(() -> {
                    var deer = server.overworld().getEntities((Entity) null,
                            new net.minecraft.world.phys.AABB(-8, y - 2, 7 * GAP - 2, 16, y + 6, 7 * GAP + 8),
                            e -> Species.of(e.getType()) == Species.DEER);
                    if (!deer.isEmpty()) {
                        var page = Ledger.page(deer.get(0), deer.get(0).getData(Pastures.DATA.get()));
                        mc.execute(() -> Ledger.show.accept(page));
                    }
                });
            }
            next();
        }
    }

    /** Resolves every sound event of ours to a real Minecraft sound, plays each once and quits. */
    private static void sounds(Minecraft mc) {
        if (ticks < 60) {
            return;
        }
        int failures = 0;
        var random = net.minecraft.util.RandomSource.create(1);
        for (var event : Sounds.ALL.values()) {
            Identifier id = event.get().location();
            var found = mc.getSoundManager().getSoundEvent(id);
            var sound = found == null ? SoundManager.EMPTY_SOUND : found.getSound(random);
            boolean ok = sound != SoundManager.EMPTY_SOUND && found.getSubtitle() != null
                    && mc.getResourceManager().getResource(sound.getPath()).isPresent();
            if (!ok) {
                failures++;
            }
            System.out.println("PASTURES-SOUND " + (ok ? "PASS " : "FAIL ") + id + (ok ? " -> " + sound.getPath().getPath()
                    + " pitch " + sound.getPitch().sample(random) + " volume " + sound.getVolume().sample(random) : ""));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(event.get(), 1.0F));
        }
        System.out.println("PASTURES-SOUND DONE count=" + Sounds.ALL.size() + " failures=" + failures);
        mc.stop();
    }

    /** Opens the husbandry pages in whichever recipe viewer the run has, takes one picture and quits. */
    private static void viewer(Minecraft mc) {
        if (step == 0 && ticks > 100 && mc.gui.screen() == null) {
            // BEI draws its pages over a container screen
            mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            var mods = net.neoforged.fml.ModList.get();
            try {
                if (mods.isLoaded("bei")) {
                    ItemStack cow = new ItemStack(Items.COW_SPAWN_EGG);
                    Class.forName("com.itmecasey.bei.client.ViewerFacade").getMethod("showRecipes", ItemStack.class, boolean.class)
                            .invoke(null, cow, true);
                } else {
                    String plugin = mods.isLoaded("roughlyenoughitems") ? "HeirloomReiPlugin" : "HeirloomJeiPlugin";
                    Class.forName("com.itmecasey.heirloompastures.neoforge.compat." + plugin).getMethod("show").invoke(null);
                }
            } catch (ReflectiveOperationException e) {
                e.printStackTrace();
                System.out.println("PASTURES-TOUR viewer failed " + e);
            }
            next();
        } else if (step == 1 && ticks > 40) {
            shot(mc, "viewer");
            next();
        } else if (step == 2 && ticks > 4) {
            System.out.println("PASTURES-TOUR DONE");
            mc.stop();
            next();
        }
    }

    /** The ledger of an animal with three generations behind it, at the top and scrolled to the end, then quits. */
    private static void ledger(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        // the chickens first: the four coats grown, then young
        if (step == 0 && ticks > 60 && mc.gui.screen() == null) {
            y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
            mc.gui.hud.toggle();
            server.execute(() -> {
                for (int breed = 0; breed < 4; breed++) {
                    spawn(server.overworld(), "minecraft:chicken", 2.3 - breed * 1.2, 4.0, breed);
                    ((net.minecraft.world.entity.AgeableMob) spawn(server.overworld(), "minecraft:chicken", 2.3 - breed * 1.2, 2.8, breed))
                            .setBaby(true);
                }
            });
            run("tp @p 0.5 " + (y + 0.2) + " 0.6 0 32", "time set noon", "weather clear");
            next();
        } else if (step == 1 && ticks > 60 && mc.levelRenderer.hasRenderedAllSections()) {
            shot(mc, "chickens");
            next();
        } else if (step == 2 && ticks > 4) {
            server.execute(() -> {
                Entity deer = spawn(server.overworld(), "heirloompastures:deer", 0.5, 4.5, 3);
                AnimalData data = deer.getData(Pastures.DATA.get());
                for (int generation = 0; generation < 3; generation++) {
                    data = AnimalData.child(data, data, 3, data.traits(), 3);
                }
                var page = Ledger.page(deer, data);
                System.out.println("PASTURES-TOUR ledger lines " + page.lines().size());
                mc.execute(() -> Ledger.show.accept(page));
            });
            next();
        } else if (step == 3 && ticks > 30) {
            shot(mc, "ledger_top");
            next();
        } else if (step == 4 && ticks > 4) {
            mc.gui.screen().mouseScrolled(mc.gui.screen().width / 2.0, mc.gui.screen().height / 2.0, 0, -100);
            next();
        } else if (step == 5 && ticks > 30) {
            shot(mc, "ledger_end");
            next();
        } else if (step == 6 && ticks > 4) {
            System.out.println("PASTURES-TOUR DONE");
            mc.stop();
            next();
        }
    }

    /**
     * Names over the animals' heads (a grown cow, a calf, a duck, a deer and a name-tagged cow), what an info overlay says
     * for the animal under the crosshair, then every block item in the inventory.
     */
    private static void names(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (step == 0 && ticks > 60 && mc.gui.screen() == null) {
            y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
            server.execute(() -> {
                ServerLevel level = server.overworld();
                spawn(level, "minecraft:cow", 4.5, 0.5, 1).setCustomNameVisible(true);
                Entity calf = spawn(level, "minecraft:cow", 2.5, 0.5, 2);
                ((net.minecraft.world.entity.AgeableMob) calf).setBaby(true);
                calf.setCustomNameVisible(true);
                spawn(level, "heirloompastures:duck", 0.5, 0.5, 0).setCustomNameVisible(true);
                spawn(level, "heirloompastures:deer", -1.5, 0.5, 0).setCustomNameVisible(true);
                Entity tagged = spawn(level, "minecraft:cow", 6.8, 0.5, 0);
                tagged.setCustomName(net.minecraft.network.chat.Component.literal("Bessie"));
                tagged.setCustomNameVisible(true);
            });
            run("gamemode creative @p", "tp @p 2.5 " + y + " -5.5 0 8", "time set noon", "weather clear");
            next();
        } else if (step == 1 && ticks > 60 && mc.levelRenderer.hasRenderedAllSections()) {
            shot(mc, "names_tags");
            next();
        } else if (step == 2 && ticks > 4) {
            run("tp @p 4.5 " + y + " -2.5 0 14");
            next();
        } else if (step == 3 && ticks > 40) {
            shot(mc, "names_overlay");
            next();
        } else if (step == 4 && ticks > 4) {
            run("gamemode survival @p", "clear @p");
            String[] items = {"feed_trough", "water_trough", "nesting_box", "incubator", "milking_stool", "lead_post", "salt_lick",
                    "animal_crate", "salt_block"};
            for (int i = 0; i < items.length; i++) {
                run("item replace entity @p hotbar." + i + " with heirloompastures:" + items[i]);
            }
            next();
        } else if (step == 5 && ticks > 30) {
            mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            next();
        } else if (step == 6 && ticks > 30) {
            shot(mc, "block_icons");
            next();
        } else if (step == 7 && ticks > 4) {
            System.out.println("PASTURES-TOUR DONE");
            mc.stop();
            next();
        }
    }

    /** Each care block state the tour looks at, so its outline is drawn: id and stage. */
    private static final String[] STATES = {"feed_trough:0", "feed_trough:1", "water_trough:0", "water_trough:1", "nesting_box:0",
            "nesting_box:1", "incubator:0", "incubator:1", "milking_stool:0", "lead_post:0", "salt_lick:0", "animal_crate:0"};

    /**
     * Every care block state under the crosshair, outlined, then every animal of ours grown and young with its hitbox and
     * eye line drawn, from the front corner and the side.
     */
    private static void shapes(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        int blocks = STATES.length;
        List<Species> ours = java.util.Arrays.stream(Species.values()).filter(Species::isOurs).toList();
        if (step == 0) {
            if (ticks > 60 && mc.gui.screen() == null) {
                y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                server.execute(() -> {
                    ServerLevel level = server.overworld();
                    for (int i = 0; i < blocks; i++) {
                        String[] state = STATES[i].split(":");
                        level.setBlock(new BlockPos(i * 6, y, 0), BuiltInRegistries.BLOCK
                                .getValue(Identifier.fromNamespaceAndPath("heirloompastures", state[0])).defaultBlockState()
                                .setValue(com.itmecasey.heirloompastures.neoforge.CareBlock.STAGE, Integer.parseInt(state[1])), 3);
                    }
                    for (int i = 0; i < ours.size(); i++) {
                        for (int young = 0; young < 2; young++) {
                            Entity animal = spawn(level, ours.get(i).typeId(), i * 8 + 0.5 + young * 1.8, 20.5, 0);
                            animal.snapTo(animal.getX(), y, animal.getZ(), 180.0F, 0.0F);
                            ((Mob) animal).setYBodyRot(180.0F);
                            ((Mob) animal).setYHeadRot(180.0F);
                            ((net.minecraft.world.entity.AgeableMob) animal).setBaby(young == 1);
                        }
                    }
                });
                run("gamemode creative @p", "time set noon", "weather clear", "clear @p");
                next();
            }
            return;
        }
        int shot = (step - 1) / 2;
        boolean aim = (step - 1) % 2 == 0;
        if (shot >= blocks + ours.size() * 2) {
            System.out.println("PASTURES-TOUR DONE");
            mc.stop();
            return;
        }
        if (aim) {
            if (ticks > 4) {
                mc.player.getAbilities().flying = true;
                mc.player.onUpdateAbilities();
                if (shot < blocks) {
                    look(shot * 6 + 1.75, y + 1.5, -1.0, shot * 6 + 0.5, y + 0.3, 0.5);
                } else {
                    mc.debugEntries.setStatus(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES,
                            net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.ALWAYS_ON);
                    int animal = (shot - blocks) / 2;
                    double x = animal * 8 + 1.4;
                    double tall = com.itmecasey.heirloompastures.neoforge.ModelShapes.animal(ours.get(animal).id()).height();
                    double far = 1.6 + tall * 1.3;
                    if ((shot - blocks) % 2 == 0) {
                        look(x - far * 0.55, y + tall + 0.6, 20.5 - far, x, y + tall * 0.4, 20.5);
                    } else {
                        look(x - far - 0.9, y + tall * 0.6, 20.5, x, y + tall * 0.45, 20.5);
                    }
                }
                next();
            }
        } else if (ticks > 30 && mc.levelRenderer.hasRenderedAllSections()) {
            String name = shot < blocks ? "shape_" + STATES[shot].replace(':', '_')
                    : "size_" + ours.get((shot - blocks) / 2).id() + "_" + (shot - blocks) % 2;
            shot(mc, name);
            next();
        }
    }

    /** Stands the player so that their eyes are at the first point, facing the second. */
    private static void look(double x, double y, double z, double atX, double atY, double atZ) {
        double dx = atX - x;
        double dy = atY - y;
        double dz = atZ - z;
        double yaw = Math.toDegrees(Math.atan2(-dx, dz));
        double pitch = -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        run("tp @p " + x + " " + (y - 1.62) + " " + z + " " + yaw + " " + pitch);
    }

    private static void camera(int scene) {
        int z = scene * GAP;
        boolean close = scene < GROUPS.length && small(GROUPS[scene][0]) && (GROUPS[scene][1] == null || small(GROUPS[scene][1]));
        String at = close ? "3.75 " + (y + 1.2) + " " + (z - 3.2) + " 0 24" : "3.75 " + (y + 3.0) + " " + (z - 6.2) + " 0 26";
        if (scene == GROUPS.length) {
            at = "4.5 " + (y + 1.5) + " " + (z - 4.5) + " 0 25";
        }
        run("tp @p " + at, "kill @e[type=item]", "time set noon", "weather clear");
    }

    private static Entity spawn(ServerLevel level, String type, double x, double z, int breed) {
        Entity entity = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(type)).create(level, EntitySpawnReason.COMMAND);
        entity.snapTo(x, y, z, 145.0F, 0.0F);
        entity.setNoGravity(true);
        entity.setSilent(true);
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setPersistenceRequired();
            mob.setYBodyRot(145.0F);
            mob.setYHeadRot(145.0F);
        }
        level.addFreshEntity(entity);
        entity.setData(Pastures.DATA.get(), AnimalData.of(breed, new Traits(2, 3, 4, 5)));
        return entity;
    }

    private static void build(ServerLevel level) {
        for (int g = 0; g < GROUPS.length; g++) {
            boolean close = small(GROUPS[g][0]) && (GROUPS[g][1] == null || small(GROUPS[g][1]));
            double spacing = close ? 1.5 : 2.5;
            for (int row = 0; row < 2 && GROUPS[g][row] != null; row++) {
                for (int breed = 0; breed < 4; breed++) {
                    spawn(level, GROUPS[g][row].typeId(), 3.75 + (1.5 - breed) * spacing, g * GAP + row * (close ? 1.8 : 3.2), breed);
                }
            }
        }
        // care blocks in a row, and a few young animals behind them
        int z = GROUPS.length * GAP;
        String[] blocks = {"feed_trough", "water_trough", "nesting_box", "incubator", "milking_stool", "lead_post", "salt_lick",
                "animal_crate"};
        for (int i = 0; i < blocks.length; i++) {
            level.setBlock(new BlockPos(8 - i, y, z), BuiltInRegistries.BLOCK
                    .getValue(Identifier.fromNamespaceAndPath("heirloompastures", blocks[i])).defaultBlockState(), 3);
        }
        List<String> young = List.of("minecraft:cow", "minecraft:sheep", "minecraft:pig", "heirloompastures:duck", "heirloompastures:deer");
        for (int i = 0; i < young.size(); i++) {
            if (spawn(level, young.get(i), 8 - i * 1.8, z - 2.2, 1) instanceof net.minecraft.world.entity.AgeableMob baby) {
                baby.setBaby(true);
            }
        }
    }

    private static void next() {
        step++;
        ticks = 0;
    }

    private static void run(String... lines) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            for (String line : lines) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), line);
            }
        });
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1,
                message -> System.out.println("PASTURES-TOUR saved " + name));
    }

    private static void start(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        LevelStorageSource source = mc.getLevelSource();
        if (source.levelExists(WORLD)) {
            try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        loading = true;
        ticks = 0;
        mc.createWorldOpenFlows().createFreshLevel(WORLD, new LevelSettings(WORLD, GameType.SPECTATOR,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
                new WorldOptions(0L, false, false), registries -> registries.lookupOrThrow(Registries.WORLD_PRESET)
                        .getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
    }
}
