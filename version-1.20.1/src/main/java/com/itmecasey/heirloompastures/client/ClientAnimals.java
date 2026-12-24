package com.itmecasey.heirloompastures.client;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.Ledger;
import com.itmecasey.heirloompastures.Pastures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;

public final class ClientAnimals {
    private ClientAnimals() {
    }

    public static void register() {
        Pastures.ANIMALS.forEach((species, type) -> {
            ModelLayerLocation layer = new ModelLayerLocation(com.itmecasey.heirloompastures.version.Ids.of(ModInfo.ID, species.id()), "main");
            BarelyCoreClient.modelLayer(layer, () -> AnimalModel.layer(species.id()));
            BarelyCoreClient.entityRenderer(type, context -> new AnimalRenderer(context, species, layer));
        });
        BarelyCoreClient.blockEntityRenderer(() -> Pastures.CARE.get(), CareRenderer::new);
        Ledger.show = page -> Minecraft.getInstance().setScreen(new LedgerScreen(page));
    }
}
