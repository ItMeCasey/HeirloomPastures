package com.itmecasey.heirloompastures.neoforge;

import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.client.HeirloomPasturesClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

@Mod(value = ModInfo.ID, dist = Dist.CLIENT)
public final class NeoForgeClientEntry {
    public NeoForgeClientEntry() {
        HeirloomPasturesClient.init();
    }
}
