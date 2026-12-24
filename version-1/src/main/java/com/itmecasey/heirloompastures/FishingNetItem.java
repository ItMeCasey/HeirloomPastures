package com.itmecasey.heirloompastures;

import com.itmecasey.heirloompastures.compat.Mc;
import com.itmecasey.heirloompastures.ModInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Cast into water, the net sometimes brings up a pond fish. */
public final class FishingNetItem extends Item {
    public static final ResourceKey<LootTable> CATCH = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "gameplay/fishing_net"));

    public FishingNetItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        ItemStack cast = player.getItemInHand(hand);
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
            return InteractionResultHolder.pass(cast);
        }
        if (level instanceof ServerLevel server) {
            int ticks = (int) Math.round(com.itmecasey.heirloompastures.Settings.netCooldownSeconds.get() * 20);
            if (ticks > 0) {
                player.getCooldowns().addCooldown(this, ticks);
            }
            level.playSound(null, hit.getBlockPos(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.PLAYERS, 0.5F, 1.0F);
            if (level.getRandom().nextDouble() < com.itmecasey.heirloompastures.Settings.netCatchChance.get()) {
                LootParams params = new LootParams.Builder(server).create(LootContextParamSets.EMPTY);
                for (ItemStack caught : server.getServer().reloadableRegistries().getLootTable(CATCH).getRandomItems(params)) {
                    Mc.give(player, caught);
                }
            }
        }
        return InteractionResultHolder.success(cast);
    }
}
