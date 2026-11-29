package com.xpeak.snowsmc.animal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TryFindWaterGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Criatura acuatica de SnowMCPlus (tiburon, medusa, manta, caballito de mar, pulpo, pez linterna, anguila electrica...).
 * Nada como un delfin, fuera del agua da coletazos y se ahoga. Sus efectos van en hitEffect:
 * "sting" (pica al tocarla), "shock" (descarga), "ink" (suelta tinta y te ciega), "blind", "poison".
 */
public class SnowSwimmer extends WaterAnimal implements SnowCreature {
    private AnimalSpec spec;

    public SnowSwimmer(EntityType<? extends SnowSwimmer> type, Level level) {
        super(type, level);
        this.moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02F, 0.1F, true);
        this.lookControl = new SmoothSwimmingLookControl(this, 10);
    }

    @Override
    public AnimalSpec spec() {
        if (spec == null) spec = ModAnimals.spec(this.getType());
        return spec;
    }

    public boolean has(String token) {
        return spec().hitEffect().contains(token);
    }

    public static AttributeSupplier.Builder attributes(AnimalSpec s) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, s.health())
                .add(Attributes.MOVEMENT_SPEED, s.speed())
                .add(Attributes.ATTACK_DAMAGE, Math.max(1.0D, s.attack()))
                .add(Attributes.FOLLOW_RANGE, 20.0D);
    }

    /** Aparece en agua (con agua tambien encima, para que no salga en charcos). */
    public static boolean canSpawn(LevelAccessor level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos.above()).is(FluidTags.WATER);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new TryFindWaterGoal(this));
        if (spec().fights()) this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3D, true));
        if (spec().behavior() == AnimalSpec.Behavior.SKITTISH)
            this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 6.0F, 1.3D, 1.6D));
        this.goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0D, 10));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        if (spec().fights()) this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        if (spec().behavior() == AnimalSpec.Behavior.HOSTILE && spec().attack() > 0)
            // solo persigue a quien esta en el agua (un tiburon no sale a buscarte a la playa)
            this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> e.isInWater()));
    }

    @Override
    public void travel(Vec3 input) {
        if (this.isEffectiveAi() && this.isInWater()) {
            this.moveRelative(this.getSpeed(), input);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9D));
            if (this.getTarget() == null) this.setDeltaMovement(this.getDeltaMovement().add(0.0D, -0.004D, 0.0D));
        } else {
            super.travel(input);
        }
    }

    @Override
    public void aiStep() {
        // fuera del agua da coletazos
        if (!this.isInWater() && this.onGround() && this.verticalCollision) {
            this.setDeltaMovement(this.getDeltaMovement().add((this.random.nextFloat() * 2.0F - 1.0F) * 0.05F, 0.35D,
                    (this.random.nextFloat() * 2.0F - 1.0F) * 0.05F));
            this.setOnGround(false);
            this.hasImpulse = true;
            this.playSound(SoundEvents.COD_FLOP, 0.6F, this.getVoicePitch());
        }
        super.aiStep();
        if (this.level() instanceof ServerLevel sl && this.isAlive()) {
            // las medusas pican al tocarlas
            if (has("sting") && this.tickCount % 10 == 0) {
                for (Player p : sl.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(0.25D), pl -> !pl.isCreative() && !pl.isSpectator()))
                    sting(p);
            }
            // la anguila electrica chisporrotea
            if (has("shock") && this.tickCount % 6 == 0)
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(0.5D), this.getZ(), 2, 0.3D, 0.2D, 0.3D, 0.05D);
        }
    }

    /** Picadura de medusa: un poco de dano y veneno. Publico para las pruebas. */
    public boolean sting(LivingEntity p) {
        if (!p.hurt(this.damageSources().mobAttack(this), 2.0F)) return false;
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), this);
        return true;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity le) {
            if (has("poison")) le.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0), this);
            if (has("blind")) le.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0), this);
            if (has("shock")) {
                le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), this);
                le.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0), this);
                if (this.level() instanceof ServerLevel sl)
                    sl.sendParticles(new DustParticleOptions(new Vector3f(0.9F, 1.0F, 0.3F), 1.2F), le.getX(), le.getY(0.6D), le.getZ(), 20,
                            0.4D, 0.5D, 0.4D, 0.0D);
                this.playSound(SoundEvents.BEE_STING, 1.0F, 1.6F);
            }
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean r = super.hurt(source, amount);
        if (r && has("ink") && !this.level().isClientSide && this.level() instanceof ServerLevel sl) {
            // el pulpo suelta tinta: ciega a quien le pega y se escapa rapido
            sl.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY(0.5D), this.getZ(), 40, 0.6D, 0.6D, 0.6D, 0.05D);
            this.playSound(SoundEvents.SQUID_SQUIRT, 1.0F, 1.0F);
            if (source.getEntity() instanceof LivingEntity attacker && attacker.distanceTo(this) < 6.0F)
                attacker.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0), this);
            Vec3 away = source.getEntity() != null ? this.position().subtract(source.getEntity().position()).normalize().scale(0.6D) : Vec3.ZERO;
            this.setDeltaMovement(this.getDeltaMovement().add(away));
        }
        return r;
    }

    @Override
    public MobType getMobType() {
        return MobType.WATER;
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
