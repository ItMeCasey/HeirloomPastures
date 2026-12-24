package com.itmecasey.heirloompastures;

import com.itmecasey.heirloompastures.ModInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Every new farm animal. What kind it is comes from its entity type. */
public final class HeirloomAnimal extends Animal {
    public HeirloomAnimal(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public Species species() {
        return Species.of(getType());
    }

    static AttributeSupplier.Builder attributes(Species species) {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, species.body().health())
                .add(Attributes.MOVEMENT_SPEED, species.body().speed());
    }

    static boolean canSpawn(EntityType<HeirloomAnimal> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos,
            RandomSource random) {
        if (random.nextDouble() >= Settings.spawnRate.get()) {
            return false;
        }
        var below = level.getBlockState(pos.below());
        boolean ground = below.is(BlockTags.ANIMALS_SPAWNABLE_ON)
                || Species.of(type) == Species.CRAYFISH && (below.is(BlockTags.SAND) || below.is(BlockTags.DIRT));
        return ground && (reason == MobSpawnType.SPAWNER || level.getRawBrightness(pos, 0) > 8);
    }

    /** The items this species eats, breeds with and follows. */
    public static TagKey<Item> foodTag(Species species) {
        return TagKey.create(Registries.ITEM, com.itmecasey.heirloompastures.version.Ids.of(ModInfo.ID, "food/" + species.id()));
    }

    @Override
    public void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.2, net.minecraft.world.item.crafting.Ingredient.of(foodTag(species())), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(foodTag(species()));
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return Pastures.ANIMALS.get(species()).get().create(level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // birds flap instead of dropping
        Vec3 motion = getDeltaMovement();
        if (species().is(Species.Trait.BIRD) && !onGround() && motion.y < 0) {
            setDeltaMovement(motion.multiply(1.0, 0.6, 1.0));
        }
    }

    @SuppressWarnings("deprecation") // deprecated on Forge, whose own method asks this one
    @Override
    public boolean canBreatheUnderwater() {
        return species().is(Species.Trait.AQUATIC) || super.canBreatheUnderwater();
    }

    @Override
    public boolean causeFallDamage(float distance, float modifier, DamageSource source) {
        return !species().is(Species.Trait.BIRD) && super.causeFallDamage(distance, modifier, source);
    }

    @Override
    public SoundEvent getAmbientSound() {
        return Sounds.of(species(), Sounds.Voice.AMBIENT);
    }

    @Override
    public SoundEvent getHurtSound(DamageSource source) {
        return Sounds.of(species(), Sounds.Voice.HURT);
    }

    @Override
    public SoundEvent getDeathSound() {
        return Sounds.of(species(), Sounds.Voice.DEATH);
    }

    protected SoundEvent getStepSound() {
        return Sounds.of(species(), Sounds.Voice.STEP);
    }

    @Override
    public void playStepSound(BlockPos pos, BlockState state) {
        SoundEvent step = getStepSound();
        if (step != null) {
            playSound(step, 0.15F, 1.0F);
        }
    }
}
