package com.itmecasey.heirloompastures.mixin;

import com.itmecasey.heirloompastures.client.Coats;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HorseMarkingLayer;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Markings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** A breed horse's coat has its own markings, so vanilla's are not drawn over it. */
@Mixin(HorseMarkingLayer.class)
public abstract class HorseMarkingLayerMixin {
    @Redirect(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/horse/Horse;FFFFFF)V",
            at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/horse/Horse;getMarkings()Lnet/minecraft/world/entity/animal/horse/Markings;"))
    private Markings heirloompastures$markings(Horse horse) {
        return Coats.breedHorse(horse) ? Markings.NONE : horse.getMarkings();
    }
}
