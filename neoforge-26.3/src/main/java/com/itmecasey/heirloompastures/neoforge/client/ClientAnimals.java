package com.itmecasey.heirloompastures.neoforge.client;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.neoforge.Ledger;
import com.itmecasey.heirloompastures.neoforge.Pastures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.Identifier;

public final class ClientAnimals {
    private ClientAnimals() {
    }

    public static void register() {
        Pastures.ANIMALS.forEach((species, type) -> {
            ModelLayerLocation layer = new ModelLayerLocation(Identifier.fromNamespaceAndPath(ModInfo.ID, species.id()), "main");
            BarelyCoreClient.modelLayer(layer, () -> AnimalModel.layer(species.id()));
            BarelyCoreClient.entityRenderer(type, context -> new AnimalRenderer(context, species, layer));
        });
        BarelyCoreClient.blockEntityRenderer(() -> Pastures.CARE.get(), CareRenderer::new);
        Ledger.show = page -> Minecraft.getInstance().gui.setScreen(new LedgerScreen(page));
    }
}
