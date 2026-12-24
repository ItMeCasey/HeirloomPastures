package com.itmecasey.heirloompastures.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** What differs in 26.4 from the other 26.x versions, outside the client. */
public final class Mc {
    private Mc() {
    }

    /** Puts a stack in the player's inventory, dropping what does not fit. */
    public static void give(Player player, ItemStack stack) {
        player.getInventory().placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY);
    }

    public static BlockBehaviour.Properties woodSounds(BlockBehaviour.Properties properties) {
        return properties.sound(net.minecraft.world.level.block.sounds.BlockSoundSets.WOOD);
    }
}
