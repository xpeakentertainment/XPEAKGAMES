package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Pantalla de senal: ensena en sus cuatro caras el numero (0 a 15) de la senal mas fuerte que le llega. */
public class SignalDisplayBlock extends Block {
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 15);

    public SignalDisplayBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(LEVEL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(LEVEL, ctx.getLevel().getBestNeighborSignal(ctx.getClickedPos()));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (level.isClientSide) return;
        int sig = level.getBestNeighborSignal(pos);
        if (sig != state.getValue(LEVEL)) level.setBlock(pos, state.setValue(LEVEL, sig), 2);
    }
}
