package com.itmecasey.heirloompastures.dev;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Player;

/** The stand-in player the self test acts with. Forge has no fake player: one never added to the server does the same. */
final class DevPlatform {
    private static Player player;

    private DevPlatform() {
    }

    static Player fakePlayer(ServerLevel level) {
        if (player == null) {
            var profile = new GameProfile(UUID.randomUUID(), "pastures-test");
            var server = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
            // what it is sent stays queued on a connection that never opens
            new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), server,
                    CommonListenerCookie.createInitial(profile, false));
            player = server;
        }
        return player;
    }
}
