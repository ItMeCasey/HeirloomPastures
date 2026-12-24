package com.itmecasey.heirloompastures.mixin;

import com.itmecasey.heirloompastures.client.Coats;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Notes the breed coat on a render state once the renderer has filled it in, subclasses included. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;",
            at = @At("RETURN"))
    private void heirloompastures$coat(Entity entity, float partialTicks, CallbackInfoReturnable<EntityRenderState> callback) {
        if (entity instanceof LivingEntity living && callback.getReturnValue() instanceof LivingEntityRenderState state) {
            Coats.extract(living, state);
        }
    }
}
