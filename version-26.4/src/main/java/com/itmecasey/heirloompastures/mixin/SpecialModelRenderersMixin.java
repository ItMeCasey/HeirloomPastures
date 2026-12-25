package com.itmecasey.heirloompastures.mixin;

import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.client.CrateRenderer;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the animal-in-a-crate item model. */
@Mixin(SpecialModelRenderers.class)
public abstract class SpecialModelRenderersMixin {
    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void heirloompastures$crate(WritableRegistry<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> registry,
            CallbackInfo callback) {
        Registry.register(registry, Identifier.fromNamespaceAndPath(ModInfo.ID, "crated_animal"), CrateRenderer.Unbaked.CODEC);
    }
}
