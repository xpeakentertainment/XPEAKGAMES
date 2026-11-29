package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

/** Temporizador (reloj): da un pulso cada cierto tiempo. Con senal por detras se para. Clic derecho: cambia el tiempo. */
public class TimerBlock extends CircuitBlock {
    public static final IntegerProperty PERIOD = IntegerProperty.create("period", 0, 7);
    /** Ticks entre pulsos: 0,5 s, 1 s, 2 s, 3 s, 5 s, 10 s, 30 s, 60 s. */
    public static final int[] TICKS = {10, 20, 40, 60, 100, 200, 600, 1200};
    public static final int PULSE = 4;

    public TimerBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false).setValue(PERIOD, 1));
    }

    @Override
    protected Property<?>[] extraProperties() {
        return new Property<?>[]{PERIOD};
    }

    public static boolean paused(Level level, BlockPos pos, BlockState s) {
        return back(level, pos, s) > 0;
    }

    private void schedule(Level level, BlockPos pos, int delay) {
        if (!level.getBlockTicks().hasScheduledTick(pos, this)) level.scheduleTick(pos, this, Math.max(1, delay));
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!old.is(this) && !level.isClientSide) schedule(level, pos, TICKS[state.getValue(PERIOD)]);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
    }

    @Override
    protected void checkTickOnNeighbor(Level level, BlockPos pos, BlockState state) {
        if (paused(level, pos, state)) {
            if (state.getValue(POWERED)) set(level, pos, state.setValue(POWERED, false));
        } else schedule(level, pos, 2);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (paused(level, pos, state)) {
            if (state.getValue(POWERED)) level.setBlock(pos, state.setValue(POWERED, false), 2);
            return;
        }
        if (state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, false), 2);
            level.scheduleTick(pos, this, Math.max(1, TICKS[state.getValue(PERIOD)] - PULSE));
        } else {
            level.setBlock(pos, state.setValue(POWERED, true), 2);
            level.scheduleTick(pos, this, PULSE);
        }
    }

    @Override
    protected boolean hasConfig() {
        return true;
    }

    @Override
    protected Component configure(Level level, BlockPos pos, BlockState state, Player player) {
        int p = (state.getValue(PERIOD) + (player.isShiftKeyDown() ? 7 : 1)) % 8;
        level.setBlock(pos, state.setValue(PERIOD, p), 3);
        return Component.translatable("snowsmc.redstone.timer.mode", secs(TICKS[p]));
    }
}
