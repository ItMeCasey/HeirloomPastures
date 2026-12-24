package com.itmecasey.heirloompastures;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** A food whose hunger and saturation are the configured ones, read as it is eaten. */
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
        FoodProperties before = stack.get(DataComponents.FOOD);
        stack.set(DataComponents.FOOD, new FoodProperties(com.itmecasey.heirloompastures.Settings.hunger(name), com.itmecasey.heirloompastures.Settings.saturation(name), false, 1.6F,
                before.usingConvertsTo(), List.of()));
        ItemStack result = super.finishUsingItem(stack, level, entity);
        stack.set(DataComponents.FOOD, before);
        if (name.equals("honey") && !level.isClientSide()) {
            entity.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
        }
        return result;
    }

    /** Honey takes as long as the honey bottle of the game. */
    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return name.equals("honey") ? 40 : super.getUseDuration(stack, entity);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return drink ? UseAnim.DRINK : UseAnim.EAT;
    }

    @Override
    public SoundEvent getEatingSound() {
        return drink ? getDrinkingSound() : super.getEatingSound();
    }

    /** What the item holds until it is eaten; a drink leaves its bottle. */
    static FoodProperties placeholder(boolean drink) {
        return new FoodProperties(1, 1.0F, false, 1.6F,
                drink ? Optional.of(new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE)) : Optional.empty(), List.of());
    }
}
