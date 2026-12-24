package com.itmecasey.heirloompastures.client;

import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.AnimalData;
import com.itmecasey.heirloompastures.Husbandry;
import com.itmecasey.heirloompastures.Species;
import net.minecraft.client.renderer.entity.state.HorseRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.SheepRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.Markings;

/**
 * Breed coats on vanilla animals: noted on the render state once it is filled in, then used by the mixins in place of vanilla's
 * texture.
 */
public final class Coats {
    private Coats() {
    }

    public static Identifier texture(Species species, int breed, String suffix) {
        String folder = species == Species.SHEEP && suffix.startsWith("fleece") ? "sheep_fleece" : species.id();
        return Identifier.fromNamespaceAndPath(ModInfo.ID, "textures/entity/" + folder + "_" + species.breed(breed)
                + suffix.replace("fleece", "") + ".png");
    }

    public static void extract(LivingEntity entity, LivingEntityRenderState state) {
        CoatState coats = (CoatState) state;
        Species species = Husbandry.species(entity);
        AnimalData data = species == null || species.isOurs() ? null : Husbandry.data(entity);
        if (data == null) {
            coats.heirloompastures$set(null, null, null);
            return;
        }
        String baby = state.isBaby && species != Species.CARP && species != Species.TROUT ? "_baby" : "";
        coats.heirloompastures$set(texture(species, data.breed(), baby),
                state instanceof SheepRenderState ? texture(species, data.breed(), "fleece" + baby) : null,
                species == Species.MOOSHROOM ? data.breed() : null);
        if (state instanceof HorseRenderState horse) {
            horse.markings = Markings.NONE;
        }
    }
}
