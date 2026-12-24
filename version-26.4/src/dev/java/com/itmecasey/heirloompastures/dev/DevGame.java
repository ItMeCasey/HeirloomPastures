package com.itmecasey.heirloompastures.dev;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** What the self test needs that differs between Minecraft versions. */
final class DevGame {
    private DevGame() {
    }

    static Stream<EntityType<?>> plainsCreatures(ServerLevel level, BlockPos pos) {
        return level.environmentAttributes().getValue(EnvironmentAttributes.NATURAL_MOB_SPAWNS, pos)
                .getMobsToSpawn(MobCategory.CREATURE).unwrap().stream().map(w -> (EntityType<?>) w.value().type());
    }

    static Entity cow(ServerLevel level) {
        return EntityTypes.COW.create(level, EntitySpawnReason.LOAD);
    }

    static List<ItemStack> drops(BlockState state, ServerLevel level, BlockPos pos) {
        return Block.getDrops(state, level, pos, null, null, ItemStack.EMPTY);
    }
}
