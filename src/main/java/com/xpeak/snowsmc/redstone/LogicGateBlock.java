package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Puertas logicas. Las de dos entradas leen los lados izquierdo y derecho; la NOT lee la de detras. */
public class LogicGateBlock extends CircuitBlock {
    public enum Kind {
        AND("and"), OR("or"), XOR("xor"), NAND("nand"), NOR("nor"), XNOR("xnor"), NOT("not");

        public final String id;

        Kind(String id) {
            this.id = id;
        }

        public boolean eval(boolean back, boolean a, boolean b) {
            return switch (this) {
                case AND -> a && b;
                case OR -> a || b;
                case XOR -> a ^ b;
                case NAND -> !(a && b);
                case NOR -> !(a || b);
                case XNOR -> a == b;
                case NOT -> !back;
            };
        }
    }

    public final Kind kind;

    public LogicGateBlock(Properties props, Kind kind) {
        super(props);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(POWERED, false));
    }

    @Override
    protected boolean shouldTurnOn(Level level, BlockPos pos, BlockState state) {
        return kind.eval(back(level, pos, state) > 0, left(level, pos, state) > 0, right(level, pos, state) > 0);
    }
}
