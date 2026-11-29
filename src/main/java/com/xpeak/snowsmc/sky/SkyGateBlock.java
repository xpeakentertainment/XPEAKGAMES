package com.xpeak.snowsmc.sky;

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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Puerta del Cielo (arriba del todo de la Sky Stairway: te lleva a la dimension del cielo) y Puerta de Bajada (en el cielo,
 * al final de las escaleras de bajada: te devuelve a lo alto de la escalera). Se cruzan andando.
 */
public class SkyGateBlock extends Block {
    public final boolean returning;

    public SkyGateBlock(Properties props, boolean returning) {
        super(props);
        this.returning = returning;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity e) {
        if (level.isClientSide || !(e instanceof ServerPlayer p) || p.isPassenger() || p.isVehicle()) return;
        if (!SkyRealm.gateReady(p)) return;
        // el viaje se hace en el tick del jugador (no a mitad de su movimiento, que lo deshace)
        SkyRealm.queue(p, pos, returning);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        for (int i = 0; i < 2; i++)
            level.addParticle(returning ? ParticleTypes.END_ROD : ParticleTypes.CLOUD, pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble(),
                    pos.getZ() + r.nextDouble(), 0.0, returning ? -0.02 : 0.03, 0.0);
    }
}
