package com.xpeak.snowsmc.animal;

import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumSet;

/** Mobs hostiles que vuelan (espectros, murcielago vampiro). */
public class SnowFlyingMonster extends SnowMonster {
    public SnowFlyingMonster(EntityType<? extends SnowFlyingMonster> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    /** Vuela hacia el objetivo y le golpea al llegar. */
    public static class FlyAttackGoal extends Goal {
        private final SnowMonster mob;
        private int cooldown;

        public FlyAttackGoal(SnowMonster mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = mob.getTarget();
            return t != null && t.isAlive();
        }

        @Override
        public void tick() {
            LivingEntity t = mob.getTarget();
            if (t == null) return;
            mob.getLookControl().setLookAt(t, 30.0F, 30.0F);
            double reach = mob.getBbWidth() * 0.5D + t.getBbWidth() * 0.5D + 1.2D;
            boolean ranged = mob.has("shoot_");
            double keep = ranged ? 5.0D : 0.0D;
            double d = mob.distanceTo(t);
            if (d > keep) mob.getMoveControl().setWantedPosition(t.getX(), t.getY() + t.getBbHeight() * 0.6D, t.getZ(), 1.2D);
            if (cooldown > 0) cooldown--;
            if (d < reach && cooldown <= 0) {
                mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                mob.doHurtTarget(t);
                cooldown = 20;
            }
        }
    }
}
