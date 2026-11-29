package com.xpeak.snowsmc.aqua;

import com.xpeak.snowsmc.animal.AnimalSpec;
import com.xpeak.snowsmc.animal.SnowCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Golem de coral: el guardian de las aldeas burbuja de Aquaria. Hecho de coral de colores y prismarina, protege a los
 * acualdeanos de los monstruos (y de quien les pegue). Respira bajo el agua y no se aleja de su aldea.
 */
public class CoralGolem extends PathfinderMob implements SnowCreature {
    public static final AnimalSpec SPEC = new AnimalSpec("coral_golem", AnimalSpec.Kind.GROUND, MobCategory.MISC, 1.4F, 2.7F, 1.0F, 120.0D, 0.25D,
            0.0D, 12.0D, AnimalSpec.Behavior.NEUTRAL, null, null, 0.0F, "minecraft:entity.iron_golem.step", "minecraft:entity.iron_golem.hurt",
            "minecraft:entity.iron_golem.death", 0.8F, false, true, "day", "", 0xE05A7A, 0x3AC0B0);
    private BlockPos home;
    private int attackAnim;

    public CoralGolem(EntityType<? extends CoralGolem> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setMaxUpStep(1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 120.0D).add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.ATTACK_DAMAGE, 12.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D).add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.ARMOR, 6.0D);
    }

    @Override
    public AnimalSpec spec() {
        return SPEC;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, true));
        goalSelector.addGoal(2, new MoveTowardsTargetGoal(this, 0.9D, 32.0F));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.6D));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.5D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 5, false, false,
                e -> e instanceof Enemy && !(e instanceof Creeper)));
    }

    public void setHome(BlockPos pos) {
        home = pos;
        restrictTo(pos, 22);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        attackAnim = 10;
        level().broadcastEntityEvent(this, (byte) 4);
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            // como el golem de hierro: lanza por los aires
            target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.45D, 0.0D));
            playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 0.8F);
            if (level() instanceof ServerLevel sl)
                sl.sendParticles(ParticleTypes.BUBBLE_POP, target.getX(), target.getY(0.5D), target.getZ(), 20, 0.4D, 0.4D, 0.4D, 0.05D);
        }
        return hit;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) attackAnim = 10;
        else super.handleEntityEvent(id);
    }

    /** Para el modelo: cuanto queda del golpe (10 a 0). */
    public int attackTicks() {
        return attackAnim;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (attackAnim > 0) attackAnim--;
        // no pierde de vista a quien ataca a un acualdeano, pero no persigue a jugadores en creativo
        if (getTarget() instanceof Player p && (p.isCreative() || p.isSpectator())) setTarget(null);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, amount);
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.8F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.putLong("Home", home.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Home")) setHome(BlockPos.of(tag.getLong("Home")));
    }

    @Override
    public boolean canAttackType(EntityType<?> type) {
        return type != AquaContent.ACUALDEANO.get() && super.canAttackType(type);
    }

    @Override
    public void setTarget(LivingEntity target) {
        if (target instanceof Acualdeano || target instanceof CoralGolem) return;
        super.setTarget(target);
    }
}
