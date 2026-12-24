package com.itmecasey.heirloompastures.mixin;

import com.itmecasey.heirloompastures.client.Coats;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.SheepFurLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Sheep;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A breed sheep's wool wears its breed's fleece. */
@Mixin(SheepFurLayer.class)
public abstract class SheepFurLayerMixin {
    @Unique
    private Sheep heirloompastures$sheep;

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/Sheep;FFFFFF)V",
            at = @At("HEAD"))
    private void heirloompastures$seen(PoseStack pose, MultiBufferSource buffers, int light, Sheep sheep, float a, float b, float c,
            float d, float e, float f, CallbackInfo callback) {
        heirloompastures$sheep = sheep;
    }

    @ModifyArg(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/Sheep;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/SheepFurLayer;coloredCutoutModelCopyLayerRender(Lnet/minecraft/client/model/EntityModel;Lnet/minecraft/client/model/EntityModel;Lnet/minecraft/resources/ResourceLocation;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFFI)V"), index = 2)
    private ResourceLocation heirloompastures$fleece(ResourceLocation vanilla) {
        ResourceLocation fleece = Coats.coat(heirloompastures$sheep, true);
        return fleece != null ? fleece : vanilla;
    }
}
