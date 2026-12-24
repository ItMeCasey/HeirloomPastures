package com.itmecasey.heirloompastures.forge;

import com.itmecasey.heirloompastures.HeirloomPastures;
import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.client.HeirloomPasturesClient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge entry point. Everything goes through Barely Core. */
@Mod(ModInfo.ID)
public final class ForgeEntry {
    public ForgeEntry() {
        HeirloomPastures.init();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            HeirloomPasturesClient.init();
        }
    }
}
