package com.xpeak.snowsmc.boss;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Biblioteca de ataques de los jefes. Cada ataque dura varios ticks: avisa (particulas, sonido) y luego golpea,
 * para que se pueda esquivar. {@link #tick} devuelve true cuando el ataque ha terminado.
 */
public final class BossAttacks {
    public static final String MINION_TAG = "snowsmc_minion";
    /** Todos los ataques que existen (el jefe final usa casi todos). */
    public static final List<String> ALL = List.of("slam", "charge", "fireballs", "fire_ring", "meteor", "summon", "lightning", "shockwave",
            "pull", "push", "teleport_strike", "homing_orbs", "wither_skulls", "poison_cloud", "fangs", "spore_burst", "ash_storm",
            "soul_scream", "laser", "leap", "spin", "grab_throw", "shield", "heal", "clones", "darkness", "gravity", "quake",
            "arrow_storm", "bone_rain", "freeze", "ice_spikes", "firestorm", "blood_drain", "enrage", "black_hole", "void_rain",
            "swap", "disorient", "wall_of_void", "cage", "curse", "leaf_storm", "nova", "orb_barrage", "beam_sweep", "time_stop",
            "void_fireballs", "tentacle_sweep", "star_fall");

    static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.1F, 0.1F), 1.5F);
    static final DustParticleOptions PURPLE = new DustParticleOptions(new Vector3f(0.65F, 0.2F, 1.0F), 2.0F);
    static final DustParticleOptions WHITE = new DustParticleOptions(new Vector3f(1.0F, 1.0F, 1.0F), 1.2F);
    static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.3F, 1.0F, 0.6F), 1.5F);
    static final DustParticleOptions ORANGE = new DustParticleOptions(new Vector3f(1.0F, 0.5F, 0.1F), 1.6F);

    // ------------------------------------------------------------------ utilidades

    public static boolean isFoe(SnowBoss b, Entity e) {
        if (e == b || !(e instanceof LivingEntity le) || !le.isAlive()) return false;
        if (e.getTags().contains(MINION_TAG) || e instanceof SnowBoss) return false;
        if (e instanceof Player p) return !p.isCreative() && !p.isSpectator();
        return e instanceof AbstractGolem || (e instanceof TamableAnimal t && t.isTame());
    }

    public static List<LivingEntity> foes(SnowBoss b, Vec3 c, double r) {
        List<LivingEntity> out = new ArrayList<>();
        for (Entity e : b.level().getEntities(b, new AABB(c, c).inflate(r, r, r)))
            if (isFoe(b, e) && e.position().add(0, e.getBbHeight() * 0.5D, 0).distanceTo(c) <= r + e.getBbWidth()) out.add((LivingEntity) e);
        return out;
    }

    public static float atk(SnowBoss b) {
        return (float) b.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    public static void hit(SnowBoss b, LivingEntity e, float dmg, boolean magic) {
        e.hurt(magic ? b.damageSources().indirectMagic(b, b) : b.damageSources().mobAttack(b), dmg);
    }

    static ServerLevel lvl(SnowBoss b) {
        return (ServerLevel) b.level();
    }

    static Vec3 center(Entity e) {
        return e.position().add(0, e.getBbHeight() * 0.5D, 0);
    }

    public static void ring(ServerLevel l, ParticleOptions p, Vec3 c, double r, int n) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            l.sendParticles(p, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    public static void line(ServerLevel l, ParticleOptions p, Vec3 a, Vec3 b, double step) {
        Vec3 d = b.subtract(a);
        int n = (int) Math.max(1, d.length() / step);
        for (int i = 0; i <= n; i++) {
            Vec3 q = a.add(d.scale(i / (double) n));
            l.sendParticles(p, q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
    }

    static void sound(SnowBoss b, SoundEvent s, float vol, float pitch) {
        b.level().playSound(null, b.getX(), b.getY(), b.getZ(), s, SoundSource.HOSTILE, vol, pitch);
    }

    /** Altura del suelo cerca de (x, y, z). */
    public static double ground(ServerLevel l, double x, double y, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y + 3, z);
        for (int i = 0; i < 12; i++) {
            if (!l.getBlockState(p.below()).getCollisionShape(l, p.below()).isEmpty() && l.getBlockState(p).getCollisionShape(l, p).isEmpty())
                return p.getY();
            p.move(Direction.DOWN);
        }
        return y;
    }

    @Nullable
    public static Mob summon(SnowBoss b, String id, Vec3 at, @Nullable LivingEntity target) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id));
        if (type == null || !(type.create(b.level()) instanceof Mob m)) return null;
        m.moveTo(at.x, at.y, at.z, b.getRandom().nextFloat() * 360F, 0F);
        m.addTag(MINION_TAG);
        if (b.level() instanceof ServerLevel sl) m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
        if (target != null) m.setTarget(target);
        b.level().addFreshEntity(m);
        lvl(b).sendParticles(ParticleTypes.POOF, at.x, at.y + 0.5D, at.z, 20, 0.4D, 0.6D, 0.4D, 0.05D);
        return m;
    }

    static int minionsNear(SnowBoss b) {
        return b.level().getEntities(b, b.getBoundingBox().inflate(32), e -> e.getTags().contains(MINION_TAG) && e.isAlive()).size();
    }

    static Vec3 dirTo(SnowBoss b, Vec3 p) {
        Vec3 d = p.subtract(b.position());
        d = new Vec3(d.x, 0, d.z);
        return d.lengthSqr() < 1.0E-4 ? b.getLookAngle() : d.normalize();
    }

    // ------------------------------------------------------------------ los ataques

    public static boolean tick(SnowBoss b, String id, int t, @Nullable LivingEntity target) {
        ServerLevel l = lvl(b);
        Vec3 c = center(b);
        float atk = atk(b);
        boolean hasTarget = target != null && target.isAlive();
        switch (id) {
            case "slam": {
                if (t < 16) {
                    l.sendParticles(ParticleTypes.CLOUD, b.getX(), b.getY() + 0.2D, b.getZ(), 4, 2, 0.1, 2, 0.01);
                    if (t == 0) sound(b, SoundEvents.RAVAGER_ROAR, 2.0F, 0.7F);
                    if (t < 6) b.setDeltaMovement(b.getDeltaMovement().add(0, 0.15D, 0));
                    return false;
                }
                if (t == 16) {
                    double r = 6.0D + b.getBbWidth();
                    for (LivingEntity e : foes(b, b.position(), r)) {
                        hit(b, e, atk * 1.2F, false);
                        Vec3 k = dirTo(b, e.position()).scale(1.2D);
                        e.setDeltaMovement(k.x, 0.8D, k.z);
                        e.hurtMarked = true;
                    }
                    ring(l, ParticleTypes.EXPLOSION, b.position().add(0, 0.3, 0), r * 0.6D, 10);
                    ring(l, ParticleTypes.CLOUD, b.position().add(0, 0.3, 0), r, 40);
                    sound(b, SoundEvents.GENERIC_EXPLODE, 2.0F, 0.6F);
                }
                return t >= 22;
            }
            case "charge": {
                if (!hasTarget) return true;
                if (t < 12) {
                    b.getLookControl().setLookAt(target, 60F, 60F);
                    b.lockDir = dirTo(b, target.position());
                    l.sendParticles(ParticleTypes.ANGRY_VILLAGER, c.x, c.y + 1, c.z, 1, 0.5, 0.5, 0.5, 0);
                    if (t == 0) sound(b, SoundEvents.RAVAGER_ROAR, 2.0F, 1.0F);
                    return false;
                }
                b.setDeltaMovement(b.lockDir.x * 1.3D, b.getDeltaMovement().y, b.lockDir.z * 1.3D);
                b.hurtMarked = true;
                l.sendParticles(ParticleTypes.CLOUD, b.getX(), b.getY() + 0.3D, b.getZ(), 3, 0.5, 0.2, 0.5, 0.02);
                for (LivingEntity e : foes(b, c, b.getBbWidth() * 0.6D + 1.5D))
                    if (b.hitOnce.add(e.getUUID())) {
                        hit(b, e, atk * 1.5F, false);
                        e.setDeltaMovement(b.lockDir.x * 1.5D, 0.6D, b.lockDir.z * 1.5D);
                        e.hurtMarked = true;
                    }
                return t >= 32 || b.horizontalCollision;
            }
            case "fireballs":
            case "void_fireballs": {
                if (!hasTarget) return true;
                b.getLookControl().setLookAt(target, 60F, 60F);
                if (t > 0 && t % 8 == 0 && t <= 32) {
                    for (int i = -1; i <= 1; i++) {
                        Vec3 to = center(target).subtract(c.add(0, b.getBbHeight() * 0.2D, 0));
                        Vec3 side = new Vec3(-to.z, 0, to.x).normalize().scale(i * 2.0D);
                        to = to.add(side);
                        AbstractHurtingProjectile f = id.equals("void_fireballs")
                                ? new DragonFireball(l, b, to.x, to.y, to.z) : new SmallFireball(l, b, to.x, to.y, to.z);
                        f.setPos(c.x, c.y + b.getBbHeight() * 0.2D, c.z);
                        l.addFreshEntity(f);
                    }
                    sound(b, id.equals("void_fireballs") ? SoundEvents.ENDER_DRAGON_SHOOT : SoundEvents.BLAZE_SHOOT, 2.0F, 0.8F);
                }
                return t >= 36;
            }
            case "fire_ring": {
                if (t < 10) {
                    l.sendParticles(ParticleTypes.FLAME, b.getX(), b.getY() + 0.5, b.getZ(), 12, 1, 0.5, 1, 0.05);
                    return false;
                }
                double r = (t - 10) * 0.45D;
                ring(l, ParticleTypes.FLAME, b.position().add(0, 0.4, 0), r, (int) (12 + r * 6));
                for (LivingEntity e : foes(b, b.position(), r + 1))
                    if (Math.abs(e.position().distanceTo(b.position()) - r) < 1.2D && e.getY() - b.getY() < 2.0D && b.hitOnce.add(e.getUUID())) {
                        hit(b, e, atk * 0.9F, true);
                        e.setSecondsOnFire(6);
                    }
                if (t == 10) sound(b, SoundEvents.FIRECHARGE_USE, 2.0F, 0.6F);
                return r > 14;
            }
            case "meteor": {
                if (!hasTarget) return true;
                if (t == 0) {
                    sound(b, SoundEvents.BLAZE_AMBIENT, 2.0F, 0.5F);
                    for (int i = 0; i < 7; i++) {
                        double a = b.getRandom().nextDouble() * Math.PI * 2, d = i == 0 ? 0 : 2 + b.getRandom().nextDouble() * 6;
                        double x = target.getX() + Math.cos(a) * d, z = target.getZ() + Math.sin(a) * d;
                        b.marks.add(new BossMark(new Vec3(x, ground(l, x, target.getY(), z), z), 30 + i * 4, "meteor", atk * 1.1F, 2.0D));
                    }
                }
                return t >= 60;
            }
            case "summon":
            case "clones": {
                if (t < 10) {
                    l.sendParticles(id.equals("clones") ? ParticleTypes.WITCH : ParticleTypes.SOUL, c.x, c.y, c.z, 6, 1, 1, 1, 0.05);
                    return false;
                }
                if (t == 10 && minionsNear(b) < 6) {
                    String[] ms = b.def().minions();
                    int n = id.equals("clones") ? 3 : (b.enraged() ? 3 : 2);
                    for (int i = 0; i < n; i++) {
                        double a = i * Math.PI * 2 / n + b.getRandom().nextDouble();
                        double x = b.getX() + Math.cos(a) * (b.getBbWidth() + 2), z = b.getZ() + Math.sin(a) * (b.getBbWidth() + 2);
                        Mob m = summon(b, ms[b.getRandom().nextInt(ms.length)], new Vec3(x, ground(l, x, b.getY(), z), z), target);
                        if (m != null && id.equals("clones")) {
                            m.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0));
                            m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 1));
                        }
                    }
                    sound(b, SoundEvents.EVOKER_PREPARE_SUMMON, 2.0F, 0.8F);
                }
                return t >= 16;
            }
            case "lightning": {
                if (!hasTarget) return true;
                if (t % 10 == 0 && t <= 30) {
                    double x = target.getX() + (b.getRandom().nextDouble() - 0.5D) * 4, z = target.getZ() + (b.getRandom().nextDouble() - 0.5D) * 4;
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(l);
                    if (bolt != null) {
                        bolt.moveTo(x, ground(l, x, target.getY(), z), z);
                        bolt.setVisualOnly(false);
                        l.addFreshEntity(bolt);
                    }
                }
                return t >= 34;
            }
            case "shockwave": {
                if (t < 12) {
                    if (t == 0) sound(b, SoundEvents.WARDEN_SONIC_CHARGE, 2.0F, 0.6F);
                    l.sendParticles(ParticleTypes.CRIT, c.x, b.getY() + 0.2, c.z, 6, 1, 0, 1, 0.2);
                    return false;
                }
                double r = (t - 12) * 0.55D;
                ring(l, ParticleTypes.SWEEP_ATTACK, b.position().add(0, 0.3, 0), r, (int) (8 + r * 3));
                for (LivingEntity e : foes(b, b.position(), r + 1))
                    if (e.onGround() && Math.abs(e.position().distanceTo(b.position()) - r) < 1.0D && b.hitOnce.add(e.getUUID())) {
                        hit(b, e, atk * 1.1F, false);
                        Vec3 k = dirTo(b, e.position());
                        e.setDeltaMovement(k.x * 1.3D, 0.5D, k.z * 1.3D);
                        e.hurtMarked = true;
                    }
                return r > 16;
            }
            case "pull": {
                if (t == 0) sound(b, SoundEvents.PORTAL_TRIGGER, 1.5F, 0.6F);
                for (LivingEntity e : foes(b, c, 18)) {
                    Vec3 d = c.subtract(center(e)).normalize().scale(0.18D);
                    e.setDeltaMovement(e.getDeltaMovement().add(d));
                    e.hurtMarked = true;
                    if (t % 10 == 0 && e.distanceTo(b) < b.getBbWidth() * 0.5F + 3) hit(b, e, atk * 0.5F, true);
                }
                if (t % 2 == 0) ring(l, ParticleTypes.PORTAL, c, 6 - (t % 20) * 0.25D, 24);
                return t >= 50;
            }
            case "push": {
                if (t < 10) {
                    if (t == 0) sound(b, SoundEvents.RAVAGER_ROAR, 2.5F, 0.5F);
                    return false;
                }
                for (LivingEntity e : foes(b, c, 12)) {
                    Vec3 k = dirTo(b, e.position()).scale(2.2D);
                    e.setDeltaMovement(k.x, 0.7D, k.z);
                    e.hurtMarked = true;
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1), b);
                    hit(b, e, atk * 0.4F, false);
                }
                ring(l, ParticleTypes.CLOUD, c, 4, 30);
                ring(l, ParticleTypes.CLOUD, c, 8, 50);
                return true;
            }
            case "teleport_strike":
            case "swap": {
                if (!hasTarget) return true;
                if (t == 0) l.sendParticles(ParticleTypes.PORTAL, c.x, c.y, c.z, 60, b.getBbWidth(), b.getBbHeight() * 0.5D, b.getBbWidth(), 0.5);
                if (t == 8) {
                    Vec3 from = b.position();
                    Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(2.5D));
                    double y = ground(l, behind.x, target.getY(), behind.z);
                    b.teleportTo(behind.x, y, behind.z);
                    if (id.equals("swap")) {
                        target.teleportTo(from.x, from.y, from.z);
                        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0), b);
                    }
                    sound(b, SoundEvents.ENDERMAN_TELEPORT, 2.0F, 0.6F);
                    l.sendParticles(ParticleTypes.PORTAL, b.getX(), b.getY() + 1, b.getZ(), 60, 1, 1, 1, 0.5);
                }
                if (t == 13 && id.equals("teleport_strike")) {
                    b.getLookControl().setLookAt(target, 90F, 90F);
                    if (b.distanceTo(target) < b.getBbWidth() * 0.5F + 4) {
                        hit(b, target, atk * 1.5F, false);
                        b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    }
                }
                return t >= 16;
            }
            case "homing_orbs":
            case "orb_barrage": {
                if (!hasTarget) return true;
                int n = id.equals("orb_barrage") ? 8 : 3;
                if (t == 6) {
                    for (int i = 0; i < n; i++) {
                        ShulkerBullet s = new ShulkerBullet(l, b, target, Direction.Axis.values()[i % 3]);
                        s.setPos(c.x + (b.getRandom().nextDouble() - 0.5D) * b.getBbWidth(), c.y + b.getBbHeight() * 0.3D, c.z + (b.getRandom().nextDouble() - 0.5D) * b.getBbWidth());
                        l.addFreshEntity(s);
                    }
                    sound(b, SoundEvents.SHULKER_SHOOT, 2.0F, 0.6F);
                }
                return t >= 12;
            }
            case "wither_skulls": {
                if (!hasTarget) return true;
                if (t % 6 == 0 && t <= 36) {
                    Vec3 to = center(target).subtract(c);
                    WitherSkull s = new WitherSkull(l, b, to.x, to.y, to.z);
                    s.setPos(c.x, c.y + b.getBbHeight() * 0.25D, c.z);
                    s.setDangerous(t == 36);
                    l.addFreshEntity(s);
                    sound(b, SoundEvents.WITHER_SHOOT, 1.5F, 0.8F);
                }
                return t >= 38;
            }
            case "poison_cloud":
            case "spore_burst":
            case "leaf_storm": {
                if (t < 8) {
                    l.sendParticles(id.equals("leaf_storm") ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.SPORE_BLOSSOM_AIR, c.x, c.y, c.z, 20, 2, 1, 2, 0.05);
                    return false;
                }
                if (t == 8) {
                    Vec3 at = hasTarget ? target.position() : b.position();
                    AreaEffectCloud cloud = new AreaEffectCloud(l, at.x, at.y, at.z);
                    cloud.setOwner(b);
                    cloud.setRadius(id.equals("poison_cloud") ? 5.0F : 4.0F);
                    cloud.setDuration(140);
                    cloud.setRadiusPerTick(-0.01F);
                    cloud.setParticle(id.equals("leaf_storm") ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.SNEEZE);
                    cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
                    if (!id.equals("poison_cloud")) cloud.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                    l.addFreshEntity(cloud);
                    for (LivingEntity e : foes(b, c, 9)) {
                        e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), b);
                        if (id.equals("leaf_storm")) hit(b, e, atk * 0.5F, true);
                    }
                    if (id.equals("spore_burst") && minionsNear(b) < 6) summon(b, b.def().minions()[0], b.position().add(2, 0, 0), target);
                    sound(b, SoundEvents.SNIFFER_SCENTING, 2.0F, 0.5F);
                }
                return t >= 14;
            }
            case "fangs":
            case "ice_spikes": {
                if (!hasTarget) return true;
                if (t == 6) {
                    Vec3 d = dirTo(b, target.position());
                    for (int i = 1; i <= 14; i++) {
                        Vec3 p = b.position().add(d.scale(1.0D + i * 1.25D));
                        l.addFreshEntity(new EvokerFangs(l, p.x, ground(l, p.x, b.getY(), p.z), p.z, (float) Math.toDegrees(Math.atan2(d.z, d.x)), i * 2, b));
                    }
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4;
                        double x = target.getX() + Math.cos(a) * 1.6D, z = target.getZ() + Math.sin(a) * 1.6D;
                        l.addFreshEntity(new EvokerFangs(l, x, ground(l, x, target.getY(), z), z, (float) a, 12, b));
                    }
                    sound(b, SoundEvents.EVOKER_CAST_SPELL, 2.0F, id.equals("ice_spikes") ? 1.4F : 0.7F);
                }
                if (id.equals("ice_spikes") && t == 20)
                    for (LivingEntity e : foes(b, target.position(), 4)) {
                        e.setTicksFrozen(e.getTicksRequiredToFreeze() + 140);
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2), b);
                        l.sendParticles(ParticleTypes.SNOWFLAKE, e.getX(), e.getY() + 1, e.getZ(), 30, 0.6, 1, 0.6, 0.05);
                    }
                return t >= 28;
            }
            case "ash_storm": {
                if (t % 10 == 0) for (LivingEntity e : foes(b, c, 16)) {
                    hit(b, e, 2.0F + atk * 0.1F, true);
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0), b);
                }
                l.sendParticles(ParticleTypes.WHITE_ASH, c.x, c.y, c.z, 60, 10, 4, 10, 0.02);
                l.sendParticles(ParticleTypes.ASH, c.x, c.y, c.z, 40, 10, 4, 10, 0.02);
                return t >= 60;
            }
            case "soul_scream": {
                if (t < 10) {
                    l.sendParticles(ParticleTypes.SOUL, c.x, c.y, c.z, 6, 1, 1, 1, 0.05);
                    return false;
                }
                if (t == 10) {
                    for (LivingEntity e : foes(b, c, 14)) {
                        hit(b, e, atk * 0.9F, true);
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1), b);
                    }
                    ring(l, ParticleTypes.SOUL_FIRE_FLAME, c, 4, 30);
                    ring(l, ParticleTypes.SOUL_FIRE_FLAME, c, 9, 50);
                    ring(l, ParticleTypes.SOUL_FIRE_FLAME, c, 14, 70);
                    sound(b, SoundEvents.GHAST_SCREAM, 3.0F, 0.5F);
                }
                return t >= 16;
            }
            case "laser":
            case "beam_sweep": {
                if (!hasTarget && id.equals("laser")) return true;
                Vec3 eye = b.getEyePosition();
                if (id.equals("laser")) {
                    if (t <= 18) b.lockPos = center(target);
                    if (t < 22) {
                        line(l, RED, eye, b.lockPos, 1.0D);
                        if (t == 0) sound(b, SoundEvents.GUARDIAN_ATTACK, 2.0F, 0.6F);
                        return false;
                    }
                    Vec3 dir = b.lockPos.subtract(eye).normalize();
                    Vec3 end = eye.add(dir.scale(32));
                    line(l, ParticleTypes.END_ROD, eye, end, 0.6D);
                    beamHit(b, eye, end, atk * 1.6F);
                    return t >= 30;
                }
                // barrido: el rayo gira alrededor del jefe a la altura del suelo
                double a = t * 0.12D;
                Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
                Vec3 from = b.position().add(0, 1.0D, 0);
                Vec3 end = from.add(dir.scale(22));
                line(l, PURPLE, from, end, 0.8D);
                beamHit(b, from, end, atk * 0.9F);
                return t >= 55;
            }
            case "leap": {
                if (!hasTarget) return true;
                if (t == 4) {
                    Vec3 d = target.position().subtract(b.position());
                    b.setDeltaMovement(d.x * 0.12D, 1.3D, d.z * 0.12D);
                    b.hurtMarked = true;
                    sound(b, SoundEvents.RAVAGER_ROAR, 2.0F, 1.2F);
                }
                if (t > 12 && (b.onGround() || t > 60)) {
                    for (LivingEntity e : foes(b, b.position(), 6 + b.getBbWidth())) {
                        hit(b, e, atk * 1.3F, false);
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 0.7D, 0));
                        e.hurtMarked = true;
                    }
                    ring(l, ParticleTypes.EXPLOSION, b.position(), 3, 8);
                    sound(b, SoundEvents.GENERIC_EXPLODE, 2.0F, 0.7F);
                    return true;
                }
                return false;
            }
            case "spin":
            case "tentacle_sweep": {
                b.setYRot(b.getYRot() + 36.0F);
                b.yBodyRot = b.getYRot();
                double r = id.equals("tentacle_sweep") ? 12.0D : 4.5D + b.getBbWidth() * 0.5D;
                ring(l, ParticleTypes.SWEEP_ATTACK, b.position().add(0, 1, 0), r * 0.7D, 6);
                if (t % 5 == 0) for (LivingEntity e : foes(b, b.position().add(0, 1, 0), r)) {
                    hit(b, e, atk * 0.6F, false);
                    Vec3 k = dirTo(b, e.position());
                    e.setDeltaMovement(k.x * 1.2D, 0.4D, k.z * 1.2D);
                    e.hurtMarked = true;
                }
                if (t % 10 == 0) sound(b, SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.6F);
                return t >= 40;
            }
            case "grab_throw": {
                if (!hasTarget) return true;
                if (t == 0) {
                    if (b.distanceTo(target) > b.getBbWidth() * 0.5F + 6) return true;
                    b.grabbed = target;
                }
                LivingEntity g = b.grabbed;
                if (g == null || !g.isAlive()) return true;
                if (t < 24) {
                    Vec3 hold = b.position().add(b.getLookAngle().multiply(1, 0, 1).normalize().scale(b.getBbWidth() * 0.5D + 1.5D)).add(0, b.getBbHeight() * 0.6D, 0);
                    g.teleportTo(hold.x, hold.y, hold.z);
                    g.setDeltaMovement(Vec3.ZERO);
                    if (t % 6 == 0) hit(b, g, 2.0F, false);
                    return false;
                }
                Vec3 k = b.getLookAngle().multiply(1, 0, 1).normalize().scale(2.4D);
                g.setDeltaMovement(k.x, 1.3D, k.z);
                g.hurtMarked = true;
                hit(b, g, atk, false);
                sound(b, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2.0F, 0.5F);
                return true;
            }
            case "shield": {
                b.shielded = true;
                if (t % 4 == 0) ring(l, ParticleTypes.ENCHANT, c, b.getBbWidth() + 1, 24);
                if (t == 0) sound(b, SoundEvents.BEACON_ACTIVATE, 2.0F, 0.6F);
                return t >= 80;
            }
            case "heal": {
                if (t % 5 == 0) {
                    b.heal(b.getMaxHealth() * 0.006F);
                    l.sendParticles(ParticleTypes.HEART, c.x, c.y + b.getBbHeight() * 0.4D, c.z, 2, b.getBbWidth() * 0.4D, 0.5, b.getBbWidth() * 0.4D, 0);
                }
                if (t == 0) sound(b, SoundEvents.ILLUSIONER_CAST_SPELL, 2.0F, 0.6F);
                return t >= 40;
            }
            case "darkness": {
                if (t == 4) {
                    for (LivingEntity e : foes(b, c, 28)) {
                        e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 140, 0), b);
                        e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0), b);
                    }
                    sound(b, SoundEvents.WARDEN_ROAR, 2.0F, 0.7F);
                    l.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y, c.z, 60, 4, 2, 4, 0.05);
                }
                return t >= 10;
            }
            case "gravity": {
                if (t == 4) {
                    for (LivingEntity e : foes(b, c, 18)) e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 50, 2), b);
                    sound(b, SoundEvents.SHULKER_BULLET_HIT, 2.0F, 0.5F);
                    ring(l, ParticleTypes.END_ROD, b.position(), 6, 40);
                }
                return t >= 20;
            }
            case "quake": {
                if (t % 8 == 0) {
                    for (LivingEntity e : foes(b, b.position(), 18))
                        if (e.onGround()) {
                            hit(b, e, 2.0F + atk * 0.15F, false);
                            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0), b);
                            e.setDeltaMovement(e.getDeltaMovement().add(0, 0.35D, 0));
                            e.hurtMarked = true;
                        }
                    sound(b, SoundEvents.GENERIC_EXPLODE, 1.5F, 0.4F);
                    l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, b.getX(), b.getY() + 0.2D, b.getZ(), 20, 8, 0.1, 8, 0.01);
                }
                return t >= 40;
            }
            case "arrow_storm": {
                if (!hasTarget) return true;
                if (t >= 8 && t % 3 == 0 && t <= 38) {
                    Arrow a = new Arrow(l, b);
                    a.setPos(c.x, c.y + b.getBbHeight() * 0.2D, c.z);
                    Vec3 to = center(target).subtract(a.position());
                    a.shoot(to.x, to.y + to.length() * 0.1D, to.z, 2.2F, 9.0F);
                    a.setBaseDamage(3.0D + atk * 0.1D);
                    a.pickup = AbstractArrow.Pickup.DISALLOWED;
                    l.addFreshEntity(a);
                    if (t % 6 == 0) sound(b, SoundEvents.SKELETON_SHOOT, 1.5F, 0.7F);
                }
                return t >= 40;
            }
            case "bone_rain":
            case "star_fall": {
                if (!hasTarget) return true;
                if (t >= 6 && t % 2 == 0 && t <= 50) {
                    double x = target.getX() + (b.getRandom().nextDouble() - 0.5D) * 10, z = target.getZ() + (b.getRandom().nextDouble() - 0.5D) * 10;
                    if (id.equals("star_fall") && t % 6 == 0) {
                        b.marks.add(new BossMark(new Vec3(x, ground(l, x, target.getY(), z), z), 20, "star", atk * 0.9F, 2.0D));
                    } else if (id.equals("bone_rain")) {
                        Arrow a = new Arrow(l, b);
                        a.setPos(x, target.getY() + 18, z);
                        a.shoot(0, -1, 0, 1.6F, 2.0F);
                        a.setBaseDamage(5.0D);
                        a.pickup = AbstractArrow.Pickup.DISALLOWED;
                        l.addFreshEntity(a);
                    }
                }
                return t >= 56;
            }
            case "freeze": {
                if (t < 8) {
                    l.sendParticles(ParticleTypes.SNOWFLAKE, c.x, c.y, c.z, 20, 2, 1, 2, 0.05);
                    return false;
                }
                for (LivingEntity e : foes(b, c, 11)) {
                    e.setTicksFrozen(e.getTicksRequiredToFreeze() + 200);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 3), b);
                    hit(b, e, atk * 0.5F, true);
                }
                ring(l, ParticleTypes.SNOWFLAKE, c, 6, 40);
                ring(l, ParticleTypes.SNOWFLAKE, c, 11, 60);
                sound(b, SoundEvents.GLASS_BREAK, 2.0F, 0.5F);
                return true;
            }
            case "firestorm": {
                if (!hasTarget) return true;
                if (t % 12 == 0 && t <= 48)
                    for (int i = 0; i < 3; i++) {
                        double x = target.getX() + (b.getRandom().nextDouble() - 0.5D) * 9, z = target.getZ() + (b.getRandom().nextDouble() - 0.5D) * 9;
                        b.marks.add(new BossMark(new Vec3(x, ground(l, x, target.getY(), z), z), 16, "fire", atk * 0.8F, 1.8D));
                    }
                l.sendParticles(ParticleTypes.LAVA, c.x, c.y, c.z, 3, 3, 2, 3, 0);
                return t >= 64;
            }
            case "blood_drain":
            case "soul_drain": {
                if (!hasTarget || b.distanceTo(target) > 18) return true;
                line(l, id.equals("soul_drain") ? PURPLE : RED, center(target), c, 0.7D);
                if (t % 5 == 0 && b.hasLineOfSight(target)) {
                    hit(b, target, 2.0F + atk * 0.08F, true);
                    b.heal(4.0F);
                }
                return t >= 40;
            }
            case "enrage": {
                if (t == 4) {
                    b.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 1));
                    b.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 0));
                    sound(b, SoundEvents.RAVAGER_ROAR, 3.0F, 0.4F);
                    l.sendParticles(ParticleTypes.ANGRY_VILLAGER, c.x, c.y + 1, c.z, 20, 1.5, 1.5, 1.5, 0);
                }
                return t >= 10;
            }
            case "black_hole": {
                if (t == 0) b.lockPos = hasTarget ? center(b).add(center(target)).scale(0.5D) : c;
                Vec3 h = b.lockPos;
                for (int i = 0; i < 3; i++) ring(l, ParticleTypes.REVERSE_PORTAL, h, 1.5D + i * 1.5D + (t % 10) * 0.1D, 16);
                l.sendParticles(ParticleTypes.SQUID_INK, h.x, h.y, h.z, 6, 0.4, 0.4, 0.4, 0.01);
                for (LivingEntity e : foes(b, h, 22)) {
                    Vec3 d = h.subtract(center(e));
                    double dist = d.length();
                    e.setDeltaMovement(e.getDeltaMovement().add(d.normalize().scale(Math.min(0.22D, 1.6D / Math.max(1, dist)))));
                    e.hurtMarked = true;
                    if (dist < 2.5D && t % 10 == 0) hit(b, e, 3.0F + atk * 0.2F, true);
                }
                if (t % 20 == 0) sound(b, SoundEvents.PORTAL_AMBIENT, 2.0F, 0.4F);
                return t >= 90;
            }
            case "void_rain": {
                if (!hasTarget) return true;
                if (t % 8 == 0 && t <= 64)
                    for (LivingEntity e : foes(b, c, 40))
                        for (int i = 0; i < 2; i++) {
                            double x = e.getX() + (b.getRandom().nextDouble() - 0.5D) * 7, z = e.getZ() + (b.getRandom().nextDouble() - 0.5D) * 7;
                            b.marks.add(new BossMark(new Vec3(x, ground(l, x, e.getY(), z), z), 18, "void", atk * 0.6F, 1.6D));
                        }
                return t >= 70;
            }
            case "disorient": {
                if (t == 4) for (LivingEntity e : foes(b, c, 24)) {
                    double x = e.getX() + (b.getRandom().nextDouble() - 0.5D) * 16, z = e.getZ() + (b.getRandom().nextDouble() - 0.5D) * 16;
                    e.teleportTo(x, ground(l, x, e.getY(), z), z);
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 140, 0), b);
                    l.sendParticles(ParticleTypes.PORTAL, e.getX(), e.getY() + 1, e.getZ(), 40, 0.5, 1, 0.5, 0.5);
                    sound(b, SoundEvents.CHORUS_FRUIT_TELEPORT, 2.0F, 0.6F);
                }
                return t >= 8;
            }
            case "wall_of_void": {
                // un muro bajo de vacio barre la zona: hay que saltarlo
                if (t == 0) {
                    Vec3 d = hasTarget ? dirTo(b, target.position()) : b.getLookAngle().multiply(1, 0, 1).normalize();
                    b.lockDir = d;
                    b.lockPos = b.position().subtract(d.scale(4));
                    sound(b, SoundEvents.WITHER_SPAWN, 1.5F, 1.5F);
                }
                Vec3 side = new Vec3(-b.lockDir.z, 0, b.lockDir.x);
                Vec3 mid = b.lockPos.add(b.lockDir.scale(t * 0.6D));
                for (int i = -14; i <= 14; i++) {
                    Vec3 p = mid.add(side.scale(i));
                    double y = ground(l, p.x, mid.y, p.z);
                    l.sendParticles(PURPLE, p.x, y + 0.3D, p.z, 1, 0.1, 0.2, 0.1, 0);
                    if (i % 2 == 0) l.sendParticles(ParticleTypes.REVERSE_PORTAL, p.x, y + 0.7D, p.z, 1, 0.1, 0.2, 0.1, 0);
                }
                for (LivingEntity e : foes(b, mid, 16)) {
                    double along = e.position().subtract(mid).dot(b.lockDir);
                    double across = Math.abs(e.position().subtract(mid).dot(side));
                    if (Math.abs(along) < 0.8D && across < 14.5D && e.getY() - ground(l, e.getX(), e.getY(), e.getZ()) < 0.9D && b.hitOnce.add(e.getUUID())) {
                        hit(b, e, atk * 1.2F, true);
                        e.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1), b);
                    }
                }
                return t >= 60;
            }
            case "cage": {
                if (!hasTarget) return true;
                if (t == 0) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 3), b);
                    b.marks.add(new BossMark(target.position(), 45, "void", atk * 1.4F, 2.2D));
                    sound(b, SoundEvents.IRON_DOOR_CLOSE, 2.0F, 0.5F);
                }
                if (t % 3 == 0) for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    line(l, PURPLE, target.position().add(Math.cos(a) * 1.4, 0, Math.sin(a) * 1.4), target.position().add(Math.cos(a) * 1.4, 2.5, Math.sin(a) * 1.4), 0.5);
                }
                return t >= 46;
            }
            case "curse": {
                if (t == 4) {
                    for (LivingEntity e : foes(b, c, 20)) {
                        e.addEffect(new MobEffectInstance(MobEffects.HUNGER, 300, 2), b);
                        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1), b);
                        e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 1), b);
                    }
                    sound(b, SoundEvents.ELDER_GUARDIAN_CURSE, 1.5F, 0.8F);
                    l.sendParticles(ParticleTypes.WITCH, c.x, c.y, c.z, 60, 6, 2, 6, 0.1);
                }
                return t >= 10;
            }
            case "nova": {
                // escondete: tras la cuenta atras, dana a todo el que este a la vista del jefe
                if (t < 60) {
                    if (t % 20 == 0) {
                        sound(b, SoundEvents.BEACON_POWER_SELECT, 3.0F, 0.5F + t / 80.0F);
                        for (LivingEntity e : foes(b, c, 64))
                            if (e instanceof Player p) p.displayClientMessage(net.minecraft.network.chat.Component.translatable("snowsmc.boss.hide",
                                    (60 - t) / 20).withStyle(net.minecraft.ChatFormatting.DARK_PURPLE), true);
                    }
                    l.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 10, b.getBbWidth(), b.getBbHeight() * 0.4D, b.getBbWidth(), 0.3);
                    return false;
                }
                if (t == 60) {
                    for (LivingEntity e : foes(b, c, 64)) if (b.hasLineOfSight(e)) hit(b, e, atk * 1.4F, true);
                    for (int i = 0; i < 4; i++) ring(l, ParticleTypes.END_ROD, c, 6 + i * 8, 60);
                    sound(b, SoundEvents.GENERIC_EXPLODE, 4.0F, 0.4F);
                }
                return t >= 64;
            }
            case "time_stop": {
                if (t == 2) {
                    for (LivingEntity e : foes(b, c, 48)) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 5), b);
                        e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 50, 3), b);
                        e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0), b);
                        b.marks.add(new BossMark(e.position(), 40, "star", atk * 1.0F, 2.4D));
                    }
                    sound(b, SoundEvents.BELL_RESONATE, 3.0F, 0.5F);
                }
                return t >= 42;
            }
            default:
                return true;
        }
    }

    static void beamHit(SnowBoss b, Vec3 from, Vec3 to, float dmg) {
        AABB box = new AABB(from, to).inflate(1.5D);
        for (Entity e : b.level().getEntities(b, box)) {
            if (!isFoe(b, e)) continue;
            Vec3 p = center(e);
            Vec3 d = to.subtract(from);
            double k = Math.max(0, Math.min(1, p.subtract(from).dot(d) / d.lengthSqr()));
            if (from.add(d.scale(k)).distanceTo(p) < 1.2D + e.getBbWidth() * 0.5D && b.hitOnce.add(e.getUUID())) {
                hit(b, (LivingEntity) e, dmg, true);
                e.setSecondsOnFire(3);
            }
        }
    }

    private BossAttacks() {}
}
