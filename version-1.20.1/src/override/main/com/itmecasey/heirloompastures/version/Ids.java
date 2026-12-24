package com.itmecasey.heirloompastures.version;

import net.minecraft.resources.ResourceLocation;

/** Resource ids are built differently on each version. */
public final class Ids {
    private Ids() {
    }

    @SuppressWarnings("removal") // only Forge marks it; its replacement does not exist on Fabric
    public static ResourceLocation of(String namespace, String path) {
        return new ResourceLocation(namespace, path);
    }

    @SuppressWarnings("removal") // as above
    public static ResourceLocation of(String id) {
        return new ResourceLocation(id);
    }
}
