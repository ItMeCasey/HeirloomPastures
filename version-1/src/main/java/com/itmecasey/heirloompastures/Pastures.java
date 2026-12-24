package com.itmecasey.heirloompastures;

import com.itmecasey.barelycore.api.entity.BarelyCoreEntities;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.storage.BarelyCoreStorages;
import com.itmecasey.heirloompastures.ModInfo;
import com.mojang.serialization.Codec;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.Heightmap;

/** The animals, their spawn eggs, the data they carry and the item components. */
public final class Pastures {
    public static Supplier<DataComponentType<Integer>> GRADE;
    public static Supplier<DataComponentType<Hatch>> HATCH;
    public static Supplier<DataComponentType<CompoundTag>> CRATE;
    public static Supplier<BlockEntityType<CareBlockEntity>> CARE;
    public static final Map<Species, Supplier<EntityType<HeirloomAnimal>>> ANIMALS = new EnumMap<>(Species.class);

    private Pastures() {
    }

    static void register() {
        GRADE = BarelyCoreRegistrations.register(ModInfo.ID, Registries.DATA_COMPONENT_TYPE, "grade",
                name -> DataComponentType.<Integer>builder().persistent(Codec.intRange(1, 5)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
        HATCH = BarelyCoreRegistrations.register(ModInfo.ID, Registries.DATA_COMPONENT_TYPE, "hatch",
                name -> DataComponentType.<Hatch>builder().persistent(Hatch.CODEC)
                        .networkSynchronized(ByteBufCodecs.fromCodecTrusted(Hatch.CODEC)).build());
        CRATE = BarelyCoreRegistrations.register(ModInfo.ID, Registries.DATA_COMPONENT_TYPE, "crate",
                name -> DataComponentType.<CompoundTag>builder().persistent(CompoundTag.CODEC)
                        .networkSynchronized(ByteBufCodecs.COMPOUND_TAG).build());
        CARE = BarelyCoreRegistrations.register(ModInfo.ID, Registries.BLOCK_ENTITY_TYPE, "care",
                name -> BarelyCoreRegistrations.blockEntityType(CareBlockEntity::new, Content.BLOCKS.stream().map(Supplier::get)
                        .filter(b -> b instanceof CareBlock).toArray(Block[]::new)));
        // hoppers, pipes and buckets from other mods reach the troughs, nesting box and incubator from any side
        BarelyCoreStorages.exposeItems(CARE, (care, side) -> care.items());
        BarelyCoreStorages.exposeFluids(CARE, (care, side) -> care.tank());
        for (Species species : Species.values()) {
            if (species.isOurs()) {
                animal(species);
            }
        }
    }

    private static void animal(Species species) {
        ModelShapes.Size size = ModelShapes.animal(species.id());
        Supplier<EntityType<HeirloomAnimal>> type = BarelyCoreRegistrations.register(ModInfo.ID, Registries.ENTITY_TYPE, species.id(),
                name -> build(EntityType.Builder.<HeirloomAnimal>of(HeirloomAnimal::new, MobCategory.CREATURE)
                        .sized(size.width(), size.height()).eyeHeight(size.eyeHeight()).clientTrackingRange(10), name.toString()));
        ANIMALS.put(species, type);
        BarelyCoreEntities.attributes(type, () -> HeirloomAnimal.attributes(species));
        BarelyCoreEntities.spawnPlacement(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                HeirloomAnimal::canSpawn);
        Supplier<Item> egg = BarelyCoreEntities.spawnEgg(ModInfo.ID, species.id() + "_spawn_egg", type, 0xFFFFFF, 0xFFFFFF);
        Content.ITEMS.add(egg);
    }

    /** On Fabric, Minecraft logs an error for every entity it has no data fixer for; no mod has one, and the other loaders do not check. */
    private static EntityType<HeirloomAnimal> build(EntityType.Builder<HeirloomAnimal> builder, String name) {
        boolean check = net.minecraft.SharedConstants.CHECK_DATA_FIXER_SCHEMA;
        net.minecraft.SharedConstants.CHECK_DATA_FIXER_SCHEMA = false;
        try {
            return builder.build(name);
        } finally {
            net.minecraft.SharedConstants.CHECK_DATA_FIXER_SCHEMA = check;
        }
    }
}
