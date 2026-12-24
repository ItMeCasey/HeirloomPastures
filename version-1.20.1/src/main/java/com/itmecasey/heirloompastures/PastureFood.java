package com.itmecasey.heirloompastures;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** A food whose hunger and saturation are the configured ones. */
final class PastureFood extends Item {
    private final String name;
    private final boolean drink;

    PastureFood(String name, boolean drink, Properties properties) {
        super(properties);
        this.name = name;
        this.drink = drink;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        // this version reads the meal from the item, so the configured one is eaten by hand and the stack handled here
        boolean instant = entity instanceof Player player && player.getAbilities().instabuild;
        if (entity instanceof Player player) {
            int nutrition = com.itmecasey.heirloompastures.Settings.hunger(name);
            player.getFoodData().eat(nutrition,
                    com.itmecasey.heirloompastures.Settings.saturation(name) / Math.max(1, nutrition * 2.0F));
        }
        if (name.equals("honey") && !level.isClientSide()) {
            entity.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
        }
        // what eating does besides feeding, which the game only does for its own food
        if (entity instanceof net.minecraft.server.level.ServerPlayer player) {
            net.minecraft.advancements.CriteriaTriggers.CONSUME_ITEM.trigger(player, stack);
            player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
        }
        entity.gameEvent(net.minecraft.world.level.gameevent.GameEvent.EAT);
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), getEatingSound(), entity.getSoundSource(), 1.0F, 1.0F);
        if (!instant) {
            stack.shrink(1);
        }
        if (!drink || instant) {
            return stack;
        }
        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
        if (stack.isEmpty()) {
            return bottle;
        }
        if (entity instanceof Player player && !player.getInventory().add(bottle)) {
            player.drop(bottle, false);
        }
        return stack;
    }

    /** Honey takes as long as the honey bottle of the game. */
    @Override
    public int getUseDuration(ItemStack stack) {
        return name.equals("honey") ? 40 : super.getUseDuration(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return drink ? UseAnim.DRINK : UseAnim.EAT;
    }

    @Override
    public SoundEvent getEatingSound() {
        return drink ? getDrinkingSound() : super.getEatingSound();
    }

    /** What the item holds so that it can be eaten at all. */
    static FoodProperties placeholder(boolean drink, boolean meat) {
        FoodProperties.Builder how = new FoodProperties.Builder().nutrition(1).saturationMod(0.5F);
        if (meat) {
            how.meat();
        }
        return how.build();
    }
}
