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

/** Aleatorio: con cada pulso por detras, la salida se enciende o se apaga al azar (o saca una fuerza al azar de 1 a 15). */
public class RandomizerBlock extends EdgeBlock {
    public static final BooleanProperty ANALOG = BooleanProperty.create("analog");
    public static final IntegerProperty STRENGTH = IntegerProperty.create("strength", 0, 15);

    public RandomizerBlock(Properties props) {
        super(props);
        registerDefaultState(defaults(stateDefinition.any()).setValue(ANALOG, false).setValue(STRENGTH, 15));
    }

    @Override
    protected Property<?>[] extraProperties() {
        return new Property<?>[]{INPUT, ANALOG, STRENGTH};
    }

    @Override
    protected BlockState onRise(Level level, BlockPos pos, BlockState s) {
        if (s.getValue(ANALOG)) return s.setValue(POWERED, true).setValue(STRENGTH, 1 + level.random.nextInt(15));
        return s.setValue(POWERED, level.random.nextBoolean()).setValue(STRENGTH, 15);
    }

    @Override
    protected int getOutputSignal(BlockGetter level, BlockPos pos, BlockState state) {
        return state.getValue(STRENGTH);
    }

    @Override
    protected boolean hasConfig() {
        return true;
    }

    @Override
    protected Component configure(Level level, BlockPos pos, BlockState state, Player player) {
        boolean a = !state.getValue(ANALOG);
        level.setBlock(pos, state.setValue(ANALOG, a).setValue(STRENGTH, 15), 3);
        return Component.translatable("snowsmc.redstone.randomizer.mode." + (a ? "analog" : "digital"));
    }
}
