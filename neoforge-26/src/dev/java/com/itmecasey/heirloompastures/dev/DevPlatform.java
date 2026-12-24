package com.itmecasey.heirloompastures.dev;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** The stand-in player the self test acts with. */
final class DevPlatform {
    private DevPlatform() {
    }

    static Player fakePlayer(ServerLevel level) {
        return FakePlayerFactory.getMinecraft(level);
    }
}
