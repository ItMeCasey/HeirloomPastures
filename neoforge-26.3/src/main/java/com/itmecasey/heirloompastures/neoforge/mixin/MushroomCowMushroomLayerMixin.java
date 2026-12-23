package com.itmecasey.heirloompastures.neoforge.mixin;

import com.itmecasey.heirloompastures.neoforge.client.Coats;
import com.itmecasey.heirloompastures.neoforge.client.Mushrooms;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.layers.MushroomCowMushroomLayer;
import net.minecraft.client.renderer.entity.state.MushroomCowRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A breed mooshroom grows its own mushrooms. */
@Mixin(MushroomCowMushroomLayer.class)
public abstract class MushroomCowMushroomLayerMixin {
    @WrapOperation(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/MushroomCowRenderState;FF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/MushroomCowMushroomLayer;submitMushroomBlock(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IZILnet/minecraft/client/renderer/block/BlockModelRenderState;I)V"))
    private void heirloompastures$mushroom(MushroomCowMushroomLayer layer, PoseStack pose, SubmitNodeCollector collector, int light,
            boolean outlineOnly, int outline, BlockModelRenderState vanilla, int overlay, Operation<Void> original,
            @Local(argsOnly = true) MushroomCowRenderState state) {
        Integer breed = state.getRenderData(Coats.MUSHROOM);
        if (breed == null || outlineOnly) {
            original.call(layer, pose, collector, light, outlineOnly, outline, vanilla, overlay);
        } else {
            Mushrooms.submit(breed, pose, collector, light, overlay, outline);
        }
    }
}
