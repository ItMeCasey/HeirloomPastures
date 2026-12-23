package com.itmecasey.heirloompastures.neoforge;

import com.itmecasey.heirloompastures.HeirloomPastures;
import com.itmecasey.heirloompastures.ModInfo;
import net.neoforged.fml.common.Mod;

@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        NeoForgePlatform platform = new NeoForgePlatform();
        HeirloomPastures.init(platform);
        platform.register();
    }
}
