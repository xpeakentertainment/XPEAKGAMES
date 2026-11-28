package com.xpeak.snowsmc.animal;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Mobs hostiles nuevos del Nether y del End (escorpion de ceniza, mantis del End). */
public class SnowMonster extends Monster implements SnowCreature {
    private AnimalSpec spec;

    public SnowMonster(EntityType<? extends SnowMonster> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    @Override
    public AnimalSpec spec() {
        if (spec == null) spec = ModAnimals.spec(this.getType());
        return spec;
    }

    public static AttributeSupplier.Builder attributes(AnimalSpec s) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, s.health())
                .add(Attributes.MOVEMENT_SPEED, s.speed())
                .add(Attributes.FLYING_SPEED, s.flySpeed() > 0 ? s.flySpeed() : 0.4D)
                .add(Attributes.ATTACK_DAMAGE, Math.max(1.0D, s.attack()))
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.ARMOR, 4.0D);
    }

    /** Efectos al golpear y ataques a distancia, escritos en el campo hitEffect (p. ej. "freeze_shoot_slow"). */
    public boolean has(String token) {
        return spec().hitEffect().contains(token);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        if (has("shoot_")) this.goalSelector.addGoal(1, new SnowRangedGoal(this));
        if (spec().flying()) {
            this.goalSelector.addGoal(2, new SnowFlyingMonster.FlyAttackGoal(this));
            this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 1.0D));
        } else {
            this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, false));
            this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        }
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        float before = target instanceof LivingEntity l ? l.getHealth() : 0F;
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity le) applyHit(this, le, before - le.getHealth());
        return hit;
    }

    static void applyHit(SnowMonster m, LivingEntity le, float dealt) {
        if (m.has("poison")) le.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0), m);
        if (m.has("slow")) le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1), m);
        if (m.has("hunger")) {
            le.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 1), m);
            le.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0), m);
        }
        if (m.has("fire")) le.setSecondsOnFire(4);
        if (m.has("wither")) le.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0), m);
        if (m.has("blind")) le.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0), m);
        if (m.has("freeze")) {
            le.setTicksFrozen(Math.min(le.getTicksRequiredToFreeze() + 120, le.getTicksFrozen() + 160));
            le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2), m);
        }
        if (m.has("drain") && dealt > 0) m.heal(dealt * 0.6F);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AnimalSpec.sound(spec().ambientSound());
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AnimalSpec.sound(spec().hurtSound());
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AnimalSpec.sound(spec().deathSound());
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * spec().pitch();
    }
}
