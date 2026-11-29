package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Rompebloques: con un pulso de redstone rompe el bloque que tiene delante (como un pico de diamante) y suelta lo que da. */
public class BreakerBlock extends DirectionalBlock {
    public static final BooleanProperty TRIGGERED = BlockStateProperties.TRIGGERED;

    public BreakerBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TRIGGERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, TRIGGERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getNearestLookingDirection().getOpposite());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        boolean powered = level.hasNeighborSignal(pos);
        boolean triggered = state.getValue(TRIGGERED);
        if (powered && !triggered) {
            level.scheduleTick(pos, this, 2);
            level.setBlock(pos, state.setValue(TRIGGERED, true), 4);
        } else if (!powered && triggered) level.setBlock(pos, state.setValue(TRIGGERED, false), 4);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        breakInFront(level, pos, state.getValue(FACING));
    }

    /** Rompe el bloque de delante si se puede (no la roca madre ni los liquidos). Publico para las pruebas. */
    public static boolean breakInFront(ServerLevel level, BlockPos pos, Direction facing) {
        BlockPos t = pos.relative(facing);
        BlockState ts = level.getBlockState(t);
        float hard = ts.getDestroySpeed(level, t);
        if (ts.isAir() || hard < 0.0F || hard > 50.0F || ts.getBlock() instanceof LiquidBlock) return false;
        BlockEntity be = ts.hasBlockEntity() ? level.getBlockEntity(t) : null;
        Block.dropResources(ts, level, t, be, null, new ItemStack(Items.DIAMOND_PICKAXE));
        level.levelEvent(2001, t, Block.getId(ts));
        level.setBlock(t, ts.getFluidState().createLegacyBlock(), 3);
        return true;
    }
}
