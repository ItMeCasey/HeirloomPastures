package com.itmecasey.heirloompastures.mixin;

import com.itmecasey.heirloompastures.client.Coats;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Sheep;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * A breed sheep's wool wears its breed's fleece. On 1.20.1 the hook sits where the wool is drawn: the map that renames
 * mixin targets for Forge has no entry for the call as the sheep's layer makes it, so that hook crashed the game.
 */
@Mixin(RenderLayer.class)
public abstract class SheepFurLayerMixin {
    @ModifyVariable(method = "coloredCutoutModelCopyLayerRender(Lnet/minecraft/client/model/EntityModel;Lnet/minecraft/client/model/EntityModel;Lnet/minecraft/resources/ResourceLocation;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFFFFF)V",
            at = @At("HEAD"), argsOnly = true, index = 2)
    private static ResourceLocation heirloompastures$fleece(ResourceLocation vanilla, EntityModel<?> parent, EntityModel<?> model,
            ResourceLocation texture, PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity) {
        ResourceLocation fleece = entity instanceof Sheep sheep ? Coats.coat(sheep, true) : null;
        return fleece != null ? fleece : vanilla;
    }
}
