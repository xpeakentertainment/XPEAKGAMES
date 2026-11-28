package com.xpeak.snowsmc.boss;

import com.xpeak.snowsmc.story.OuterEnd;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.*;

/**
 * The Voidborn One, el jefe final de Snow's MC+. Un titan del vacio de mas de 20 bloques que flota sobre la isla de The Outer End.
 * Tres fases y 40 ataques distintos:
 * fase 1 (ataques a distancia), fase 2 (cristales del vacio que le curan y le protegen) y fase 3 (furia, ataques de toda la arena).
 */
public class VoidbornEntity extends SnowBoss {
    static final String[] P1 = {"void_fireballs", "homing_orbs", "laser", "void_rain", "summon", "pull", "push", "darkness", "teleport_strike",
            "wither_skulls", "fangs", "lightning", "dive", "curse"};
    static final String[] P2 = {"black_hole", "beam_sweep", "orb_barrage", "gravity", "grab_throw", "wall_of_void", "cage", "soul_drain", "swap",
            "disorient", "star_fall", "clones", "shield", "crystal_call"};
    static final String[] P3 = {"nova", "time_stop", "meteor", "firestorm", "freeze", "poison_cloud", "arrow_storm", "tentacle_sweep", "enrage",
            "quake", "fire_ring", "spin"};
    /** Ataques que solo tienen sentido pegado al suelo: antes baja (dive). */
    static final Set<String> GROUND = Set.of("grab_throw", "tentacle_sweep", "quake", "fire_ring", "spin", "fangs");

    /** 1024 (tope de Minecraft) / 1600 (vida del jefe): el dano que recibe se reduce en esa proporcion. */
    public static final float EFFECTIVE_HEALTH_SCALE = 1024.0F / 1600.0F;
    public int intro;
    public int phase = 1;
    public int low;
    private int noTarget;
    private boolean crystalsCalled;

    public VoidbornEntity(EntityType<? extends VoidbornEntity> type, Level level) {
        super(type, level);
        this.bar.setDarkenScreen(true).setCreateWorldFog(true).setPlayBossMusic(true);
        this.bar.setOverlay(BossEvent.BossBarOverlay.NOTCHED_10);
    }

