package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.ticks.TickPriority;

/** Retardador largo: como un repetidor, pero de 1 a 60 segundos. Clic derecho: cambia el retardo. */
public class DelayBlock extends CircuitBlock {
    public static final IntegerProperty DELAY = IntegerProperty.create("delay", 0, 7);
    public static final int[] TICKS = {20, 40, 60, 100, 200, 400, 600, 1200};

    public DelayBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false).setValue(DELAY, 0));
    }

    @Override
    protected Property<?>[] extraProperties() {
        return new Property<?>[]{DELAY};
    }

    @Override
    protected int getDelay(BlockState state) {
        return TICKS[state.getValue(DELAY)];
    }

    @Override
    protected boolean shouldTurnOn(Level level, BlockPos pos, BlockState state) {
        return back(level, pos, state) > 0;
    }

    /** Recuerda el ultimo cambio de la entrada: cuando pasa el tiempo, la salida copia la entrada. */
    @Override
    protected void checkTickOnNeighbor(Level level, BlockPos pos, BlockState state) {
        boolean on = shouldTurnOn(level, pos, state);
        if (on != state.getValue(POWERED) && !level.getBlockTicks().hasScheduledTick(pos, this))
            level.scheduleTick(pos, this, getDelay(state), TickPriority.HIGH);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean on = shouldTurnOn(level, pos, state);
        if (on != state.getValue(POWERED)) level.setBlock(pos, state.setValue(POWERED, on), 2);
    }

    @Override
    protected boolean hasConfig() {
        return true;
    }

    @Override
    protected Component configure(Level level, BlockPos pos, BlockState state, Player player) {
        int d = (state.getValue(DELAY) + (player.isShiftKeyDown() ? 7 : 1)) % 8;
        level.setBlock(pos, state.setValue(DELAY, d), 3);
        return Component.translatable("snowsmc.redstone.delay.mode", secs(TICKS[d]));
    }
}
