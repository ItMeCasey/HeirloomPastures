package com.itmecasey.heirloompastures.neoforge.mixin;

import com.itmecasey.heirloompastures.neoforge.client.Coats;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.SheepWoolLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A breed sheep's wool wears its breed's fleece. */
@Mixin(SheepWoolLayer.class)
public abstract class SheepWoolLayerMixin {
    @WrapOperation(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/SheepRenderState;FF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/SheepWoolLayer;coloredCutoutModelCopyLayerRender(Lnet/minecraft/client/model/Model;Lnet/minecraft/resources/Identifier;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;II)V"))
    private void heirloompastures$fleece(Model<?> model, Identifier texture, PoseStack poseStack, SubmitNodeCollector collector, int light,
            LivingEntityRenderState state, int color, int order, Operation<Void> original) {
        Identifier fleece = state.getRenderData(Coats.FLEECE);
        original.call(model, fleece == null ? texture : fleece, poseStack, collector, light, state, color, order);
    }
}
