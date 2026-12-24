package com.itmecasey.heirloompastures.script;

import java.util.List;
import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

/**
 * The optional script bridges, both without a compile-time dependency. ModJS gets a {@code HeirloomPastures} global in server and
 * startup scripts; KubeJS, where installed, gets helper scripts that put the same API in {@code global.HeirloomPastures}.
 */
public final class ScriptBridges {
    private static final Logger LOG = Logger.getLogger("heirloompastures");
    private static final ScriptApi KUBEJS = new ScriptApi("kubejs");

    private ScriptBridges() {
    }

    public static void install(Path gameDir) {
        modJs();
        kubeJs(gameDir);
    }

    static boolean modJs() {
        try {
            Class<?> provider = Class.forName("com.itmecasey.modjs.script.BindingProvider");
            Class<?> extra = Class.forName("com.itmecasey.modjs.script.ExtraBindings");
            Class<?> context = Class.forName("org.mozilla.javascript.Context");
            Class<?> scriptable = Class.forName("org.mozilla.javascript.Scriptable");
            Class<?> scriptableObject = Class.forName("org.mozilla.javascript.ScriptableObject");
            Method javaToJs = context.getMethod("javaToJS", Object.class, scriptable);
            Method put = scriptableObject.getMethod("putProperty", scriptable, String.class, Object.class);
            InvocationHandler handler = (proxy, method, args) -> {
                if (method.getName().equals("install") && args != null && args.length == 3) {
                    String type = String.valueOf(args[0]);
                    // a reload builds a new scope: its old listeners go
                    ScriptApi.clear(type);
                    if (!type.equals("CLIENT")) {
                        put.invoke(null, args[2], "HeirloomPastures", javaToJs.invoke(null, new ScriptApi(type), args[2]));
                    }
                    return null;
                }
                return switch (method.getName()) {
                    case "toString" -> "Heirloom Pastures binding";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                };
            };
            extra.getMethod("register", provider).invoke(null,
                    Proxy.newProxyInstance(provider.getClassLoader(), new Class<?>[] {provider}, handler));
            LOG.info("Heirloom Pastures: ModJS scripts can use the HeirloomPastures global");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.warning("Heirloom Pastures: could not add the global to ModJS: " + e);
            return false;
        }
    }

    /** Called by the KubeJS startup helper each time startup scripts load: the listeners of the last load go. */
    public static ScriptApi startupScripts() {
        ScriptApi.clear("kubejs");
        return KUBEJS;
    }

    /** Called by the KubeJS server helper each time server scripts load, ahead of the others: their old listeners go. */
    public static ScriptApi serverScripts() {
        ScriptApi.clear("kubejs-server");
        return new ScriptApi("kubejs-server");
    }

    static void kubeJs(Path gameDir) {
        try {
            Class.forName("dev.latvian.mods.kubejs.KubeJS", false, ScriptBridges.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return;
        }
        writeHelpers(gameDir);
    }

    static void writeHelpers(Path gameDir) {
        helper(gameDir, "startup_scripts", "startupScripts");
        helper(gameDir, "server_scripts", "serverScripts");
    }

    private static void helper(Path gameDir, String folder, String method) {
        Path file = gameDir.resolve("kubejs").resolve(folder).resolve("heirloompastures.js");
        try {
            String load = "Java.loadClass('" + ScriptBridges.class.getName() + "')." + method + "()\n";
            String head = "// priority: 1000000\n// Written by Heirloom Pastures. Existing files are never overwritten.\n";
            // server scripts cannot assign to global, so they get the name itself, as ModJS scripts do
            boolean server = folder.equals("server_scripts");
            String broken = head + "global.HeirloomPastures = " + load;
            // 2026.12.2 wrote it with the class's old package
            String released = broken.replace(".heirloompastures.script.", ".heirloompastures.neoforge.script.");
            if (!Files.exists(file) || server && List.of(broken, released).contains(Files.readString(file, StandardCharsets.UTF_8))) {
                Files.createDirectories(file.getParent());
                // the priority makes it load before the scripts that add listeners
                Files.writeString(file, head + (server ? "const HeirloomPastures = " : "global.HeirloomPastures = ") + load, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            LOG.warning("Heirloom Pastures: could not write the KubeJS helper script: " + e);
        }
    }
}
