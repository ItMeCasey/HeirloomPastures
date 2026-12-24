package com.itmecasey.heirloompastures.mixin;

import com.itmecasey.heirloompastures.CrateItem;
import com.itmecasey.heirloompastures.client.CrateRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws a filled animal crate, whose item model asks to be drawn by code. */
@Mixin(BlockEntityWithoutLevelRenderer.class)
public abstract class ItemRendererMixin {
    @Inject(method = "renderByItem", at = @At("HEAD"), cancellable = true)
    private void heirloompastures$crate(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay, CallbackInfo callback) {
        if (stack.getItem() instanceof CrateItem) {
            CrateRenderer.draw(stack, pose, buffers, light, overlay);
            callback.cancel();
        }
    }
}
