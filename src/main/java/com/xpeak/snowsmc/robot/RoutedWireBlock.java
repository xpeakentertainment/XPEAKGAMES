package com.xpeak.snowsmc.robot;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * Redstone dirigida: la crea el Brazo de redstone al tocar un cable de redstone. Recoge la senal de los lados que NO son
 * salida y la manda solo hacia sus salidas (perdiendo 1, como la redstone). Cada toque con el brazo cambia las salidas:
 * todas, norte, este, sur, oeste, norte-sur y este-oeste. Asi, en un cruce, decides de verdad hacia donde va la senal.
 */
public class RoutedWireBlock extends Block {
    public static final IntegerProperty MODE = IntegerProperty.create("mode", 0, 6);
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    public static final int MODES = 7;
    private static final Direction N = Direction.NORTH, E = Direction.EAST, S = Direction.SOUTH, W = Direction.WEST;
    private static final Direction[][] OUT = {{N, E, S, W}, {N}, {E}, {S}, {W}, {N, S}, {E, W}};
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);

    public RoutedWireBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(MODE, 0).setValue(POWER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(MODE, POWER);
    }

    public static Direction[] outputs(BlockState s) {
        return OUT[s.getValue(MODE)];
    }

    public static boolean outputs(BlockState s, Direction d) {
        for (Direction o : outputs(s)) if (o == d) return true;
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
        return canSupportRigidBlock(l, p.below());
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState s, Direction d, BlockState ns, LevelAccessor l, BlockPos p, BlockPos np) {
        return d == Direction.DOWN && !canSurvive(s, l, p) ? Blocks.AIR.defaultBlockState() : s;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean isSignalSource(BlockState s) {
        return true;
    }

    /** {@code dir} va del que pregunta hacia este bloque: el que pregunta esta en pos.relative(dir.getOpposite()). */
    @Override
    @SuppressWarnings("deprecation")
    public int getSignal(BlockState s, BlockGetter l, BlockPos p, Direction dir) {
        return dir.getAxis().isHorizontal() && outputs(s, dir.getOpposite()) ? s.getValue(POWER) : 0;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getDirectSignal(BlockState s, BlockGetter l, BlockPos p, Direction dir) {
        return getSignal(s, l, p, dir);
    }

    @Override
    public boolean canConnectRedstone(BlockState s, BlockGetter l, BlockPos p, @Nullable Direction d) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState s, Level l, BlockPos p, Block b, BlockPos from, boolean moving) {
        if (l.isClientSide) return;
        if (!s.canSurvive(l, p)) {
            dropResources(s, l, p);
            l.removeBlock(p, false);
            return;
        }
        update(l, p, s);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onPlace(BlockState s, Level l, BlockPos p, BlockState old, boolean moving) {
        if (!l.isClientSide && !old.is(this)) update(l, p, s);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState s, Level l, BlockPos p, BlockState ns, boolean moving) {
        super.onRemove(s, l, p, ns, moving);
        if (!moving && !ns.is(this) && !l.isClientSide) {
            l.updateNeighborsAt(p, this);
            for (Direction d : Direction.Plane.HORIZONTAL) l.updateNeighborsAt(p.relative(d), this);
        }
    }

    /** Senal que entra por los lados que no son salida. */
    public static int input(Level l, BlockPos p, BlockState s) {
        int in = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (outputs(s, d)) continue;
            BlockPos n = p.relative(d);
            BlockState ns = l.getBlockState(n);
            int v = ns.is(Blocks.REDSTONE_WIRE) ? ns.getValue(RedStoneWireBlock.POWER) : l.getSignal(n, d);
            in = Math.max(in, v);
        }
        return in;
    }

    public static void update(Level l, BlockPos p, BlockState s) {
        int power = Math.max(0, input(l, p, s) - 1);
        if (power != s.getValue(POWER)) {
            l.setBlock(p, s.setValue(POWER, power), 2);
            notifyAround(l, p, s.getBlock());
        }
    }

    public static void notifyAround(Level l, BlockPos p, Block b) {
        l.updateNeighborsAt(p, b);
        for (Direction d : Direction.Plane.HORIZONTAL) l.updateNeighborsAt(p.relative(d), b);
    }

    /** Siguiente modo (lo usa el Brazo de redstone). */
    public static BlockState cycle(Level l, BlockPos p, BlockState s) {
        BlockState n = s.setValue(MODE, (s.getValue(MODE) + 1) % MODES).setValue(POWER, 0);
        l.setBlock(p, n, 3);
        notifyAround(l, p, n.getBlock());
        update(l, p, n);
        return l.getBlockState(p);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState s, HitResult t, BlockGetter l, BlockPos p, net.minecraft.world.entity.player.Player pl) {
        return new ItemStack(Items.REDSTONE);
    }
}
