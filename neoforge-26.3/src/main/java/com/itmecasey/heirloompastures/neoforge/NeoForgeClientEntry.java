package com.itmecasey.heirloompastures.neoforge;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloompastures.ModInfo;
import com.google.common.reflect.TypeToken;
import com.itmecasey.heirloompastures.neoforge.client.ClientAnimals;
import com.itmecasey.heirloompastures.neoforge.client.Coats;
import com.itmecasey.heirloompastures.neoforge.client.CrateRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

@Mod(value = ModInfo.ID, dist = Dist.CLIENT)
public final class NeoForgeClientEntry {
    public NeoForgeClientEntry(IEventBus bus) {
        BarelyCoreClient.configScreen(ModInfo.ID);
        // core-bypass: Core has no render state modifiers
        bus.addListener(RegisterRenderStateModifiersEvent.class, event -> event.registerEntityModifier(
                new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {
                }, Coats::extract));
        ClientAnimals.register();
        // core-bypass: Core has no special item model renderers
        bus.addListener(RegisterSpecialModelRendererEvent.class, event -> event.register(
                Identifier.fromNamespaceAndPath(ModInfo.ID, "crated_animal"), CrateRenderer.Unbaked.CODEC));
        // the dev camera tour, only in builds made with -PdevTools
        if (System.getenv("HEIRLOOMPASTURES_TOUR") != null) {
            try {
                Class.forName("com.itmecasey.heirloompastures.neoforge.dev.Tour").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("HEIRLOOMPASTURES_TOUR is set but the tour is not in this build", e);
            }
        }
    }
}
