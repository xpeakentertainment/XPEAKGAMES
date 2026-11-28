package com.xpeak.snowsmc.animal;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

import javax.annotation.Nullable;

/**
 * Animal normal de Snow's MC+. Todo su comportamiento sale de su {@link AnimalSpec}:
 * comida para criar, comida para domesticar, si se puede montar, si se defiende, etc.
 */
public class SnowAnimal extends TamableAnimal implements SnowCreature {
    private AnimalSpec spec;

    public SnowAnimal(EntityType<? extends SnowAnimal> type, Level level) {
        super(type, level);
        if (spec().rideable()) this.setMaxUpStep(1.0F);
        if (spec().width() > 1.2F) this.setMaxUpStep(1.0F);
    }

    @Override
    public AnimalSpec spec() {
        if (spec == null) spec = ModAnimals.spec(this.getType());
        return spec;
    }

    public static AttributeSupplier.Builder attributes(AnimalSpec s) {
        AttributeSupplier.Builder b = Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, s.health())
                .add(Attributes.MOVEMENT_SPEED, s.speed())
                .add(Attributes.ATTACK_DAMAGE, Math.max(1.0D, s.attack()))
                .add(Attributes.FOLLOW_RANGE, 24.0D);
        if (s.flying()) b.add(Attributes.FLYING_SPEED, s.flySpeed());
        if (s.width() > 1.2F) b.add(Attributes.KNOCKBACK_RESISTANCE, 0.6D);
        return b;
    }

    @Override
    protected void registerGoals() {
        AnimalSpec s = spec();
        this.goalSelector.addGoal(0, new FloatGoal(this));
        if (s.tameable()) this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        if (s.fights()) {
            this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25D, true));
        } else {
            this.goalSelector.addGoal(2, new PanicGoal(this, 1.5D));
        }
        if (s.behavior() == AnimalSpec.Behavior.SKITTISH) {
            this.goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 10.0F, 1.1D, 1.5D,
                    e -> !this.isTame() && !e.isSpectator() && !e.isCrouching()));
        }
        if (s.tameable()) this.goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.1D, 9.0F, 3.0F, s.flying()));
        Ingredient breed = s.breedIngredient();
        Ingredient tame = s.tameIngredient();
        if (breed != null) this.goalSelector.addGoal(5, new BreedGoal(this, 1.0D));
        if (breed != null || tame != null) {
            Ingredient lure = breed != null && tame != null
                    ? Ingredient.of(java.util.stream.Stream.concat(java.util.Arrays.stream(breed.getItems()), java.util.Arrays.stream(tame.getItems()))
                    .toArray(ItemStack[]::new))
                    : (breed != null ? breed : tame);
            this.goalSelector.addGoal(6, new TemptGoal(this, 1.15D, lure, false));
        }
        if (breed != null) this.goalSelector.addGoal(7, new FollowParentGoal(this, 1.1D));
        if (s.flying()) this.goalSelector.addGoal(8, new WaterAvoidingRandomFlyingGoal(this, 1.0D));
        else this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));

        if (s.fights()) {
            if (s.tameable()) {
                this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
                this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
            }
            this.targetSelector.addGoal(3, new HurtByTargetGoal(this));
            if (s.behavior() == AnimalSpec.Behavior.HOSTILE) {
                this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> !this.isTame()));
            } else if (s.behavior() == AnimalSpec.Behavior.HOSTILE_NIGHT) {
                this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                        e -> !this.isTame() && this.level().isNight()));
            }
        }
    }

    // ------------------------------------------------------------------ criar y domesticar

    @Override
    public boolean isFood(ItemStack stack) {
        Ingredient breed = spec().breedIngredient();
        return breed != null && breed.test(stack);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        if (!spec().breedable()) return null;
        Entity e = this.getType().create(level);
        if (e instanceof SnowAnimal child) {
            if (this.isTame() && this.getOwnerUUID() != null) {
                child.setOwnerUUID(this.getOwnerUUID());
                child.setTame(true);
            }
            return child;
        }
        return null;
    }

    @Override
    public boolean canMate(Animal other) {
        return other != this && other.getType() == this.getType() && this.isInLove() && other.isInLove();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        AnimalSpec s = spec();
        Ingredient tame = s.tameIngredient();
        if (tame != null && !this.isTame() && tame.test(stack) && !this.isBaby()) {
            if (!player.getAbilities().instabuild) stack.shrink(1);
            if (!this.level().isClientSide) {
                if (this.random.nextInt(3) == 0 && !ForgeEventFactory.onAnimalTame(this, player)) {
                    this.tame(player);
                    this.navigation.stop();
                    this.setTarget(null);
                    this.setOrderedToSit(false);
                    this.level().broadcastEntityEvent(this, (byte) 7);
                } else {
                    this.level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (this.isTame() && this.isOwnedBy(player)) {
            if ((this.isFood(stack) || (tame != null && tame.test(stack))) && this.getHealth() < this.getMaxHealth()) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                this.heal(4.0F);
                this.level().broadcastEntityEvent(this, (byte) 7);
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
            if (!this.isFood(stack)) {
                if (s.rideable() && !player.isSecondaryUseActive() && !this.isBaby() && !this.isVehicle()) {
                    if (!this.level().isClientSide) {
                        this.setOrderedToSit(false);
                        this.setInSittingPose(false);
                        player.startRiding(this);
                    }
                    return InteractionResult.sidedSuccess(this.level().isClientSide);
                }
                if (!this.level().isClientSide) {
                    this.setOrderedToSit(!this.isOrderedToSit());
                    this.jumping = false;
                    this.navigation.stop();
                    this.setTarget(null);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
        }
        return super.mobInteract(player, hand);
    }

    /** Dueno por UUID (asi tambien funciona con jugadores que el mundo aun no tiene en su lista). */
    @Override
    public boolean isOwnedBy(LivingEntity entity) {
        return entity != null && entity.getUUID().equals(this.getOwnerUUID());
    }

    @Override
    public boolean sittingPose() {
        return this.isInSittingPose();
    }

    // ------------------------------------------------------------------ montar

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        if (spec().rideable() && this.isTame() && this.getFirstPassenger() instanceof Player p) return p;
        return super.getControllingPassenger();
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        this.setRot(player.getYRot(), player.getXRot() * 0.5F);
        this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        float strafe = player.xxa * 0.5F;
        float forward = player.zza;
        if (forward <= 0.0F) forward *= 0.25F;
        return new Vec3(strafe, 0.0D, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED) * spec().rideSpeed();
    }

    @Override
    public double getPassengersRidingOffset() {
        return this.getBbHeight() * 0.85D;
    }

    // ------------------------------------------------------------------ combate, sonidos, persistencia

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && "poison".equals(spec().hitEffect()) && target instanceof LivingEntity le) {
            le.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0), this);
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean r = super.hurt(source, amount);
        String fx = spec().hitEffect();
        if (r && fx.contains("thorns") && source.getEntity() instanceof LivingEntity attacker && !this.level().isClientSide
                && source.getDirectEntity() == attacker && this.distanceTo(attacker) < 3.5F) {
            // puas: quien te pega se pincha
            attacker.hurt(this.damageSources().thorns(this), 2.0F);
            if (fx.contains("poison")) attacker.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0), this);
        }
        if (r && "skunk".equals(spec().hitEffect()) && source.getEntity() instanceof LivingEntity attacker && !this.level().isClientSide) {
            // la mofeta suelta su peste
            attacker.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0), this);
            ((ServerLevel) this.level()).sendParticles(ParticleTypes.SNEEZE, getX(), getY() + 0.4D, getZ(), 20, 0.6D, 0.4D, 0.6D, 0.02D);
        }
        return r;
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

    @Override
    protected float getSoundVolume() {
        return spec().modelScale() < 0.5F ? 0.4F : 1.0F;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !this.isTame() && !this.hasCustomName() && spec().category() == MobCategory.AMBIENT;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return this.isTame() || super.requiresCustomPersistence();
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return !this.isLeashed();
    }
}
