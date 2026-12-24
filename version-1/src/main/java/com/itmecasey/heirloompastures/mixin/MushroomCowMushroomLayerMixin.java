package com.itmecasey.heirloompastures.mixin;

import com.itmecasey.heirloompastures.client.Coats;
import com.itmecasey.heirloompastures.client.Mushrooms;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.MushroomCowMushroomLayer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A breed mooshroom grows its own mushrooms. */
@Mixin(MushroomCowMushroomLayer.class)
public abstract class MushroomCowMushroomLayerMixin {
    @Unique
    private Integer heirloompastures$breed;

    @Shadow
    private void renderMushroomBlock(PoseStack pose, MultiBufferSource buffers, int light, boolean outlineOnly, BlockState state,
            int overlay, BakedModel model) {
    }

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/MushroomCow;FFFFFF)V",
            at = @At("HEAD"))
    private void heirloompastures$seen(PoseStack pose, MultiBufferSource buffers, int light, MushroomCow cow, float a, float b, float c,
            float d, float e, float f, CallbackInfo callback) {
        heirloompastures$breed = Coats.mushroom(cow);
    }

    @Redirect(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/MushroomCow;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/MushroomCowMushroomLayer;renderMushroomBlock(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IZLnet/minecraft/world/level/block/state/BlockState;ILnet/minecraft/client/resources/model/BakedModel;)V"))
    private void heirloompastures$mushroom(MushroomCowMushroomLayer<?> layer, PoseStack pose, MultiBufferSource buffers, int light,
            boolean outlineOnly, BlockState state, int overlay, BakedModel model) {
        if (heirloompastures$breed == null || outlineOnly) {
            renderMushroomBlock(pose, buffers, light, outlineOnly, state, overlay, model);
        } else {
            Mushrooms.submit(heirloompastures$breed, pose, buffers, light, overlay);
        }
    }
}
