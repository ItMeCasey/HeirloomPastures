package com.itmecasey.heirloompastures.neoforge.client;

import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.neoforge.AnimalData;
import com.itmecasey.heirloompastures.neoforge.Husbandry;
import com.itmecasey.heirloompastures.neoforge.Species;
import net.minecraft.client.renderer.entity.state.HorseRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.SheepRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.Markings;

/**
 * Breed coats on vanilla animals: noted on the render state by a modifier (NeoForge clears render data after extraction, so it
 * cannot be done earlier), then used by the mixins in place of vanilla's texture.
 */
public final class Coats {
    public static final ContextKey<Identifier> COAT = new ContextKey<>(Identifier.fromNamespaceAndPath(ModInfo.ID, "coat"));
    public static final ContextKey<Identifier> FLEECE = new ContextKey<>(Identifier.fromNamespaceAndPath(ModInfo.ID, "fleece"));

    /** The breed of a mooshroom, for the mushrooms on its back. */
    public static final ContextKey<Integer> MUSHROOM = new ContextKey<>(Identifier.fromNamespaceAndPath(ModInfo.ID, "mushroom"));

    private Coats() {
    }

    public static Identifier texture(Species species, int breed, String suffix) {
        String folder = species == Species.SHEEP && suffix.startsWith("fleece") ? "sheep_fleece" : species.id();
        return Identifier.fromNamespaceAndPath(ModInfo.ID, "textures/entity/" + folder + "_" + species.breed(breed)
                + suffix.replace("fleece", "") + ".png");
    }

    public static void extract(LivingEntity entity, LivingEntityRenderState state) {
        Species species = Husbandry.species(entity);
        if (species == null || species.isOurs()) {
            return;
        }
        AnimalData data = Husbandry.data(entity);
        if (data == null) {
            return;
        }
        String baby = state.isBaby && species != Species.CARP && species != Species.TROUT ? "_baby" : "";
        state.setRenderData(COAT, texture(species, data.breed(), baby));
        if (species == Species.MOOSHROOM) {
            state.setRenderData(MUSHROOM, data.breed());
        }
        if (state instanceof SheepRenderState) {
            state.setRenderData(FLEECE, texture(species, data.breed(), "fleece" + baby));
        }
        if (state instanceof HorseRenderState horse) {
            horse.markings = Markings.NONE;
        }
    }
}
