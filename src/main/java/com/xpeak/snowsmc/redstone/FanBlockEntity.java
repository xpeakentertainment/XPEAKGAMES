package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FanBlockEntity extends BlockEntity {
    public static int pushes;

    public FanBlockEntity(BlockPos pos, BlockState state) {
        super(RedstoneContent.FAN_BE.get(), pos, state);
    }

    /** Hasta donde llega el aire (se para en el primer bloque solido). */
    public static int reach(Level level, BlockPos pos, Direction d) {
        for (int i = 1; i <= FanBlock.RANGE; i++) {
            BlockPos p = pos.relative(d, i);
            if (level.getBlockState(p).isCollisionShapeFullBlock(level, p)) return i - 1;
        }
        return FanBlock.RANGE;
    }

    public static void tick(Level level, BlockPos pos, BlockState state) {
        if (!state.getValue(FanBlock.POWERED)) return;
        Direction d = state.getValue(FanBlock.FACING);
        int len = reach(level, pos, d);
        if (len <= 0) return;
        AABB box = new AABB(pos.relative(d)).expandTowards(d.getStepX() * (len - 1), d.getStepY() * (len - 1), d.getStepZ() * (len - 1));
        Vec3 center = Vec3.atCenterOf(pos);
        for (Entity e : level.getEntitiesOfClass(Entity.class, box)) {
            if (e instanceof Player p && (p.isSpectator() || p.getAbilities().flying)) continue;
            if (!e.isControlledByLocalInstance() || e.isPassenger()) continue;
            double dist = e.position().distanceTo(center);
            double f = 0.085 * (1.0 - Math.min(1.0, dist / (len + 1.0)) * 0.6);
            Vec3 m = e.getDeltaMovement().add(d.getStepX() * f, d.getStepY() * f * 1.5, d.getStepZ() * f);
            if (m.length() > 0.9) m = m.normalize().scale(0.9);
            e.setDeltaMovement(m);
            if (d == Direction.UP) e.resetFallDistance();
            pushes++;
        }
        if (level.isClientSide && level.random.nextInt(3) == 0) {
            double s = 0.3;
            Vec3 o = Vec3.atCenterOf(pos).add(d.getStepX() * 0.6, d.getStepY() * 0.6, d.getStepZ() * 0.6);
            level.addParticle(ParticleTypes.CLOUD, o.x + (level.random.nextDouble() - 0.5) * 0.6, o.y + (level.random.nextDouble() - 0.5) * 0.6,
                    o.z + (level.random.nextDouble() - 0.5) * 0.6, d.getStepX() * s, d.getStepY() * s, d.getStepZ() * s);
        }
    }
}
