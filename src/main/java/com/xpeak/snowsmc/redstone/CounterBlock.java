package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Contador: cuenta los pulsos que entran por detras y saca la cuenta como fuerza de senal (0 a 15). Al llegar al limite
 * vuelve a 0. Un pulso por la derecha lo pone a cero. Clic derecho: cambia el limite (de 2 a 16).
 */
public class CounterBlock extends EdgeBlock {
    public static final IntegerProperty COUNT = IntegerProperty.create("count", 0, 15);
    public static final IntegerProperty LIMIT = IntegerProperty.create("limit", 2, 16);
    public static final BooleanProperty RESET = BooleanProperty.create("reset");

    public CounterBlock(Properties props) {
        super(props);
        registerDefaultState(defaults(stateDefinition.any()).setValue(COUNT, 0).setValue(LIMIT, 16).setValue(RESET, false));
    }

    @Override
    protected Property<?>[] extraProperties() {
        return new Property<?>[]{INPUT, COUNT, LIMIT, RESET};
    }

    @Override
    protected BlockState onRise(Level level, BlockPos pos, BlockState s) {
        int c = (s.getValue(COUNT) + 1) % s.getValue(LIMIT);
        return s.setValue(COUNT, c).setValue(POWERED, c > 0);
    }

    @Override
    protected BlockState onSides(Level level, BlockPos pos, BlockState s) {
        boolean r = right(level, pos, s) > 0;
        if (r != s.getValue(RESET)) {
            s = s.setValue(RESET, r);
            if (r) s = s.setValue(COUNT, 0).setValue(POWERED, false);
        }
        return s;
    }

    @Override
    protected int getOutputSignal(BlockGetter level, BlockPos pos, BlockState state) {
        return state.getValue(COUNT);
    }

    @Override
    protected boolean hasConfig() {
        return true;
    }

    @Override
    protected Component configure(Level level, BlockPos pos, BlockState state, Player player) {
        int l = state.getValue(LIMIT) + (player.isShiftKeyDown() ? -1 : 1);
        if (l > 16) l = 2;
        if (l < 2) l = 16;
        int c = Math.min(state.getValue(COUNT), l - 1);
        level.setBlock(pos, state.setValue(LIMIT, l).setValue(COUNT, c).setValue(POWERED, c > 0), 3);
        return Component.translatable("snowsmc.redstone.counter.mode", l, c);
    }
}
