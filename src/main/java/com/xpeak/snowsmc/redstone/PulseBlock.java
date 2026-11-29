package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

/** Generador de pulsos: cada vez que se enciende la entrada da un pulso corto (de 0,1 a 2 s), aunque la entrada siga encendida. */
public class PulseBlock extends EdgeBlock {
    public static final IntegerProperty LENGTH = IntegerProperty.create("length", 0, 4);
    public static final int[] TICKS = {2, 5, 10, 20, 40};

    public PulseBlock(Properties props) {
        super(props);
        registerDefaultState(defaults(stateDefinition.any()).setValue(LENGTH, 0));
    }

    @Override
    protected Property<?>[] extraProperties() {
        return new Property<?>[]{INPUT, LENGTH};
    }

    @Override
    protected BlockState onRise(Level level, BlockPos pos, BlockState s) {
        level.scheduleTick(pos, this, TICKS[s.getValue(LENGTH)]);
        return s.setValue(POWERED, true);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED)) level.setBlock(pos, state.setValue(POWERED, false), 2);
    }

    @Override
    protected boolean hasConfig() {
        return true;
    }

    @Override
    protected Component configure(Level level, BlockPos pos, BlockState state, Player player) {
        int l = (state.getValue(LENGTH) + (player.isShiftKeyDown() ? 4 : 1)) % 5;
        level.setBlock(pos, state.setValue(LENGTH, l), 3);
        return Component.translatable("snowsmc.redstone.pulse.mode", secs(TICKS[l]));
    }
}
