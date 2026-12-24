package com.itmecasey.heirloompastures.mixin;

import com.itmecasey.heirloompastures.AnimalData;
import com.itmecasey.heirloompastures.version.AnimalStore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.AbstractFish;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityDataMixin implements AnimalStore.Holder {
    @Unique
    private static final String HEIRLOOMPASTURES$KEY = "heirloompastures:animal";
    @Unique
    private AnimalData heirloompastures$data;
    @Shadow
    protected boolean wasTouchingWater;

    @Override
    public void heirloompastures$upright() {
        wasTouchingWater = (Object) this instanceof AbstractFish;
    }

    @Override
    public AnimalData heirloompastures$data() {
        return heirloompastures$data;
    }

    @Override
    public void heirloompastures$data(AnimalData data) {
        heirloompastures$data = data;
    }

    @Inject(method = "saveWithoutId", at = @At("RETURN"))
    private void heirloompastures$save(CompoundTag tag, CallbackInfoReturnable<CompoundTag> callback) {
        if (heirloompastures$data != null) {
            AnimalData.CODEC.encodeStart(NbtOps.INSTANCE, heirloompastures$data).result()
                    .ifPresent(made -> callback.getReturnValue().put(HEIRLOOMPASTURES$KEY, made));
        }
    }

    @Inject(method = "load", at = @At("RETURN"))
    private void heirloompastures$load(CompoundTag tag, CallbackInfo callback) {
        if (tag.contains(HEIRLOOMPASTURES$KEY)) {
            heirloompastures$data = AnimalData.CODEC.parse(NbtOps.INSTANCE, tag.get(HEIRLOOMPASTURES$KEY)).result().orElse(null);
        }
    }
}