    /** Todos los ataques que puede hacer (para la guia y las pruebas). */
    public static List<String> allAttacks() {
        List<String> all = new ArrayList<>();
        Collections.addAll(all, P1);
        Collections.addAll(all, P2);
        Collections.addAll(all, P3);
        return all;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MoveGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    public void startIntro() {
        this.intro = 120;
        this.setCasting(true);
    }

    @Override
    public String[] attacks() {
        List<String> l = new ArrayList<>(Arrays.asList(P1));
        if (phase >= 2) Collections.addAll(l, P2);
        if (phase >= 3) Collections.addAll(l, P3);
        return l.toArray(new String[0]);
    }

    @Override
    public String pickAttack() {
        String a = super.pickAttack();
        if (GROUND.contains(a) && low <= 0) return "dive";
        if (a.equals("crystal_call") && (crystalsCalled || crystals().size() > 0)) return "void_rain";
        return a;
    }

    @Override
    protected int nextCooldown() {
        return switch (phase) {
            case 1 -> 32 + random.nextInt(20);
            case 2 -> 24 + random.nextInt(18);
            default -> 14 + random.nextInt(14);
        };
    }

    public List<EndCrystal> crystals() {
        return level().getEntitiesOfClass(EndCrystal.class, new AABB(blockPosition()).inflate(80), Entity::isAlive);
    }

    public void spawnCrystals() {
        for (int i = 0; i < OuterEnd.PILLARS; i++) {
            BlockPos top = OuterEnd.pillarTop(i);
            EndCrystal c = new EndCrystal(level(), top.getX() + 0.5D, top.getY(), top.getZ() + 0.5D);
            c.setShowBottom(true);
            level().addFreshEntity(c);
            if (level() instanceof ServerLevel sl)
                sl.sendParticles(ParticleTypes.END_ROD, top.getX() + 0.5D, top.getY() + 1, top.getZ() + 0.5D, 40, 0.5, 1, 0.5, 0.1);
        }
    }

    private void broadcast(Component title, Component sub) {
        if (!(level() instanceof ServerLevel sl)) return;
        for (ServerPlayer p : sl.players()) OuterEnd.title(p, title, sub);
    }

    @Override
    protected void customServerAiStep() {
        this.noPhysics = true;
        ServerLevel sl = (ServerLevel) level();
        if (intro > 0) {
            intro--;
            this.setDeltaMovement(0, 0.25D, 0);
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 4, getZ(), 40, 4, 6, 4, 0.2);
            if (intro % 30 == 0) sl.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 20.0F, 0.3F);
            if (intro == 0) this.setCasting(false);
            bar.setProgress(getHealth() / getMaxHealth());
            return;
        }
        // fases
        float hp = getHealth() / getMaxHealth();
        if (phase == 1 && hp <= 0.66F) {
            phase = 2;
            if (crystals().isEmpty()) spawnCrystals();
            crystalsCalled = true;
            broadcast(Component.translatable("snowsmc.voidborn.phase2").withStyle(ChatFormatting.DARK_PURPLE),
                    Component.translatable("snowsmc.voidborn.phase2_sub").withStyle(ChatFormatting.LIGHT_PURPLE));
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 20.0F, 0.5F);
        }
        if (phase == 2 && hp <= 0.33F) {
            phase = 3;
            broadcast(Component.translatable("snowsmc.voidborn.phase3").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                    Component.translatable("snowsmc.voidborn.phase3_sub").withStyle(ChatFormatting.RED));
            this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 999999, 1));
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 30.0F, 0.2F);
            for (ServerPlayer p : sl.players()) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
        }
        if (phase >= 2 && tickCount % 10 == 0) {
            List<EndCrystal> cs = crystals();
            for (EndCrystal c : cs) c.setBeamTarget(blockPosition().above(6));
            if (!cs.isEmpty()) heal(1.5F);
        }
        if (low > 0) low--;
        // sin nadie a quien atacar mucho rato: se recupera
        if (getTarget() == null) {
            if (++noTarget > 600) {
                setHealth(getMaxHealth());
                noTarget = 0;
            }
        } else noTarget = 0;
        if (tickCount % 4 == 0) sl.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + getBbHeight() * 0.5D, getZ(), 6, 3, 7, 3, 0.05);
        super.customServerAiStep();
    }

    @Override
    protected boolean runAttack(String id, int t, @Nullable LivingEntity target) {
        if (id.equals("dive")) {
            low = Math.max(low, 160);
            if (t == 0) level().playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 10.0F, 0.4F);
            return t >= 30;
        }
        if (id.equals("crystal_call")) {
            if (t == 10 && crystals().isEmpty()) {
                spawnCrystals();
                crystalsCalled = true;
            }
            return t >= 14;
        }
        if (id.equals("soul_drain")) return BossAttacks.tick(this, "soul_drain", t, target);
        return super.runAttack(id, t, target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (intro > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        // Minecraft no deja pasar de 1024 de vida maxima: con este blindaje aguanta lo mismo que 1600
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) amount *= EFFECTIVE_HEALTH_SCALE;
        if (phase >= 2 && !crystals().isEmpty() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount *= 0.35F;
            if (level() instanceof ServerLevel sl)
                sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.5D, getZ(), 10, 2, 4, 2, 0.1);
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        this.setDeltaMovement(0, 0.06D, 0);
        if (!(level() instanceof ServerLevel sl)) return;
        if (deathTime % 4 == 0) {
            double x = getX() + (random.nextDouble() - 0.5D) * 8, y = getY() + random.nextDouble() * getBbHeight(), z = getZ() + (random.nextDouble() - 0.5D) * 8;
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0, 0, 0, 0);
            sl.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 6.0F, 0.5F + random.nextFloat() * 0.3F);
        }
        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.5D, getZ(), 12, 3, 8, 3, 0.3);
        if (deathTime == 1) broadcast(Component.literal("THE VOIDBORN ONE").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD),
                Component.translatable("snowsmc.voidborn.dying").withStyle(ChatFormatting.LIGHT_PURPLE));
        if (deathTime == 1) sl.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 30.0F, 0.5F);
        if (deathTime >= 160 && !isRemoved()) {
            if (sl.dimension() == OuterEnd.LEVEL) OuterEnd.onBossDefeated(sl);
            for (EndCrystal c : crystals()) c.discard();
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", phase);
        tag.putBoolean("CrystalsCalled", crystalsCalled);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        phase = Math.max(1, tag.getInt("Phase"));
        crystalsCalled = tag.getBoolean("CrystalsCalled");
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean shouldShowName() {
        return false;
    }

    /** Flota sobre la isla, rodeando al jugador; en los picados (dive) baja hasta el suelo para golpear. */
    static class MoveGoal extends Goal {
        private final VoidbornEntity v;
        private double ang;
        private int meleeCd;

        MoveGoal(VoidbornEntity v) {
            this.v = v;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return v.intro <= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity t = v.getTarget();
            ang += v.phase >= 3 ? 0.02D : 0.012D;
            Vec3 want;
            if (t != null && v.low > 0) {
                Vec3 d = v.position().subtract(t.position()).multiply(1, 0, 1);
                d = d.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : d.normalize();
                want = t.position().add(d.scale(v.getBbWidth() * 0.5D + 2.0D)).add(0, -1.0D, 0);
            } else {
                double r = 14 + 5 * Math.sin(ang * 0.7D);
                Vec3 c = t != null ? new Vec3(t.getX() * 0.4D, 0, t.getZ() * 0.4D) : Vec3.ZERO;
                want = new Vec3(c.x + Math.cos(ang) * r, OuterEnd.Y + 4 + 2 * Math.sin(ang * 1.3D), c.z + Math.sin(ang) * r);
            }
            Vec3 d = want.subtract(v.position());
            double sp = v.low > 0 ? 0.45D : 0.3D;
            Vec3 vel = d.length() > sp ? d.normalize().scale(sp) : d;
            v.setDeltaMovement(vel);
            if (t != null) {
                v.getLookControl().setLookAt(t, 20.0F, 20.0F);
                double dx = t.getX() - v.getX(), dz = t.getZ() - v.getZ();
                float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);
                v.setYRot(yaw);
                v.yBodyRot = yaw;
                v.yHeadRot = yaw;
                if (--meleeCd <= 0 && v.low > 0 && v.distanceTo(t) < v.getBbWidth() * 0.5F + 4.0F) {
                    v.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    BossAttacks.hit(v, t, BossAttacks.atk(v) * 1.2F, false);
                    t.setDeltaMovement(t.getDeltaMovement().add(0, 0.6D, 0));
                    t.hurtMarked = true;
                    meleeCd = 24;
                }
            }
        }
    }
}
