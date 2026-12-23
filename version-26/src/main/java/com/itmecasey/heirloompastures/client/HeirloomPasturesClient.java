package com.itmecasey.heirloompastures.client;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloompastures.ModInfo;

/** Client start up, the same on every loader. */
public final class HeirloomPasturesClient {
    private HeirloomPasturesClient() {
    }

    public static void init() {
        BarelyCoreClient.configScreen(ModInfo.ID);
        ClientAnimals.register();
        // the dev camera tour, only in builds made with -PdevTools
        if (System.getenv("HEIRLOOMPASTURES_TOUR") != null) {
            try {
                Class.forName("com.itmecasey.heirloompastures.dev.Tour").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("HEIRLOOMPASTURES_TOUR is set but the tour is not in this build", e);
            }
        }
    }
}
