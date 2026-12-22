package com.itmecasey.heirloompastures.neoforge;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/** The little effect of a cared-for animal: vanilla particles, or Arc Effects when it is installed and the config allows it. */
final class Visuals {
    private Visuals() {
    }

    static void cheer(ServerLevel level, Entity animal) {
        if (Settings.arcEffects.get() && BarelyCoreMods.isLoaded("arceffects") && ArcVisuals.cheer(level, animal)) {
            return;
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, animal.getX(), animal.getY() + animal.getBbHeight(), animal.getZ(), 5, 0.3,
                0.2, 0.3, 0.0);
    }
}
