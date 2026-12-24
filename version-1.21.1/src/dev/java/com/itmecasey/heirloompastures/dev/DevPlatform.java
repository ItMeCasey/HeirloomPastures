package com.itmecasey.heirloompastures.dev;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/** The stand-in player the self test acts with: the loader's own fake player, found by name so this file serves all three. */
final class DevPlatform {
    private DevPlatform() {
    }

    static Player fakePlayer(ServerLevel level) {
        for (String[] found : new String[][] {{"net.neoforged.neoforge.common.util.FakePlayerFactory", "getMinecraft"},
                {"net.minecraftforge.common.util.FakePlayerFactory", "getMinecraft"},
                {"net.fabricmc.fabric.api.entity.FakePlayer", "get"}}) {
            try {
                return (Player) Class.forName(found[0]).getMethod(found[1], ServerLevel.class).invoke(null, level);
            } catch (ClassNotFoundException e) {
                // another loader's
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        // Forge has none any more: a player that is never added to the server does the same here
        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "pastures-test");
        var player = new net.minecraft.server.level.ServerPlayer(level.getServer(), level, profile,
                net.minecraft.server.level.ClientInformation.createDefault());
        // gives the player a connection that goes nowhere, so what is sent to it is dropped
        new net.minecraft.server.network.ServerGamePacketListenerImpl(level.getServer(),
                new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND), player,
                net.minecraft.server.network.CommonListenerCookie.createInitial(profile, false));
        return player;
    }
}
