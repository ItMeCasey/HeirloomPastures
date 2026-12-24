package com.itmecasey.heirloompastures.mixin;

import com.itmecasey.heirloompastures.Events;
import java.util.ArrayList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The drops of a killed animal: the item entities that appeared while it dropped them. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "die", at = @At("TAIL"))
    private void heirloompastures$drops(DamageSource source, CallbackInfo callback) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level() instanceof ServerLevel level) {
            AABB around = self.getBoundingBox().inflate(1.5);
            var drops = new ArrayList<>(level.getEntitiesOfClass(ItemEntity.class, around, e -> e.getAge() == 0));
            Events.drops(self, source, drops).forEach(level::addFreshEntity);
        }
    }
}
