package com.itmecasey.heirloompastures.mixin;

import com.itmecasey.heirloompastures.client.CoatState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class LivingEntityRenderStateMixin implements CoatState {
    @Unique
    private Identifier heirloompastures$coat;
    @Unique
    private Identifier heirloompastures$fleece;
    @Unique
    private Integer heirloompastures$mushroom;

    @Override
    public Identifier heirloompastures$coat() {
        return heirloompastures$coat;
    }

    @Override
    public Identifier heirloompastures$fleece() {
        return heirloompastures$fleece;
    }

    @Override
    public Integer heirloompastures$mushroom() {
        return heirloompastures$mushroom;
    }

    @Override
    public void heirloompastures$set(Identifier coat, Identifier fleece, Integer mushroom) {
        heirloompastures$coat = coat;
        heirloompastures$fleece = fleece;
        heirloompastures$mushroom = mushroom;
    }
}
