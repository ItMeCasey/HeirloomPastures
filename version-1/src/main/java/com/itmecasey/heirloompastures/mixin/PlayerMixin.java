package com.itmecasey.heirloompastures.mixin;

import com.itmecasey.heirloompastures.Events;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "interactOn", cancellable = true, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/entity/player/Player;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private void heirloompastures$interact(Entity target, InteractionHand hand, CallbackInfoReturnable<InteractionResult> callback) {
        if (Events.interact((Player) (Object) this, hand, target)) {
            callback.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
