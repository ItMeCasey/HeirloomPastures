package com.itmecasey.heirloompastures.fabric;

import com.itmecasey.heirloompastures.HeirloomPastures;
import net.fabricmc.api.ModInitializer;

/** Fabric entry point for both sides. Everything goes through Barely Core. */
public final class FabricEntry implements ModInitializer {
    @Override
    public void onInitialize() {
        HeirloomPastures.init();
        NaturalSpawns.add();
    }
}
