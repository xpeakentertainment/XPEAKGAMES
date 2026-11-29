package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Interruptor (biestable T): cada pulso por detras enciende o apaga la salida. Un boton se convierte en una palanca. */
public class ToggleBlock extends EdgeBlock {
    public ToggleBlock(Properties props) {
        super(props);
        registerDefaultState(defaults(stateDefinition.any()));
    }

    @Override
    protected Property<?>[] extraProperties() {
        return new Property<?>[]{INPUT};
    }

    @Override
    protected BlockState onRise(Level level, BlockPos pos, BlockState s) {
        return s.setValue(POWERED, !s.getValue(POWERED));
    }
}
