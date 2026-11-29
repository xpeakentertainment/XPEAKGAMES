package com.xpeak.snowsmc.aqua;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Portal de Aquaria (3x3). El del Santuario Hundido (fondo del pozo de 5 bloques) lleva a Aquaria; el de la gruta de llegada
 * de Aquaria te devuelve al santuario por el que entraste. Para el agua es solido: el agua de encima no lo borra.
 */
public class AquaPortalBlock extends Block {
    public final boolean returning;

    public AquaPortalBlock(Properties p, boolean returning) {
        super(p);
        this.returning = returning;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer p) || p.isPassenger()) return;
        AquaRealm.queue(p, pos, returning);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        for (int i = 0; i < 2; i++)
            level.addParticle(r.nextBoolean() ? ParticleTypes.BUBBLE : ParticleTypes.GLOW, pos.getX() + r.nextDouble(), pos.getY() + 0.9D,
                    pos.getZ() + r.nextDouble(), 0, 0.06D, 0);
        if (r.nextInt(4) == 0)
            level.addParticle(ParticleTypes.NAUTILUS, pos.getX() + r.nextDouble(), pos.getY() + 1.5D, pos.getZ() + r.nextDouble(), 0, -0.5D, 0);
    }
}
