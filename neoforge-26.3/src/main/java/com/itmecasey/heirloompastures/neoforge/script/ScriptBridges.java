package com.itmecasey.heirloompastures.neoforge.script;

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
 * startup scripts; KubeJS, where installed, gets a helper script that puts the same API in {@code global.HeirloomPastures}.
 */
public final class ScriptBridges {
    private static final Logger LOG = Logger.getLogger("heirloompastures");
    /** The object KubeJS scripts load. */
    public static final ScriptApi API = new ScriptApi("kubejs");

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

    static void kubeJs(Path gameDir) {
        try {
            Class.forName("dev.latvian.mods.kubejs.KubeJS", false, ScriptBridges.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return;
        }
        Path file = gameDir.resolve("kubejs").resolve("startup_scripts").resolve("heirloompastures.js");
        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, "// Written by Heirloom Pastures. Existing files are never overwritten.\n"
                        + "global.HeirloomPastures = Java.loadClass('" + ScriptBridges.class.getName() + "').API\n", StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            LOG.warning("Heirloom Pastures: could not write the KubeJS helper script: " + e);
        }
    }
}
