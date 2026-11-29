package com.xpeak.snowsmc.sky;

import com.xpeak.snowsmc.animal.AnimalSpec;
import com.xpeak.snowsmc.animal.SnowCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * El Iron Godlem: un dios de hierro y oro que vigila las aldeas de nubes. Quiere saber como es el mundo de abajo, pero no
 * puede bajar: si le hablas te pide que le traigas cosas de alli a cambio de objetos del cielo. No se le puede pegar.
 */
public class IronGodlem extends PathfinderMob implements SnowCreature {
    public static final AnimalSpec SPEC = new AnimalSpec("iron_godlem", AnimalSpec.Kind.GROUND, MobCategory.MISC, 1.6F, 3.5F, 1.3F, 500.0D, 0.22D,
            0.0D, 0.0D, AnimalSpec.Behavior.PASSIVE, null, null, 0.0F, "minecraft:entity.iron_golem.step", "minecraft:entity.iron_golem.hurt",
            "minecraft:entity.iron_golem.death", 0.8F, true, true, "day", "", 0xC8C8CC, 0xF2C040);
    private static final EntityDataAccessor<Integer> GIFT = SynchedEntityData.defineId(IronGodlem.class, EntityDataSerializers.INT);
    private BlockPos home;

    public IronGodlem(EntityType<? extends IronGodlem> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setMaxUpStep(1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 500.0D).add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D).add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(GIFT, 0);
    }

    @Override
    public AnimalSpec spec() {
        return SPEC;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.5D));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.45D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F, 0.9F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    public void setHome(BlockPos pos) {
        home = pos;
        restrictTo(pos, 8);
    }

    /** Brazos en alto unos segundos al dar un regalo (para la animacion). */
    public void celebrate() {
        entityData.set(GIFT, 40);
    }

    public int giftTicks() {
        return entityData.get(GIFT);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        // agachado (sin dialogo automatico) tambien te habla
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer sp) GodlemQuests.openDialogue(sp, this, 0);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide) {
            int g = entityData.get(GIFT);
            if (g > 0) entityData.set(GIFT, g - 1);
            if (getY() < SkyRealm.FALL_Y - 10 && home != null) teleportTo(home.getX() + 0.5, home.getY() + 1, home.getZ() + 0.5);
        }
        resetFallDistance();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (SkyNpc.immune(source)) return false;
        return super.hurt(source, amount);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return SkyNpc.immune(source) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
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
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.putLong("Home", home.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Home")) setHome(BlockPos.of(tag.getLong("Home")));
    }
}
