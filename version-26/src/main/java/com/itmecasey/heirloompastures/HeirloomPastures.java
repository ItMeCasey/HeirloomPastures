package com.itmecasey.heirloompastures;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.heirloompastures.script.ScriptBridges;

/** Start up, the same on every loader. */
public final class HeirloomPastures {
    private HeirloomPastures() {
    }

    public static void init(Platform platform) {
        Platform.Holder.platform = platform;
        Settings.register();
        Sounds.register();
        Content.register();
        Pastures.register();
        Ledger.register();
        Events.register();
        ScriptBridges.install(BarelyCoreMods.gameDir());
        if (System.getenv("MOD_SELFTEST") != null) {
            dev("SelfTest", "MOD_SELFTEST is set but the self test is not in this build (run with -PdevTools)");
        }
    }

    static void dev(String name, String missing) {
        try {
            Class.forName("com.itmecasey.heirloompastures.dev." + name).getMethod("install").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(missing, e);
        }
    }
}
