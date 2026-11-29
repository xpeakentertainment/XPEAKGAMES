package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Cinta transportadora: lleva lo que tiene encima (objetos, criaturas y jugadores) hacia donde mira. Con redstone se para. */
public class ConveyorBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 4, 16);
    public static final double SPEED = 0.13;

    public ConveyorBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, POWERED);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection()).setValue(POWERED, ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        boolean p = level.hasNeighborSignal(pos);
        if (p != state.getValue(POWERED)) level.setBlock(pos, state.setValue(POWERED, p), 2);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity e) {
        if (state.getValue(POWERED) || e.getY() < pos.getY() + 0.15 || e.isShiftKeyDown()) return;
        push(e, state.getValue(FACING), pos);
    }

    /** Empuja la entidad por la cinta y la va centrando para que no se caiga por los lados. */
    public static void push(Entity e, Direction d, BlockPos pos) {
        Vec3 m = e.getDeltaMovement();
        double ax = d.getStepX(), az = d.getStepZ();
        double along = m.x * ax + m.z * az;
        double add = along < SPEED ? Math.min(0.05, SPEED - along) : 0.0;
        double cx = (pos.getX() + 0.5 - e.getX()) * 0.06, cz = (pos.getZ() + 0.5 - e.getZ()) * 0.06;
        e.setDeltaMovement(m.x + ax * add + (ax == 0 ? cx : 0), m.y, m.z + az * add + (az == 0 ? cz : 0));
    }
}
