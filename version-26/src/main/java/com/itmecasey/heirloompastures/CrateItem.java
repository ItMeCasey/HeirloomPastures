package com.itmecasey.heirloompastures;

import com.itmecasey.heirloompastures.compat.Mc;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

/** The animal crate: places as a block while empty; with an animal inside it lets the animal out instead. */
public final class CrateItem extends BlockItem {
    public CrateItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (!stack.has(Pastures.CRATE.get())) {
            return super.useOn(context);
        }
        if (context.getLevel() instanceof ServerLevel level
                && Husbandry.release(level, stack, context.getClickedPos().relative(context.getClickedFace()))) {
            var player = context.getPlayer();
            stack.shrink(1);
            if (player != null) {
                Mc.give(player, new ItemStack(this));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
