package com.xpeak.snowsmc.boss;

import com.xpeak.snowsmc.animal.AnimalSpec;
import com.xpeak.snowsmc.animal.SnowCreature;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Jefe de Snow's MC+: barra de jefe, ataques especiales por turnos (los hace {@link BossAttacks}), esbirros y furia a media vida.
 * Entre ataque y ataque camina (o vuela) hacia ti y pega cuerpo a cuerpo.
 */
public class SnowBoss extends Monster implements SnowCreature {
    private static final EntityDataAccessor<Boolean> CASTING = SynchedEntityData.defineId(SnowBoss.class, EntityDataSerializers.BOOLEAN);

    protected final ServerBossEvent bar;
    private BossDef def;
    @Nullable
    public String attack;
    public int attackTick;
    public int cooldown = 60;
    @Nullable
    private String lastAttack;
    public boolean shielded;
    /** Datos del ataque en curso (posicion fijada, direccion, a quien ya se ha golpeado). */
    public Vec3 lockPos = Vec3.ZERO, lockDir = Vec3.ZERO;
    public final Set<UUID> hitOnce = new HashSet<>();
    @Nullable
    public LivingEntity grabbed;
    public final List<BossMark> marks = new ArrayList<>();
    /** Cuantos ataques especiales ha hecho (para las pruebas). */
    public int attacksDone;

    public SnowBoss(EntityType<? extends SnowBoss> type, Level level) {
        super(type, level);
        this.bar = new ServerBossEvent(Component.translatable(type.getDescriptionId()), color(def().bar()), BossEvent.BossBarOverlay.PROGRESS);
        this.xpReward = def().xp();
        this.setPersistenceRequired();
        if (def().spec().flying()) {
            this.moveControl = new FlyingMoveControl(this, 10, true);
            this.setNoGravity(true);
        }
    }

    /** Jefes que viven en el agua (el Kraken): respiran bajo el agua y nadan en ella. */
    public boolean aquatic() {
        return "kraken".equals(def().id());
    }

    @Override
    public boolean canBreatheUnderwater() {
        return aquatic() || super.canBreatheUnderwater();
    }

    @Override
    public boolean isPushedByFluid() {
        return !aquatic() && super.isPushedByFluid();
    }

