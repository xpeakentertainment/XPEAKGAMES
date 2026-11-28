package com.xpeak.snowsmc.story;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Portal del Umbral: lleva a The Outer End. En The Outer End (tras vencer al jefe) te devuelve a casa y empieza el final. */
public class ThresholdPortalBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 6, 0, 16, 12, 16);

    public ThresholdPortalBlock(Properties p) {
        super(p);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer p) || p.isPassenger() || p.isOnPortalCooldown()) return;
        p.setPortalCooldown();
        if (level.dimension() == OuterEnd.LEVEL) OuterEnd.leave(p, true);
        else OuterEnd.enter(p);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        for (int i = 0; i < 2; i++)
            level.addParticle(r.nextBoolean() ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.FLAME, pos.getX() + r.nextDouble(), pos.getY() + 0.8D,
                    pos.getZ() + r.nextDouble(), 0, 0.05D, 0);
    }
}
