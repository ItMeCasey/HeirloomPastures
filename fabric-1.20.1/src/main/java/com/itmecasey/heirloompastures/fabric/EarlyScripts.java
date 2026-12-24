package com.itmecasey.heirloompastures.fabric;

// core-bypass: Barely Core has nothing that runs before the game loads
import net.fabricmc.loader.api.FabricLoader;
// core-bypass: as above
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/** KubeJS reads its startup scripts before this mod starts, so the helper scripts are written ahead of the game. */
public class EarlyScripts implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        // core-bypass: as above
        if (FabricLoader.getInstance().isModLoaded("kubejs")) {
            // core-bypass: as above
            com.itmecasey.heirloompastures.script.KubeHelpers.write(FabricLoader.getInstance().getGameDir());
        }
    }
}
