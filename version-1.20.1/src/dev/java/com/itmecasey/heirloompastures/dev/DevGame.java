package com.itmecasey.heirloompastures.dev;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** What the self test needs that differs between Minecraft versions. */
final class DevGame {
    private DevGame() {
    }

    /** A dedicated Forge server reads only the game's own words; this adds the mod's, as a client has them. */
    static void translations() {
        Language before = Language.getInstance();
        if (before.has("animal.heirloompastures.cattle.hereford")) {
            return;
        }
        var mine = new HashMap<String, String>();
        try (var in = DevGame.class.getResourceAsStream("/assets/heirloompastures/lang/en_us.json")) {
            Language.loadFromJson(in, mine::put);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        Language.inject(new Language() {
            @Override
            public String getOrDefault(String key, String fallback) {
                return mine.containsKey(key) ? mine.get(key) : before.getOrDefault(key, fallback);
            }

            @Override
            public boolean has(String key) {
                return mine.containsKey(key) || before.has(key);
            }

            @Override
            public boolean isDefaultRightToLeft() {
                return before.isDefaultRightToLeft();
            }

            @Override
            public FormattedCharSequence getVisualOrder(FormattedText text) {
                return before.getVisualOrder(text);
            }
        });
    }

    static Stream<EntityType<?>> plainsCreatures(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).value().getMobSettings().getMobs(MobCategory.CREATURE).unwrap().stream()
                .map(w -> (EntityType<?>) w.type);
    }

    static Entity cow(ServerLevel level) {
        return EntityType.COW.create(level);
    }

    static List<ItemStack> drops(BlockState state, ServerLevel level, BlockPos pos) {
        return Block.getDrops(state, level, pos, null);
    }
}
