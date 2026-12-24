package com.itmecasey.heirloompastures.mixin;

import com.itmecasey.heirloompastures.Events;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The drops of a killed animal: the item entities that appeared while it dropped them. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Unique
    private final Set<ItemEntity> heirloompastures$before = new HashSet<>();

    @Inject(method = "die", at = @At("HEAD"))
    private void heirloompastures$lying(DamageSource source, CallbackInfo callback) {
        LivingEntity self = (LivingEntity) (Object) this;
        heirloompastures$before.clear();
        if (self.level() instanceof ServerLevel level) {
            heirloompastures$before.addAll(level.getEntitiesOfClass(ItemEntity.class, self.getBoundingBox().inflate(1.5)));
        }
    }

    @Inject(method = "die", at = @At("TAIL"))
    private void heirloompastures$drops(DamageSource source, CallbackInfo callback) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level() instanceof ServerLevel level) {
            AABB around = self.getBoundingBox().inflate(1.5);
            var drops = new ArrayList<>(level.getEntitiesOfClass(ItemEntity.class, around,
                    e -> e.getAge() == 0 && !heirloompastures$before.contains(e)));
            heirloompastures$before.clear();
            Events.drops(self, source, drops).forEach(level::addFreshEntity);
        }
    }
}
