package com.itmecasey.heirloompastures.neoforge;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.neoforge.client.ClientAnimals;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

@Mod(value = ModInfo.ID, dist = Dist.CLIENT)
public final class NeoForgeClientEntry {
    public NeoForgeClientEntry() {
        BarelyCoreClient.configScreen(ModInfo.ID);
        ClientAnimals.register();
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
