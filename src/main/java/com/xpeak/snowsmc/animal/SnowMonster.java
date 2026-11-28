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
                .add(Attributes.ATTACK_DAMAGE, Math.max(1.0D, s.attack()))
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.ARMOR, 4.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && "poison".equals(spec().hitEffect()) && target instanceof LivingEntity le) {
            le.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0), this);
        }
        return hit;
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