    @Override
    public void travel(net.minecraft.world.phys.Vec3 input) {
        if (aquatic() && this.isEffectiveAi() && this.isInWater()) {
            this.moveRelative(this.getTarget() != null ? 0.05F : 0.03F, input);
            this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.88D));
        } else {
            super.travel(input);
        }
    }

    public BossDef def() {
        if (def == null) {
            ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(getType());
            def = key == null ? null : ModBosses.DEFS.get(key.getPath());
            if (def == null) def = BossDefs.ALL.get(0);
        }
        return def;
    }

    @Override
    public AnimalSpec spec() {
        return def().spec();
    }

    @Override
    public boolean sittingPose() {
        return false;
    }

    private static BossEvent.BossBarColor color(String c) {
        return switch (c) {
            case "red" -> BossEvent.BossBarColor.RED;
            case "blue" -> BossEvent.BossBarColor.BLUE;
            case "green" -> BossEvent.BossBarColor.GREEN;
            case "yellow" -> BossEvent.BossBarColor.YELLOW;
            case "white" -> BossEvent.BossBarColor.WHITE;
            case "pink" -> BossEvent.BossBarColor.PINK;
            default -> BossEvent.BossBarColor.PURPLE;
        };
    }

    public static AttributeSupplier.Builder attributes(BossDef d) {
        AnimalSpec s = d.spec();
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, s.health())
                .add(Attributes.MOVEMENT_SPEED, s.speed())
                .add(Attributes.FLYING_SPEED, s.flySpeed() > 0 ? s.flySpeed() : 0.5D)
                .add(Attributes.ATTACK_DAMAGE, s.attack())
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(CASTING, false);
    }

    public boolean isCasting() {
        return this.entityData.get(CASTING);
    }

    public void setCasting(boolean c) {
        this.entityData.set(CASTING, c);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        if (def().spec().flying()) {
            FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
            nav.setCanFloat(true);
            return nav;
        }
        return super.createNavigation(level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        if (def().spec().flying()) {
            this.goalSelector.addGoal(2, new BossFlyGoal(this));
        } else {
            this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1D, true));
            this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        }
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    // ------------------------------------------------------------------ ataques especiales

    public String[] attacks() {
        return def().attacks();
    }

    public boolean enraged() {
        return this.getHealth() < this.getMaxHealth() * 0.5F;
    }

    protected int nextCooldown() {
        return enraged() ? 25 + random.nextInt(20) : 45 + random.nextInt(30);
    }

    public String pickAttack() {
        String[] list = attacks();
        String a = list[random.nextInt(list.length)];
        if (a.equals(lastAttack) && list.length > 1) a = list[(Arrays.asList(list).indexOf(a) + 1 + random.nextInt(list.length - 1)) % list.length];
        return a;
    }

    protected boolean runAttack(String id, int tick, @Nullable LivingEntity target) {
        return BossAttacks.tick(this, id, tick, target);
    }

    /** Para las pruebas: un tick del ataque indicado (y de las marcas pendientes). Devuelve true cuando el ataque termina. */
    public boolean testAttack(String id, int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            this.attack = id;
            this.attackTick = 0;
            this.hitOnce.clear();
            this.grabbed = null;
        }
        boolean done = runAttack(id, tick, target);
        BossMark.tick(this);
        return done;
    }

    public void startAttack(String id) {
        this.attack = id;
        this.attackTick = 0;
        this.hitOnce.clear();
        this.grabbed = null;
        this.lastAttack = id;
        this.setCasting(true);
        announce(id);
    }

    public void endAttack() {
        this.attack = null;
        this.shielded = false;
        this.grabbed = null;
        this.setCasting(false);
        this.cooldown = nextCooldown();
        this.attacksDone++;
    }

    protected void announce(String id) {
        Component msg = Component.translatable("snowsmc.boss.uses", this.getDisplayName(), Component.translatable("snowsmc.attack." + id))
                .withStyle(ChatFormatting.LIGHT_PURPLE);
        for (ServerPlayer p : bar.getPlayers()) p.displayClientMessage(msg, true);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bar.setProgress(this.getHealth() / this.getMaxHealth());
        BossMark.tick(this);
        LivingEntity t = this.getTarget();
        if (attack != null) {
            boolean done;
            try {
                done = runAttack(attack, attackTick, t);
            } catch (RuntimeException e) {
                com.xpeak.snowsmc.SnowsMod.LOGGER.error("ataque {} de {}", attack, def().id(), e);
                done = true;
            }
            attackTick++;
            if (done || attackTick > 400) endAttack();
        } else if (t != null && t.isAlive() && this.distanceTo(t) < 40.0F) {
            if (--cooldown <= 0) startAttack(pickAttack());
        }
    }

    // ------------------------------------------------------------------ dano, barra, sonidos

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.CRAMMING))
            return false;
        if (source.getEntity() instanceof SnowBoss || (source.getEntity() != null && source.getEntity().getTags().contains(BossAttacks.MINION_TAG)))
            return false;
        if (shielded && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (this.level() instanceof ServerLevel sl)
                sl.sendParticles(ParticleTypes.ENCHANTED_HIT, getX(), getY() + getBbHeight() * 0.6D, getZ(), 12, getBbWidth() * 0.6D, getBbHeight() * 0.3D,
                        getBbWidth() * 0.6D, 0.2D);
            this.playSound(SoundEvents.SHIELD_BLOCK, 1.5F, 0.6F);
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        bar.setName(this.getDisplayName());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (this.hasCustomName()) bar.setName(this.getDisplayName());
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected boolean canRide(net.minecraft.world.entity.Entity e) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return sound(spec().ambientSound());
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return sound(spec().hurtSound());
    }

    @Override
    protected SoundEvent getDeathSound() {
        return sound(spec().deathSound());
    }

    @Nullable
    private static SoundEvent sound(String id) {
        return ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
    }

    @Override
    public float getVoicePitch() {
        return spec().pitch();
    }

    @Override
    protected float getSoundVolume() {
        return 3.0F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    /** Los jefes voladores se quedan por encima de ti, a unos bloques, y bajan a golpear. */
    static class BossFlyGoal extends Goal {
        private final SnowBoss boss;
        private int meleeCd;

        BossFlyGoal(SnowBoss boss) {
            this.boss = boss;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity t = boss.getTarget();
            if (t == null || !t.isAlive()) {
                if (boss.getRandom().nextInt(60) == 0)
                    boss.getMoveControl().setWantedPosition(boss.getX() + boss.getRandom().nextGaussian() * 6, boss.getY(), boss.getZ() + boss.getRandom().nextGaussian() * 6, 0.6D);
                return;
            }
            boss.getLookControl().setLookAt(t, 30.0F, 30.0F);
            double ang = (boss.tickCount % 200) / 200.0D * Math.PI * 2;
            boolean dive = boss.attack == null && (boss.tickCount % 120) < 40;
            double rr = dive ? 1.5D : 6.0D, hh = dive ? 0.5D : 3.5D;
            boss.getMoveControl().setWantedPosition(t.getX() + Math.cos(ang) * rr, t.getY() + hh, t.getZ() + Math.sin(ang) * rr, dive ? 1.4D : 1.0D);
            if (--meleeCd <= 0 && boss.distanceTo(t) < boss.getBbWidth() * 0.5F + 2.5F) {
                boss.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                boss.doHurtTarget(t);
                meleeCd = 25;
            }
        }
    }
}
