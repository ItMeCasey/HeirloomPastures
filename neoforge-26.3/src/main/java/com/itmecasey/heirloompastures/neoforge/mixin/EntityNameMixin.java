package com.itmecasey.heirloompastures.neoforge.mixin;

import com.itmecasey.heirloompastures.neoforge.Husbandry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A farm animal is called by its breed. A custom name still wins: vanilla only asks for the type name without one. */
@Mixin(Entity.class)
public abstract class EntityNameMixin {
    @Inject(method = "getTypeName", at = @At("HEAD"), cancellable = true)
    private void heirloompastures$breedName(CallbackInfoReturnable<Component> callback) {
        Component name = Husbandry.breedName((Entity) (Object) this);
        if (name != null) {
            callback.setReturnValue(name);
        }
    }
}
