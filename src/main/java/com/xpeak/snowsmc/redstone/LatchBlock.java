package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Memoria RS: la entrada de la izquierda enciende (S) y la de la derecha apaga (R). La salida se queda como estaba. */
public class LatchBlock extends EdgeBlock {
    public LatchBlock(Properties props) {
        super(props);
        registerDefaultState(defaults(stateDefinition.any()));
    }

    @Override
    protected Property<?>[] extraProperties() {
        return new Property<?>[]{INPUT};
    }

    @Override
    protected BlockState onRise(Level level, BlockPos pos, BlockState s) {
        return s.setValue(POWERED, true); // la de detras tambien enciende
    }

    @Override
    protected BlockState onSides(Level level, BlockPos pos, BlockState s) {
        boolean set = left(level, pos, s) > 0, reset = right(level, pos, s) > 0;
        if (set && !reset) return s.setValue(POWERED, true);
        if (reset && !set) return s.setValue(POWERED, false);
        return s;
    }
}
