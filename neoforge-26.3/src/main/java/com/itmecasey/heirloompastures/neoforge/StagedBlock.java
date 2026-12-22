package com.itmecasey.heirloompastures.neoforge;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** A block with a few looks, picked by its {@code stage} property. */
public abstract class StagedBlock extends Block {
    private StagedBlock(Properties properties) {
        super(properties);
    }

    public static Block of(int stages, Properties properties) {
        if (stages < 2) {
            return new Block(properties);
        }
        IntegerProperty stage = IntegerProperty.create("stage", 0, stages - 1);
        // The state definition is built inside Block's constructor, before fields are set, so the property is captured here.
        return new StagedBlock(properties) {
            @Override
            protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
                builder.add(stage);
            }
        };
    }
}
