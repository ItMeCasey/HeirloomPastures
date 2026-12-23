package com.itmecasey.heirloompastures.client;

import net.minecraft.resources.Identifier;

/** What a vanilla animal's render state carries for its breed; a mixin adds it to the state. */
public interface CoatState {
    Identifier heirloompastures$coat();

    Identifier heirloompastures$fleece();

    /** The breed of a mooshroom, for the mushrooms on its back, or null. */
    Integer heirloompastures$mushroom();

    /** States are reused, so every extraction sets all three, to null when there is nothing. */
    void heirloompastures$set(Identifier coat, Identifier fleece, Integer mushroom);
}
