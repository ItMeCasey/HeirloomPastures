package com.itmecasey.heirloompastures.neoforge;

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
        FEED_TROUGH(Block.box(0, 0, 3, 16, 8, 13)),
        WATER_TROUGH(Block.box(0, 0, 3, 16, 8, 13)),
        NESTING_BOX(Block.box(1, 0, 1, 15, 8, 15)),
        INCUBATOR(Block.box(1, 0, 1, 15, 14, 15)),
        MILKING_STOOL(Block.box(3, 0, 3, 13, 9, 13)),
        LEAD_POST(Block.box(6, 0, 6, 10, 16, 10)),
        SALT_LICK(Block.box(4, 0, 4, 12, 10, 12)),
        ANIMAL_CRATE(Block.box(1, 0, 1, 15, 14, 15));

        final VoxelShape shape;

        Kind(VoxelShape shape) {
            this.shape = shape;
        }

        boolean holds() {
            return ordinal() <= INCUBATOR.ordinal();
        }
    }

    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 1);
    private final Kind kind;

    CareBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
    }

    public Kind kind() {
        return kind;
    }

    public IntegerProperty stage() {
        return STAGE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return kind.shape;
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
            if (entity instanceof CareBlockEntity care && world.getGameTime() % Settings.careInterval.get() == 0) {
                care.work();
            }
        };
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CareBlockEntity care)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        boolean server = !level.isClientSide();
        switch (kind) {
            case FEED_TROUGH -> {
                if (Husbandry.isFeed(stack) || stack.is(Items.WHEAT)) {
                    if (server && care.addFeed()) {
                        stack.consume(1, player);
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
                        stack.consume(1, player);
                    }
                    return InteractionResult.SUCCESS;
                }
            }
            default -> {
            }
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (kind == Kind.LEAD_POST) {
            return level.isClientSide() ? InteractionResult.SUCCESS : LeadItem.bindPlayerMobs(player, level, pos);
        }
        if ((kind == Kind.NESTING_BOX || kind == Kind.INCUBATOR) && state.getValue(STAGE) > 0) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CareBlockEntity care) {
                for (ItemStack egg : care.takeAll()) {
                    player.getInventory().placeItemBackInInventory(egg, net.minecraft.util.Prediction.SERVER_ONLY);
                }
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
}
