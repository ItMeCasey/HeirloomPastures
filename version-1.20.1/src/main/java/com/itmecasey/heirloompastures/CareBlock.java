package com.itmecasey.heirloompastures;

import com.itmecasey.heirloompastures.compat.Mc;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LeadItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The blocks that look after animals. {@code stage} is 1 while a trough, nesting box or incubator holds something. */
public final class CareBlock extends Block implements EntityBlock {
    public enum Kind {
        FEED_TROUGH, WATER_TROUGH, NESTING_BOX, INCUBATOR, MILKING_STOOL, LEAD_POST, SALT_LICK, ANIMAL_CRATE;

        boolean holds() {
            return ordinal() <= INCUBATOR.ordinal();
        }
    }

    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 1);
    private final Kind kind;
    private final VoxelShape[] shapes;

    CareBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        this.shapes = ModelShapes.block(kind.name().toLowerCase(Locale.ROOT));
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
    }

    public Kind kind() {
        return kind;
    }

    public IntegerProperty stage() {
        return STAGE;
    }

    @Override
    public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(STAGE)];
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return kind.holds() ? new CareBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || !kind.holds()) {
            return null;
        }
        return (world, pos, blockState, entity) -> {
            if (!(entity instanceof CareBlockEntity care)) {
                return;
            }
            if (world.getGameTime() % Settings.careInterval.get() == 0) {
                care.work();
            }
            // piped water and anything else that arrived without a change of our own
            if (world.getGameTime() % 5 == 0) {
                care.sync();
            }
        };
    }

    private InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CareBlockEntity care)) {
            return null;
        }
        boolean server = !level.isClientSide();
        switch (kind) {
            case FEED_TROUGH -> {
                if (Husbandry.isFeed(stack) || stack.is(Items.WHEAT)) {
                    if (server && care.addFeed()) {
                        Clamp.consume(stack, 1, player);
                        level.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                    }
                    return InteractionResult.SUCCESS;
                }
            }
            case WATER_TROUGH -> {
                if (stack.is(Items.WATER_BUCKET)) {
                    if (server) {
                        care.fill();
                        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                    }
                    return InteractionResult.SUCCESS;
                }
            }
            case INCUBATOR -> {
                if (CareBlockEntity.hatchOf(stack) != null) {
                    if (server && care.addEgg(stack, Settings.incubatorCapacity.get())) {
                        Clamp.consume(stack, 1, player);
                    }
                    return InteractionResult.SUCCESS;
                }
            }
            default -> {
            }
        }
        return null;
    }

    private InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (kind == Kind.LEAD_POST) {
            return level.isClientSide() ? InteractionResult.SUCCESS : LeadItem.bindPlayerMobs(player, level, pos);
        }
        if ((kind == Kind.NESTING_BOX || kind == Kind.INCUBATOR) && state.getValue(STAGE) > 0) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CareBlockEntity care) {
                for (ItemStack egg : care.takeAll()) {
                    Mc.give(player, egg);
                }
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof CareBlockEntity care) {
            care.preRemoveSideEffects(pos, state);
        }
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        InteractionResult result = useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit);
        if (result != null) {
            return result;
        }
        return hand == InteractionHand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;
    }
}
