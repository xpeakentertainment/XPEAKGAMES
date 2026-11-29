package com.xpeak.snowsmc.story;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Altar del Guardian: en el centro de la camara sellada. Cuando se rompe el sello, el Guardian de la Llave despierta junto a el. */
public class KeeperAltarBlock extends Block {
    public static final BooleanProperty AWAKENED = BooleanProperty.create("awakened");
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 4, 15), Block.box(3, 4, 3, 13, 12, 13), Block.box(1, 12, 1, 15, 15, 15));

    public KeeperAltarBlock(Properties p) {
        super(p);
        this.registerDefaultState(this.stateDefinition.any().setValue(AWAKENED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(AWAKENED);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (state.getValue(AWAKENED)) return;
        if (r.nextInt(3) == 0)
            level.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5D + (r.nextDouble() - 0.5D), pos.getY() + 1.6D,
                    pos.getZ() + 0.5D + (r.nextDouble() - 0.5D), 0, -0.4D, 0);
    }
}
