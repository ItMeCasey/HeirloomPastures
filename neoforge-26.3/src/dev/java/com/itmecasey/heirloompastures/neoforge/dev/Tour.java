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
import net.minecraft.world.level.block.Blocks;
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
    /** Two species to a picture, the lower one in front. */
    private static final Species[][] GROUPS = {
            {Species.SHEEP, Species.CATTLE}, {Species.PIG, Species.GOAT}, {Species.MOOSHROOM, Species.HORSE},
            {Species.RABBIT, Species.CHICKEN}, {Species.SILKWORM, Species.BEE}, {Species.CARP, Species.TROUT},
            {Species.WATER_BUFFALO, Species.ALPACA}, {Species.GOOSE, Species.DEER}, {Species.DUCK, Species.TURKEY},
            {Species.QUAIL, Species.SNAIL}, {Species.CRAYFISH, null}};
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
        if ("overlay".equals(System.getenv("HEIRLOOMPASTURES_TOUR"))) {
            overlay(mc);
            return;
        }
        if ("holders".equals(System.getenv("HEIRLOOMPASTURES_TOUR"))) {
            holders(mc);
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
                mc.options.fov().set(50);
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
                            new net.minecraft.world.phys.AABB(7 * GAP - 8, y - 2, -2, 7 * GAP + 16, y + 6, 8),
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

    /** Resolves every sound event of ours to a real sound file, plays each once and quits. */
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

    private static final String[] OVERLAY = {"cow", "named_cow", "calf", "sheep", "horse", "koi", "hungry_goat", "feed", "water",
            "water_part", "nest", "incubator"};

    /** What an info overlay says for each kind of animal and care block under the crosshair. */
    private static void overlay(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (step == 0) {
            if (ticks > 60 && mc.gui.screen() == null) {
                y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                run("gamemode creative @p", "gamerule spawn_mobs false", "time set noon", "weather clear", "clear @p");
                server.execute(() -> {
                    ServerLevel level = server.overworld();
                    String[] blocks = {"feed_trough", "water_trough", "water_trough", "nesting_box", "incubator"};
                    for (int i = 0; i < blocks.length; i++) {
                        level.setBlock(new BlockPos((7 + i) * 6, y, 0), block(blocks[i]), 3);
                    }
                    var feed = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, new BlockPos(42, y, 0), null);
                    try (var transaction = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
                        feed.insert(net.neoforged.neoforge.transfer.item.ItemResource.of(Items.WHEAT), 5, transaction);
                        transaction.commit();
                    }
                    pour(level, new BlockPos(48, y, 0), 1000);
                    pour(level, new BlockPos(54, y, 0), 450);
                    fill(level, new BlockPos(60, y, 0), new String[] {"minecraft:egg", "heirloompastures:duck_egg"}, 2, 3);
                    fill(level, new BlockPos(66, y, 0), new String[] {"minecraft:egg", "heirloompastures:duck_egg"}, 2, 1);
                });
                // part of the way to hatching
                run("tick sprint 9000");
                next();
            }
            return;
        }
        if (step == 1) {
            if (ticks > 300) {
                run("time set noon");
                server.execute(() -> {
                    ServerLevel level = server.overworld();
                    String[] types = {"cow", "cow", "cow", "sheep", "horse", "salmon", "goat"};
                    for (int i = 0; i < types.length; i++) {
                        Entity animal = spawn(level, "minecraft:" + types[i], i * 6 + 0.5, 0.5, i == 5 ? 3 : 1);
                        if (i != 6) {
                            animal.setData(Pastures.DATA.get(), animal.getData(Pastures.DATA.get()).withFed(level.getGameTime()));
                        }
                        if (i == 1) {
                            animal.setCustomName(net.minecraft.network.chat.Component.literal("Bessie"));
                            ((net.minecraft.world.entity.AgeableMob) animal).setAge(6000);
                        } else if (i == 2) {
                            ((net.minecraft.world.entity.AgeableMob) animal).setBaby(true);
                        }
                    }
                });
                next();
            }
            return;
        }
        int target = (step - 2) / 2;
        if (target >= OVERLAY.length) {
            System.out.println("PASTURES-TOUR DONE");
            mc.stop();
            return;
        }
        if ((step - 2) % 2 == 0) {
            if (ticks > 4) {
                fly(mc);
                double high = target < 7 ? target == 2 || target == 5 ? 0.25 : 0.8 : 0.3;
                look(target * 6 + 0.5, y + 1.62, -2.0, target * 6 + 0.5, y + high, 0.5);
                next();
            }
        } else if (ticks > 40 && mc.levelRenderer.hasRenderedAllSections()) {
            shot(mc, "overlay_" + OVERLAY[target]);
            next();
        }
    }

    /** The animals crated for the pictures; the last is young. */
    private static final String[] CRATED = {"minecraft:cow", "minecraft:horse", "minecraft:chicken", "minecraft:sheep",
            "heirloompastures:deer", "minecraft:cod", "minecraft:rabbit", "heirloompastures:snail", "minecraft:pig"};

    /**
     * Every block and item that holds something: troughs, nesting boxes and incubators empty, partly filled and full, fed
     * the way players, pipes and hoppers fill them; then after the chunks come back, after eggs are taken, eaten and
     * hatched; then filled animal crates in the inventory, in item frames, dropped and in the hand.
     */
    private static void holders(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (step == 0) {
            if (ticks > 60 && mc.gui.screen() == null) {
                y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                mc.gui.hud.toggle();
                mc.debugEntries.setStatus(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES,
                        net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.NEVER);
                run("gamerule random_tick_speed 0", "gamerule spawn_mobs false", "time set noon", "weather clear",
                        "gamemode creative @p", "clear @p");
                server.execute(() -> {
                    ServerLevel level = server.overworld();
                    String[] rows = {"feed_trough", "water_trough", "nesting_box", "incubator"};
                    for (int row = 0; row < rows.length; row++) {
                        for (int i = 0; i < 3; i++) {
                            level.setBlock(at(row, i), block(rows[row]), 3);
                        }
                    }
                    // hoppers feed the middle and last feed troughs
                    level.setBlock(at(0, 1).above(), net.minecraft.world.level.block.Blocks.HOPPER.defaultBlockState(), 3);
                    level.setBlock(at(0, 2).above(), net.minecraft.world.level.block.Blocks.HOPPER.defaultBlockState(), 3);
                    ((net.minecraft.world.Container) level.getBlockEntity(at(0, 1).above())).setItem(0, new ItemStack(Items.WHEAT, 4));
                    ((net.minecraft.world.Container) level.getBlockEntity(at(0, 2).above())).setItem(0, new ItemStack(Items.WHEAT, 16));
                    pour(level, at(1, 1), 450);
                    pour(level, at(1, 2), 1000);
                    String[] eggs = {"minecraft:egg", "heirloompastures:blue_egg", "heirloompastures:brown_egg",
                            "heirloompastures:speckled_egg", "heirloompastures:duck_egg", "heirloompastures:quail_egg"};
                    fill(level, at(2, 1), eggs, 5, 1);
                    fill(level, at(2, 2), eggs, 6, 3);
                    fill(level, at(3, 1), eggs, 2, 1);
                    fill(level, at(3, 2), eggs, 4, 1);
                });
                next();
            }
        } else if (step == 1 && ticks > 200) {
            server.execute(() -> {
                server.overworld().removeBlock(at(0, 1).above(), false);
                server.overworld().removeBlock(at(0, 2).above(), false);
            });
            look(2.5, y + 2.6, 3.4, 2.5, y + 0.3, 0.5);
            fly(mc);
            next();
        } else if (step >= 2 && step <= 5 && ticks > 40 && mc.levelRenderer.hasRenderedAllSections()) {
            String[] names = {"hold_feed", "hold_water", "hold_nest", "hold_incubator"};
            shot(mc, names[step - 2]);
            if (step < 5) {
                int row = step - 1;
                // the incubator is looked into from between its posts, lower than the rest
                look(2.5, y + (row == 3 ? 1.5 : 2.6), row * 6 + (row == 3 ? 3.2 : 3.4), 2.5, y + 0.4, row * 6 + 0.5);
            } else {
                run("tp @p 2000.5 " + y + " 2000.5");
            }
            next();
        } else if (step == 6 && ticks > 200) {
            look(2.5, y + 2.6, 15.4, 2.5, y + 0.3, 12.5);
            fly(mc);
            next();
        } else if (step == 7 && ticks > 100 && mc.levelRenderer.hasRenderedAllSections()) {
            shot(mc, "hold_nest_reloaded");
            server.execute(() -> {
                ServerLevel level = server.overworld();
                // empty the full nest by hand, and let a hopper draw from the other
                level.getBlockState(at(2, 2)).useWithoutItem(level, server.getPlayerList().getPlayers().get(0),
                        new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at(2, 2)), net.minecraft.core.Direction.UP,
                                at(2, 2), false));
                level.setBlock(at(2, 1).below(), net.minecraft.world.level.block.Blocks.HOPPER.defaultBlockState(), 3);
                // a cow comes to eat from the full trough
                spawn(level, "minecraft:cow", 4.5, 2.5, 0);
            });
            run("clear @p");
            next();
        } else if (step == 8 && ticks > 30) {
            shot(mc, "hold_nest_taken");
            look(2.5, y + 2.6, 3.4, 2.5, y + 0.3, 0.5);
            run("tick sprint 30000");
            next();
        } else if (step == 9 && ticks > 700) {
            run("kill @e[type=!player]", "time set noon");
            next();
        } else if (step == 10 && ticks > 60) {
            shot(mc, "hold_feed_later");
            look(2.5, y + 2.6, 9.4, 2.5, y + 0.3, 6.5);
            next();
        } else if (step == 11 && ticks > 40) {
            shot(mc, "hold_water_later");
            look(2.5, y + 1.5, 21.2, 2.5, y + 0.4, 18.5);
            next();
        } else if (step == 12 && ticks > 40) {
            shot(mc, "hold_incubator_hatched");
            server.execute(() -> crates(server.overworld(), server.getPlayerList().getPlayers().get(0)));
            run("tp @p 4.5 " + y + " 33.5 180 8");
            next();
        } else if (step == 13 && ticks > 80 && mc.levelRenderer.hasRenderedAllSections()) {
            shot(mc, "crate_frames");
            next();
        } else if (step == 14 && ticks > 4) {
            mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            next();
        } else if (step == 15 && ticks > 40) {
            shot(mc, "crate_inventory");
            next();
        } else if (step == 16 && ticks > 4) {
            mc.gui.setScreen(null);
            mc.gui.hud.toggle();
            mc.player.getInventory().setSelectedSlot(0);
            run("tp @p 4.5 " + y + " 36.5 0 40");
            next();
        } else if (step == 17 && ticks > 40) {
            shot(mc, "crate_hand_and_dropped");
            next();
        } else if (step == 18 && ticks > 4) {
            System.out.println("PASTURES-TOUR DONE");
            mc.stop();
            next();
        }
    }

    private static BlockPos at(int row, int i) {
        return new BlockPos(i * 2, y, row * 6);
    }

    private static net.minecraft.world.level.block.state.BlockState block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("heirloompastures", id)).defaultBlockState();
    }

    private static void fly(Minecraft mc) {
        mc.player.getAbilities().flying = true;
        mc.player.onUpdateAbilities();
    }

    /** Water in the way a pipe gives it. */
    private static void pour(ServerLevel level, BlockPos pos, int amount) {
        var handler = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Fluid.BLOCK, pos, null);
        try (var transaction = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
            handler.insert(net.neoforged.neoforge.transfer.fluid.FluidResource.of(net.minecraft.world.level.material.Fluids.WATER),
                    amount, transaction);
            transaction.commit();
        }
    }

    private static void fill(ServerLevel level, BlockPos pos, String[] eggs, int slots, int each) {
        var container = (net.minecraft.world.level.block.entity.BlockEntity) level.getBlockEntity(pos);
        var handler = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, pos, null);
        int total = slots * each;
        for (int i = 0; i < total; i++) {
            ItemStack egg = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(eggs[(i / each) % eggs.length])));
            if (container.getBlockState().getBlock() instanceof com.itmecasey.heirloompastures.neoforge.CareBlock care
                    && care.kind() == com.itmecasey.heirloompastures.neoforge.CareBlock.Kind.NESTING_BOX) {
                // a nesting box only gives eggs out to pipes: lay them in as the box does
                try {
                    var add = container.getClass().getDeclaredMethod("addEgg", ItemStack.class, int.class);
                    add.setAccessible(true);
                    add.invoke(container, egg, 16 + (i < 15 ? 0 : 3));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            } else {
                try (var transaction = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
                    handler.insert(net.neoforged.neoforge.transfer.item.ItemResource.of(egg), 1, transaction);
                    transaction.commit();
                }
            }
        }
    }

    /** A wall of crates in item frames, a row in the inventory, one in hand and two dropped, each with its animal. */
    private static void crates(ServerLevel level, net.minecraft.server.level.ServerPlayer player) {
        ItemStack crate = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("heirloompastures:animal_crate")));
        for (int i = 0; i < CRATED.length; i++) {
            Entity animal = spawn(level, CRATED[i], 4.5, 40.5, i % 4);
            if (i == CRATED.length - 1) {
                ((net.minecraft.world.entity.AgeableMob) animal).setBaby(true);
            }
            player.getInventory().clearContent();
            player.getInventory().setItem(9, crate.copy());
            try {
                var capture = Class.forName("com.itmecasey.heirloompastures.neoforge.Husbandry").getDeclaredMethod("capture",
                        net.minecraft.world.entity.player.Player.class, ItemStack.class, Entity.class);
                capture.setAccessible(true);
                capture.invoke(null, player, player.getInventory().getItem(9), animal);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            ItemStack filled = ItemStack.EMPTY;
            for (ItemStack held : player.getInventory().getNonEquipmentItems()) {
                if (held.has(Pastures.CRATE.get())) {
                    filled = held.copy();
                }
            }
            CRATES.add(filled);
        }
        CRATES.add(crate.copy());
        player.getInventory().clearContent();
        for (int i = 0; i < CRATES.size(); i++) {
            player.getInventory().setItem(i < 9 ? i : 9 + i - 9, CRATES.get(i).copy());
            BlockPos wall = new BlockPos(2 + i % 5, y + 2 - i / 5, 29);
            level.setBlock(wall, net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState(), 3);
            var frame = new net.minecraft.world.entity.decoration.ItemFrame(level, wall.south(), net.minecraft.core.Direction.SOUTH);
            frame.setItem(CRATES.get(i).copy(), false);
            level.addFreshEntity(frame);
        }
        for (int i = 0; i < 2; i++) {
            var dropped = new net.minecraft.world.entity.item.ItemEntity(level, 4.0 + i, y, 38.0, CRATES.get(i * 4).copy());
            dropped.setDeltaMovement(0, 0, 0);
            dropped.setNeverPickUp();
            level.addFreshEntity(dropped);
        }
    }

    private static final List<ItemStack> CRATES = new java.util.ArrayList<>();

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
        // side by side, so no group stands in the back of another's picture
        int x = scene * GAP;
        boolean close = scene < GROUPS.length && small(GROUPS[scene][0]) && (GROUPS[scene][1] == null || small(GROUPS[scene][1]));
        String at = close ? (x + 3.75) + " " + (y + 1.5) + " -4.0 0 16" : (x + 3.75) + " " + (y + 2.7) + " -6.6 0 15";
        if (scene == GROUPS.length) {
            at = (x + 4.5) + " " + (y + 1.5) + " -4.5 0 25";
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

    /** A pasture's edge behind the animals: a fence, hay, flowers in the grass and trees. */
    private static void backdrop(ServerLevel level) {
        var random = net.minecraft.util.RandomSource.create(7);
        int end = GROUPS.length * GAP - 8;
        for (int x = -20; x < end; x++) {
            level.setBlock(new BlockPos(x, y, 8), Blocks.OAK_FENCE.defaultBlockState(), 3);
            for (int z = -1; z < 24; z++) {
                BlockPos at = new BlockPos(x, y, z);
                float roll = random.nextFloat();
                boolean clear = z > 4 || Math.floorMod(x + 4, GAP) > 15;
                if (level.getBlockState(at).isAir() && clear && roll < 0.24F) {
                    level.setBlock(at, (roll < 0.19F ? Blocks.SHORT_GRASS : roll < 0.205F ? Blocks.POPPY : roll < 0.225F ? Blocks.DANDELION
                            : Blocks.OXEYE_DAISY).defaultBlockState(), 2);
                }
            }
        }
        for (int g = 0; g < GROUPS.length; g++) {
            int x = g * GAP + 9;
            for (BlockPos at : new BlockPos[] {new BlockPos(x, y, 7), new BlockPos(x + 1, y, 7), new BlockPos(x, y + 1, 7)}) {
                level.setBlock(at, Blocks.HAY_BLOCK.defaultBlockState(), 3);
            }
        }
        var source = level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput();
        for (int x = -18; x < end; x += 5) {
            String tree = random.nextInt(3) == 0 ? "birch" : "oak";
            level.getServer().getCommands().performPrefixedCommand(source,
                    "place feature minecraft:" + tree + " " + (x + random.nextInt(3)) + " " + y + " " + (13 + random.nextInt(7)));
        }
    }

    private static void build(ServerLevel level) {
        backdrop(level);
        for (int g = 0; g < GROUPS.length; g++) {
            boolean close = small(GROUPS[g][0]) && (GROUPS[g][1] == null || small(GROUPS[g][1]));
            double spacing = close ? 1.5 : 2.5;
            for (int row = 0; row < 2 && GROUPS[g][row] != null; row++) {
                for (int breed = 0; breed < 4; breed++) {
                    spawn(level, GROUPS[g][row].typeId(), g * GAP + 3.75 + (1.5 - breed) * spacing, row * (close ? 1.8 : 3.2), breed);
                }
            }
        }
        // care blocks in a row, and a few young animals behind them
        int x = GROUPS.length * GAP;
        String[] blocks = {"feed_trough", "water_trough", "nesting_box", "incubator", "milking_stool", "lead_post", "salt_lick",
                "animal_crate"};
        for (int i = 0; i < blocks.length; i++) {
            level.setBlock(new BlockPos(x + 8 - i, y, 0), BuiltInRegistries.BLOCK
                    .getValue(Identifier.fromNamespaceAndPath("heirloompastures", blocks[i])).defaultBlockState(), 3);
        }
        List<String> young = List.of("minecraft:cow", "minecraft:sheep", "minecraft:pig", "heirloompastures:duck", "heirloompastures:deer");
        for (int i = 0; i < young.size(); i++) {
            if (spawn(level, young.get(i), x + 8 - i * 1.8, -2.2, 1) instanceof net.minecraft.world.entity.AgeableMob baby) {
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
