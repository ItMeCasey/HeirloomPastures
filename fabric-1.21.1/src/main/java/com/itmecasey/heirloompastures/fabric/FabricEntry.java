package com.itmecasey.heirloompastures.fabric;

import com.itmecasey.heirloompastures.CareBlockEntity;
import com.itmecasey.heirloompastures.HeirloomPastures;
import net.fabricmc.api.ModInitializer;

/** Fabric entry point for both sides. Barely Core and the mod's mixins do the rest. */
public final class FabricEntry implements ModInitializer {
    @Override
    public void onInitialize() {
        CareBlockEntity.transactions = true;
        HeirloomPastures.init();
        NaturalSpawns.add();
    }
}
