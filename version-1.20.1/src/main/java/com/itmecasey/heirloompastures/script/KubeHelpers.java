package com.itmecasey.heirloompastures.script;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

/**
 * The KubeJS helper scripts. No Minecraft class is touched here: on Fabric this runs before the game loads, so the files
 * are there when KubeJS first reads its startup scripts.
 */
public final class KubeHelpers {
    private KubeHelpers() {
    }

    public static void write(Path gameDir) {
        helper(gameDir, "startup_scripts", "startupScripts");
        helper(gameDir, "server_scripts", "serverScripts");
    }

    private static void helper(Path gameDir, String folder, String method) {
        Path file = gameDir.resolve("kubejs").resolve(folder).resolve("heirloompastures.js");
        try {
            String load = "Java.loadClass('com.itmecasey.heirloompastures.script.ScriptBridges')." + method + "()\n";
            String head = "// priority: 1000000\n// Written by Heirloom Pastures. Existing files are never overwritten.\n";
            // server scripts cannot assign to global, so they get the name itself, as ModJS scripts do
            boolean server = folder.equals("server_scripts");
            String broken = head + "global.HeirloomPastures = " + load;
            if (!Files.exists(file) || server && Files.readString(file, StandardCharsets.UTF_8).equals(broken)) {
                Files.createDirectories(file.getParent());
                // the priority makes it load before the scripts that add listeners
                Files.writeString(file, head + (server ? "const HeirloomPastures = " : "global.HeirloomPastures = ") + load, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            Logger.getLogger("heirloompastures").warning("Heirloom Pastures: could not write the KubeJS helper script: " + e);
        }
    }
}
