package com.itmecasey.heirloompastures.fabric;

import com.itmecasey.heirloompastures.client.HeirloomPasturesClient;
import net.fabricmc.api.ClientModInitializer;

/** Fabric entry point for the client, which runs after {@link FabricEntry}. */
public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HeirloomPasturesClient.init();
    }
}
