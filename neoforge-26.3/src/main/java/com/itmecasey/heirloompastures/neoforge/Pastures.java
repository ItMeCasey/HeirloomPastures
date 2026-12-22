package com.itmecasey.heirloompastures.neoforge;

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
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.attachment.AttachmentType;
// core-bypass: Barely Core has no entity data attachments, which vanilla animals need to carry a breed
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The animals, their spawn eggs, the data they carry and the item components. */
public final class Pastures {
    public static Supplier<AttachmentType<AnimalData>> DATA;
    public static Supplier<DataComponentType<Integer>> GRADE;
    public static Supplier<DataComponentType<Hatch>> HATCH;
    public static Supplier<DataComponentType<CompoundTag>> CRATE;
    public static Supplier<BlockEntityType<CareBlockEntity>> CARE;
    public static final Map<Species, Supplier<EntityType<HeirloomAnimal>>> ANIMALS = new EnumMap<>(Species.class);

    private Pastures() {
    }

    static void register() {
        // core-bypass: Core has no entity data attachments
        DATA = BarelyCoreRegistrations.register(ModInfo.ID, NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "animal",
                name -> AttachmentType.builder(() -> AnimalData.of(0, Traits.WILD))
                        .serialize(AnimalData.CODEC.fieldOf("animal")).sync(AnimalData.STREAM_CODEC).build());
        GRADE = BarelyCoreRegistrations.register(ModInfo.ID, Registries.DATA_COMPONENT_TYPE, "grade",
                name -> DataComponentType.<Integer>builder().persistent(Codec.intRange(1, 5)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
        HATCH = BarelyCoreRegistrations.register(ModInfo.ID, Registries.DATA_COMPONENT_TYPE, "hatch",
                name -> DataComponentType.<Hatch>builder().persistent(Hatch.CODEC)
                        .networkSynchronized(ByteBufCodecs.fromCodec(Hatch.CODEC)).build());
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
                name -> EntityType.Builder.<HeirloomAnimal>of(HeirloomAnimal::new, MobCategory.CREATURE)
                        .sized(size.width(), size.height()).eyeHeight(size.eyeHeight()).clientTrackingRange(10)
                        .build(ResourceKey.create(Registries.ENTITY_TYPE, name)));
        ANIMALS.put(species, type);
        BarelyCoreEntities.attributes(type, () -> HeirloomAnimal.attributes(species));
        BarelyCoreEntities.spawnPlacement(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                HeirloomAnimal::canSpawn);
        Supplier<Item> egg = BarelyCoreEntities.spawnEgg(ModInfo.ID, species.id() + "_spawn_egg", type, 0xFFFFFF, 0xFFFFFF);
        Content.ITEMS.add(egg);
    }
}
