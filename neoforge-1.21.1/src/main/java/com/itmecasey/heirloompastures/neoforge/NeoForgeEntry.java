package com.itmecasey.heirloompastures.neoforge;

import com.itmecasey.heirloompastures.HeirloomPastures;
import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.client.HeirloomPasturesClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

/** NeoForge entry point. Everything goes through Barely Core and the mod's mixins. */
@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        HeirloomPastures.init();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            HeirloomPasturesClient.init();
        }
    }
}
