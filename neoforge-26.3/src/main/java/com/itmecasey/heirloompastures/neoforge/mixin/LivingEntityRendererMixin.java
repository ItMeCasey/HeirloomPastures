package com.itmecasey.heirloompastures.neoforge.mixin;

import com.itmecasey.heirloompastures.neoforge.client.Coats;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla farm animals wear their breed's coat. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void heirloompastures$note(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo ci) {
        Coats.extract(entity, state);
    }

    @ModifyExpressionValue(method = "getRenderType", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getTextureLocation(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)Lnet/minecraft/resources/Identifier;"))
    private Identifier heirloompastures$coat(Identifier vanilla, LivingEntityRenderState state, boolean visible, boolean transparent,
            boolean glowing) {
        Identifier coat = state.getRenderData(Coats.COAT);
        return coat == null ? vanilla : coat;
    }
}
