package com.itmecasey.heirloompastures.neoforge;

import com.itmecasey.arceffects.api.ArcEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Arc Effects in place of our particles. Only loaded once Arc Effects is known to be installed. */
final class ArcVisuals {
    private ArcVisuals() {
    }

    static boolean cheer(ServerLevel level, Entity animal) {
        try {
            ArcEffects.preset("pulse").color(0x7AD06A).radius(0.6F).intensity(0.6F)
                    .at(new Vec3(animal.getX(), animal.getY() + animal.getBbHeight(), animal.getZ())).play(level);
            return true;
        } catch (RuntimeException | LinkageError e) {
            System.out.println("[heirloompastures] Arc Effects could not play: " + e);
            return false;
        }
    }
}
