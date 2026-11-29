package com.xpeak.snowsmc.aqua;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Membrana de burbuja: la cupula de las aldeas de Aquaria. Se atraviesa como si no estuviera, pero es "solida" para el agua
 * (forceSolidOn), asi que el agua de fuera no entra y dentro hay aire. Entre dos membranas no se dibujan las caras.
 */
public class BubbleMembraneBlock extends HalfTransparentBlock {
    public BubbleMembraneBlock(Properties p) {
        super(p);
    }

    @Override
    public boolean skipRendering(BlockState state, BlockState other, Direction dir) {
        return other.is(this) || super.skipRendering(state, other, dir);
    }
}
