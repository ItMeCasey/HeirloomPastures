package com.itmecasey.heirloompastures.neoforge.client;

import com.itmecasey.heirloompastures.neoforge.AnimalData;
import com.itmecasey.heirloompastures.neoforge.HeirloomAnimal;
import com.itmecasey.heirloompastures.neoforge.Husbandry;
import com.itmecasey.heirloompastures.neoforge.ModelShapes;
import com.itmecasey.heirloompastures.neoforge.Species;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public final class AnimalRenderer extends MobRenderer<HeirloomAnimal, AnimalState, AnimalModel> {
    private final Species species;

    AnimalRenderer(EntityRendererProvider.Context context, Species species, ModelLayerLocation layer) {
        super(context, new AnimalModel(context.bakeLayer(layer)), ModelShapes.animal(species.id()).width() * 0.5F);
        this.species = species;
    }

    @Override
    public AnimalState createRenderState() {
        return new AnimalState();
    }

    @Override
    public void extractRenderState(HeirloomAnimal entity, AnimalState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        AnimalData data = Husbandry.data(entity);
        state.texture = Coats.texture(species, data == null ? 0 : data.breed(), "");
        state.airborne = !entity.onGround() && !entity.isInWater();
    }

    @Override
    public Identifier getTextureLocation(AnimalState state) {
        return state.texture;
    }

    @Override
    protected void scale(AnimalState state, PoseStack poseStack) {
        if (state.isBaby) {
            // half size; the model's ground is the origin here, so the feet stay on it
            poseStack.scale(0.5F, 0.5F, 0.5F);
        }
    }
}
