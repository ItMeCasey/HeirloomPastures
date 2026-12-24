package com.itmecasey.heirloompastures.fabric;

import com.itmecasey.barelycore.api.entity.BarelyCoreEntities;
import com.itmecasey.heirloompastures.Pastures;
import com.itmecasey.heirloompastures.Species;
import java.util.List;

/** The spawns the other loaders take from their biome modifier files; keep both in step. */
final class NaturalSpawns {
    private NaturalSpawns() {
    }

    static void add() {
        add("alpaca", List.of("minecraft:meadow", "minecraft:windswept_hills", "minecraft:savanna_plateau"), 6, 2, 4);
        add("crayfish", List.of("minecraft:river", "minecraft:swamp", "minecraft:mangrove_swamp"), 6, 2, 4);
        add("deer", List.of("minecraft:forest", "minecraft:birch_forest", "minecraft:taiga", "minecraft:flower_forest"), 7, 2, 4);
        add("duck", List.of("minecraft:swamp", "minecraft:river", "minecraft:mangrove_swamp"), 8, 2, 4);
        add("goose", List.of("minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow"), 5, 2, 4);
        add("quail", List.of("minecraft:plains", "minecraft:savanna", "minecraft:savanna_plateau"), 6, 3, 5);
        add("silkworm", List.of("minecraft:forest", "minecraft:flower_forest", "minecraft:bamboo_jungle", "minecraft:cherry_grove"), 4, 2, 4);
        add("snail", List.of("minecraft:swamp", "minecraft:forest", "minecraft:dark_forest", "minecraft:flower_forest"), 4, 1, 3);
        add("turkey", List.of("minecraft:forest", "minecraft:birch_forest", "minecraft:dark_forest"), 6, 2, 4);
        add("water_buffalo", List.of("minecraft:swamp", "minecraft:mangrove_swamp", "minecraft:savanna"), 4, 2, 3);
    }

    private static void add(String id, List<String> biomes, int weight, int min, int max) {
        for (Species species : Species.values()) {
            if (species.id().equals(id)) {
                BarelyCoreEntities.naturalSpawn(Pastures.ANIMALS.get(species), biomes, weight, min, max);
            }
        }
    }
}
