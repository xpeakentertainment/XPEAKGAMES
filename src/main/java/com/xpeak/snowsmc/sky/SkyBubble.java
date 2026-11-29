package com.xpeak.snowsmc.sky;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Burbuja del cielo: recoge al que se cae por las nubes y lo lleva flotando hasta la nube mas cercana. */
public class SkyBubble extends Entity {
    private Vec3 target;
    public boolean released;
    public int life;

    public SkyBubble(EntityType<? extends SkyBubble> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public void setTarget(Vec3 t) {
        this.target = t;
    }

    public Vec3 target() {
        return target;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        life++;
        if (level().isClientSide) {
            if (random.nextInt(2) == 0)
                level().addParticle(ParticleTypes.BUBBLE_POP, getX() + (random.nextDouble() - 0.5) * 1.4, getY() + random.nextDouble() * 2.0,
                        getZ() + (random.nextDouble() - 0.5) * 1.4, 0.0, 0.02, 0.0);
            return;
        }
        Entity rider = getFirstPassenger();
        if (target == null || rider == null && life > 5) {
            pop();
            return;
        }
        Vec3 to = target.subtract(position());
        double d = to.length();
        Vec3 step;
        if (life < 20) step = new Vec3(0.0, 0.05 + life * 0.012, 0.0); // primero frena la caida y sube un poco
        else step = d < 1e-3 ? Vec3.ZERO : to.scale(Math.min(0.6, d * 0.08 + 0.12) / d);
        if (d < 0.7 || life > 900) {
            arrive();
            return;
        }
        setDeltaMovement(step);
        setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
        if (rider != null) rider.resetFallDistance();
    }

    private void arrive() {
        Entity rider = getFirstPassenger();
        released = true;
        ejectPassengers();
        if (rider != null && target != null) {
            if (rider instanceof ServerPlayer sp) sp.connection.teleport(target.x, target.y, target.z, sp.getYRot(), sp.getXRot());
            else rider.teleportTo(target.x, target.y, target.z);
            rider.resetFallDistance();
            rider.setDeltaMovement(Vec3.ZERO);
        }
        pop();
    }

    private void pop() {
        released = true;
        ejectPassengers();
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.BUBBLE_POP, getX(), getY() + 1.0, getZ(), 30, 0.6, 0.8, 0.6, 0.05);
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 1.5F, 1.0F);
        }
        discard();
    }

    @Override
    public double getPassengersRidingOffset() {
        return 0.25;
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("TX")) target = new Vec3(tag.getDouble("TX"), tag.getDouble("TY"), tag.getDouble("TZ"));
        life = tag.getInt("Life");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (target != null) {
            tag.putDouble("TX", target.x);
            tag.putDouble("TY", target.y);
            tag.putDouble("TZ", target.z);
        }
        tag.putInt("Life", life);
    }
}
