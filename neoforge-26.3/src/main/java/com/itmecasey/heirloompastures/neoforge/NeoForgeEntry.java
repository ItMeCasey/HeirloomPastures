package com.itmecasey.heirloompastures.neoforge;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.neoforge.script.ScriptBridges;
import net.neoforged.fml.common.Mod;

@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        Settings.register();
        Sounds.register();
        Content.register();
        Pastures.register();
        Ledger.register();
        Events.register();
        ScriptBridges.install(BarelyCoreMods.gameDir());
        if (System.getenv("MOD_SELFTEST") != null) {
            try {
                Class.forName("com.itmecasey.heirloompastures.neoforge.dev.SelfTest").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("MOD_SELFTEST is set but the self test is not in this build (run with -PdevTools)", e);
            }
        }
    }
}
