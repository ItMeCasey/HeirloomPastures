package com.itmecasey.heirloompastures.client;

import com.itmecasey.heirloompastures.AnimalData;
import com.itmecasey.heirloompastures.HeirloomAnimal;
import com.itmecasey.heirloompastures.Husbandry;
import com.itmecasey.heirloompastures.ModelShapes;
import com.itmecasey.heirloompastures.Species;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public final class AnimalRenderer extends MobRenderer<HeirloomAnimal, AnimalModel> {
    private final Species species;

    AnimalRenderer(EntityRendererProvider.Context context, Species species, ModelLayerLocation layer) {
        super(context, new AnimalModel(context.bakeLayer(layer)), ModelShapes.animal(species.id()).width() * 0.5F);
        this.species = species;
    }

    @Override
    public ResourceLocation getTextureLocation(HeirloomAnimal entity) {
        AnimalData data = Husbandry.data(entity);
        return Coats.texture(species, data == null ? 0 : data.breed(), "");
    }

    @Override
    protected void scale(HeirloomAnimal entity, PoseStack poseStack, float partialTicks) {
        if (entity.isBaby()) {
            // half size; the model's ground is the origin here, so the feet stay on it
            poseStack.scale(0.5F, 0.5F, 0.5F);
        }
    }
}
