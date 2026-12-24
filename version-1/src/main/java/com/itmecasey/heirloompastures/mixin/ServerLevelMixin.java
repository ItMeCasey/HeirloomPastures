package com.itmecasey.heirloompastures.mixin;

import com.itmecasey.heirloompastures.Events;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * An entity joined a world, however it got there: spawned, generated with the terrain or loaded from disk, which brings what it
 * knew with it. Clients are told about it after this.
 */
@Mixin(targets = "net.minecraft.server.level.ServerLevel$EntityCallbacks")
public abstract class ServerLevelMixin {
    @Inject(method = "onTrackingStart(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"))
    private void heirloompastures$joined(Entity entity, CallbackInfo callback) {
        Events.join(entity);
    }
}
