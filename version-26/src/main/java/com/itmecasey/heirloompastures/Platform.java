package com.itmecasey.heirloompastures;

import net.minecraft.world.entity.Entity;

/** The one thing the shared code needs from the loader that Barely Core does not offer: data kept on an entity. */
public interface Platform {
    /** The animal's data, or null when it has none yet. */
    AnimalData data(Entity entity);

    /** Stores the data; on the server it also reaches the players who can see the animal. */
    void setData(Entity entity, AnimalData data);

    final class Holder {
        static Platform platform;

        private Holder() {
        }
    }
}
