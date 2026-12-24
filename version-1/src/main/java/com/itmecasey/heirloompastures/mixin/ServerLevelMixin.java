package com.itmecasey.heirloompastures.mixin;

import com.itmecasey.heirloompastures.Events;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A new entity was added to a world; one loaded from disk brings what it knew with it. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "addEntity", at = @At("RETURN"))
    private void heirloompastures$joined(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        if (callback.getReturnValue()) {
            Events.join(entity);
        }
    }
}
