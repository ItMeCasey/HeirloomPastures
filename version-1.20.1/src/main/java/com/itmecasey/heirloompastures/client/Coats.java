package com.itmecasey.heirloompastures.client;

import com.itmecasey.heirloompastures.AnimalData;
import com.itmecasey.heirloompastures.Husbandry;
import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.Species;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Breed coats on vanilla animals, which the mixins draw in place of vanilla's textures. Young wear the grown coat here. */
public final class Coats {
    private Coats() {
    }

    public static ResourceLocation texture(Species species, int breed, String suffix) {
        return com.itmecasey.heirloompastures.version.Ids.of(ModInfo.ID,
                "textures/entity/" + species.id() + "_" + species.breed(breed) + suffix + ".png");
    }

    /** The breed's coat, or its fleece; null for an animal that keeps vanilla's. */
    public static ResourceLocation coat(Entity entity, boolean fleece) {
        AnimalData data = data(entity);
        if (data == null) {
            return null;
        }
        Species species = Husbandry.species((LivingEntity) entity);
        // these were painted on this version's models
        return com.itmecasey.heirloompastures.version.Ids.of(ModInfo.ID, "textures/entity/v1/" + species.id() + (fleece ? "_fleece" : "")
                + "_" + species.breed(data.breed()) + ".png");
    }

    /** The breed of a mooshroom, for the mushrooms on its back, or null. */
    public static Integer mushroom(Entity entity) {
        AnimalData data = data(entity);
        return data != null && Husbandry.species((LivingEntity) entity) == Species.MOOSHROOM ? data.breed() : null;
    }

    public static boolean breedHorse(Entity entity) {
        return data(entity) != null;
    }

    private static AnimalData data(Entity entity) {
        if (!(entity instanceof LivingEntity living)) {
            return null;
        }
        Species species = Husbandry.species(living);
        return species == null || species.isOurs() ? null : Husbandry.data(living);
    }
}
