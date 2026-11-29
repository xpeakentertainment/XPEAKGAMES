package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Placa que reacciona cuando la entrada de detras se enciende (flanco de subida). INPUT recuerda como estaba la entrada. */
public abstract class EdgeBlock extends CircuitBlock {
    public static final BooleanProperty INPUT = BooleanProperty.create("input");

    protected EdgeBlock(Properties props) {
        super(props);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        checkTickOnNeighbor(level, pos, state);
    }

    @Override
    protected void checkTickOnNeighbor(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) return;
        boolean in = back(level, pos, state) > 0;
        boolean was = state.getValue(INPUT);
        BlockState s = state;
        if (in != was) s = s.setValue(INPUT, in);
        s = onSides(level, pos, s);
        if (in && !was) s = onRise(level, pos, s);
        if (s != state) set(level, pos, s);
    }

    /** Se ha encendido la entrada de detras. */
    protected abstract BlockState onRise(Level level, BlockPos pos, BlockState s);

    /** Las entradas de los lados (por defecto, nada). */
    protected BlockState onSides(Level level, BlockPos pos, BlockState s) {
        return s;
    }

    @Override
    protected boolean shouldTurnOn(Level level, BlockPos pos, BlockState state) {
        return state.getValue(POWERED);
    }

    protected static BlockState defaults(BlockState s) {
        return s.setValue(FACING, Direction.NORTH).setValue(POWERED, false).setValue(INPUT, false);
    }
}
