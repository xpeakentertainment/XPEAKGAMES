package com.xpeak.snowsmc.robot;

import com.xpeak.snowsmc.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.*;

/** Los 5 brazos robot de la version 2: Tesla, Criogenico, Taladro, Gravitatorio y Escudo. */
public final class RobotArmsV2 {
    private static final DustParticleOptions SPARK = new DustParticleOptions(new Vector3f(0.55F, 0.8F, 1.0F), 0.9F);
    private static final DustParticleOptions ICE = new DustParticleOptions(new Vector3f(0.7F, 0.95F, 1.0F), 1.3F);
    private static final DustParticleOptions GRAV = new DustParticleOptions(new Vector3f(0.7F, 0.3F, 1.0F), 1.2F);
    private static final DustParticleOptions SHIELD = new DustParticleOptions(new Vector3f(0.3F, 0.9F, 1.0F), 1.0F);

    // ------------------------------------------------------------------ Tesla: rayo en cadena

    public static final double TESLA_RANGE = 18.0D, TESLA_JUMP = 7.0D;
    public static final int TESLA_CHAIN = 5;

    /** Dispara un rayo que salta de enemigo en enemigo (hasta 5). Devuelve cuantos ha alcanzado. */
    public static int tesla(ServerPlayer player, HumanoidArm side, float mult) {
        ServerLevel level = player.serverLevel();
        Vec3 origin = RobotServer.armOrigin(player, side);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(TESLA_RANGE));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        EntityHitResult ehr = ProjectileUtil.getEntityHitResult(level, player, eye, end, player.getBoundingBox().expandTowards(look.scale(TESLA_RANGE)).inflate(1.5D),
                e -> e instanceof LivingEntity && e.isAlive() && e.isPickable() && e != player, 0.6F);
        LivingEntity first = ehr != null ? (LivingEntity) ehr.getEntity() : null;
        if (first == null) {
            // sin objetivo: busca el enemigo mas cercano al rayo (perdona la punteria)
            double best = 2.5D;
            for (Entity e : level.getEntities(player, new AABB(eye, end).inflate(2.5D), e -> e instanceof LivingEntity && e.isAlive() && e.isPickable())) {
                Vec3 c = e.position().add(0, e.getBbHeight() * 0.5D, 0);
                double d = distToSegment(c, eye, end);
                if (d < best && player.hasLineOfSight(e)) {
                    best = d;
                    first = (LivingEntity) e;
                }
            }
        }
        level.playSound(null, origin.x, origin.y, origin.z, ModSounds.TESLA_ZAP.get(), SoundSource.PLAYERS, 1.0F, 0.9F + player.getRandom().nextFloat() * 0.3F);
        if (first == null) {
            arc(level, origin, end);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, end.x, end.y, end.z, 12, 0.2D, 0.2D, 0.2D, 0.3D);
            return 0;
        }
        List<LivingEntity> hit = new ArrayList<>();
        Vec3 from = origin;
        LivingEntity cur = first;
        float dmg = 7.0F * mult;
        while (cur != null && hit.size() < TESLA_CHAIN) {
            Vec3 to = cur.position().add(0, cur.getBbHeight() * 0.5D, 0);
            arc(level, from, to);
            zap(player, cur, dmg);
            hit.add(cur);
            from = to;
            dmg *= 0.8F;
            LivingEntity next = null;
            double best = TESLA_JUMP * TESLA_JUMP;
            for (Entity e : level.getEntities(player, cur.getBoundingBox().inflate(TESLA_JUMP), e -> e instanceof LivingEntity && e.isAlive() && e.isPickable())) {
                if (hit.contains(e) || e instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
                double d = e.distanceToSqr(cur);
                if (d < best) {
                    best = d;
                    next = (LivingEntity) e;
                }
            }
            cur = next;
        }
        return hit.size();
    }

    private static void zap(ServerPlayer player, LivingEntity e, float dmg) {
        int invul = e.invulnerableTime;
        e.invulnerableTime = 0;
        if (!e.hurt(player.damageSources().indirectMagic(player, player), dmg)) e.invulnerableTime = invul;
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2), player);
        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0), player);
        ((ServerLevel) e.level()).sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + e.getBbHeight() * 0.5D, e.getZ(), 16, 0.3D, 0.4D, 0.3D, 0.4D);
    }

    /** Arco electrico en zigzag entre dos puntos. */
    public static void arc(ServerLevel level, Vec3 a, Vec3 b) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        int n = Math.max(4, (int) (len * 4));
        var r = level.random;
        Vec3 prev = a;
        for (int i = 1; i <= n; i++) {
            Vec3 p = a.add(d.scale(i / (double) n));
            if (i < n) p = p.add((r.nextDouble() - 0.5D) * 0.5D, (r.nextDouble() - 0.5D) * 0.5D, (r.nextDouble() - 0.5D) * 0.5D);
            for (int k = 0; k < 3; k++) {
                Vec3 q = prev.add(p.subtract(prev).scale(k / 3.0D));
                level.sendParticles(SPARK, q.x, q.y, q.z, 1, 0, 0, 0, 0);
            }
            if (i % 3 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.05D, 0.05D, 0.05D, 0.05D);
            prev = p;
        }
    }

    private static double distToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double t = Math.max(0, Math.min(1, p.subtract(a).dot(ab) / Math.max(1e-6, ab.lengthSqr())));
        return p.distanceTo(a.add(ab.scale(t)));
    }

    // ------------------------------------------------------------------ Criogenico: rayo de hielo continuo

    public static final double CRYO_RANGE = 9.0D;

    /** Rayo helado: ralentiza, congela y dana; convierte el agua en hielo y la lava en obsidiana. */
    public static boolean cryo(ServerPlayer player, HumanoidArm side, float mult) {
        ServerLevel level = player.serverLevel();
        Vec3 origin = RobotServer.armOrigin(player, side);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        var rnd = player.getRandom();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(CRYO_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
        double len = hit.getType() == HitResult.Type.MISS ? CRYO_RANGE : hit.getLocation().distanceTo(origin);
        for (double t = 0.3D; t < len; t += 0.45D) {
            Vec3 p = origin.add(look.scale(t));
            level.sendParticles(ICE, p.x, p.y, p.z, 1, 0.04D, 0.04D, 0.04D, 0.0D);
        }
        if (player.tickCount % 2 == 0) {
            Vec3 tip = origin.add(look.scale(len));
            level.sendParticles(ParticleTypes.SNOWFLAKE, tip.x, tip.y, tip.z, 4, 0.25D, 0.25D, 0.25D, 0.03D);
        }
        if (player.tickCount % 8 == 0)
            level.playSound(null, origin.x, origin.y, origin.z, ModSounds.CRYO_BEAM.get(), SoundSource.PLAYERS, 0.7F, 1.2F + rnd.nextFloat() * 0.2F);
        if (player.tickCount % 4 == 0) {
            AABB box = player.getBoundingBox().expandTowards(look.scale(CRYO_RANGE)).inflate(1.2D);
            for (Entity e : level.getEntities(player, box, e -> e instanceof LivingEntity && e.isAlive())) {
                Vec3 c = e.position().add(0, e.getBbHeight() * 0.5D, 0);
                if (distToSegment(c, origin, origin.add(look.scale(len))) > 0.9D + e.getBbWidth() * 0.5D) continue;
                LivingEntity le = (LivingEntity) e;
                le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3), player);
                le.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 1), player);
                if (le.canFreeze()) le.setTicksFrozen(Math.min(le.getTicksRequiredToFreeze() + 60, le.getTicksFrozen() + 30));
                le.clearFire();
                int invul = le.invulnerableTime;
                le.invulnerableTime = 0;
                if (!le.hurt(player.damageSources().freeze(), 1.5F * mult)) le.invulnerableTime = invul;
            }
        }
        if (player.tickCount % 5 == 0 && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos at = hit.getBlockPos();
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                if (!level.mayInteract(player, q)) continue;
                BlockState s = level.getBlockState(q);
                if (s.getFluidState().is(Fluids.WATER) && s.getFluidState().isSource() && s.is(Blocks.WATER)) level.setBlockAndUpdate(q, Blocks.ICE.defaultBlockState());
                else if (s.getFluidState().is(Fluids.LAVA) && s.is(Blocks.LAVA)) level.setBlockAndUpdate(q, s.getFluidState().isSource()
                        ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState());
                else if (s.is(BlockTags.FIRE)) level.removeBlock(q, false);
            }
            BlockPos above = at.relative(hit.getDirection());
            if (hit.getDirection() == Direction.UP && level.isEmptyBlock(above) && Blocks.SNOW.defaultBlockState().canSurvive(level, above) && rnd.nextInt(3) == 0)
                level.setBlockAndUpdate(above, Blocks.SNOW.defaultBlockState());
        }
        return true;
    }

    // ------------------------------------------------------------------ Taladro: mina 3x3

    public static final double DRILL_RANGE = 4.5D;

    /** Taladro: cada 6 ticks rompe un 3x3 de bloques (como un pico) y hace dano a lo que tenga delante. Devuelve bloques rotos. */
    public static int drill(ServerPlayer player, HumanoidArm side, float mult) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 tip = RobotServer.armOrigin(player, side).add(look.scale(0.9D));
        level.sendParticles(ParticleTypes.SMOKE, tip.x, tip.y, tip.z, 1, 0.05D, 0.05D, 0.05D, 0.01D);
        if (player.tickCount % 5 == 0)
            level.playSound(null, tip.x, tip.y, tip.z, ModSounds.DRILL.get(), SoundSource.PLAYERS, 0.7F, 0.9F + player.getRandom().nextFloat() * 0.2F);
        if (player.tickCount % 5 == 0) {
            AABB box = player.getBoundingBox().expandTowards(look.scale(2.6D)).inflate(0.6D);
            for (Entity e : level.getEntities(player, box, e -> e instanceof LivingEntity && e.isAlive() && e.isPickable())) {
                Vec3 to = e.position().add(0, e.getBbHeight() * 0.5D, 0).subtract(eye);
                if (to.length() > 3.2D || to.normalize().dot(look) < 0.5D) continue;
                int invul = e.invulnerableTime;
                e.invulnerableTime = 0;
                if (!e.hurt(player.damageSources().playerAttack(player), 4.0F * mult)) e.invulnerableTime = invul;
                level.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() * 0.5D, e.getZ(), 4, 0.3D, 0.3D, 0.3D, 0.2D);
            }
        }
        if (player.tickCount % 6 != 0) return 0;
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(DRILL_RANGE)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) return 0;
        return drillAt(player, hit.getBlockPos(), hit.getDirection());
    }

    /** Rompe el 3x3 perpendicular a la cara golpeada (publico para las pruebas). */
    public static int drillAt(ServerPlayer player, BlockPos center, Direction face) {
        ServerLevel level = player.serverLevel();
        Direction.Axis axis = face.getAxis();
        int broken = 0;
        for (int a = -1; a <= 1; a++)
            for (int b = -1; b <= 1; b++) {
                BlockPos p = switch (axis) {
                    case X -> center.offset(0, a, b);
                    case Y -> center.offset(a, 0, b);
                    default -> center.offset(a, b, 0);
                };
                if (breakBlock(player, level, p)) broken++;
            }
        if (broken > 0) {
            Vec3 c = Vec3.atCenterOf(center);
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 3, 0.6D, 0.6D, 0.6D, 0.02D);
        }
        return broken;
    }

    private static boolean breakBlock(ServerPlayer player, ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.isAir() || !s.getFluidState().isEmpty() && s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) return false;
        float hard = s.getDestroySpeed(level, p);
        if (hard < 0 || hard > 30.0F) return false; // ni roca madre ni obsidiana
        if (!level.mayInteract(player, p) || !player.mayBuild()) return false;
        if (net.minecraftforge.common.ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, p) == -1) return false;
        return level.destroyBlock(p, !player.getAbilities().instabuild, player);
    }

    // ------------------------------------------------------------------ Gravitatorio: agarrar y lanzar criaturas

    public static final double GRAVITY_RANGE = 14.0D;
    private static final Map<UUID, Integer> HELD_LEFT = new HashMap<>(), HELD_RIGHT = new HashMap<>();

    private static Map<UUID, Integer> heldMap(HumanoidArm side) {
        return side == HumanoidArm.LEFT ? HELD_LEFT : HELD_RIGHT;
    }

    @Nullable
    public static Entity held(ServerPlayer player, HumanoidArm side) {
        Integer id = heldMap(side).get(player.getUUID());
        if (id == null) return null;
        Entity e = player.level().getEntity(id);
        if (e == null || !e.isAlive() || e.distanceToSqr(player) > 40 * 40) {
            heldMap(side).remove(player.getUUID());
            return null;
        }
        return e;
    }

    public static boolean canGrab(Entity e) {
        if (!(e instanceof LivingEntity le) || !e.isAlive()) return false;
        if (e instanceof com.xpeak.snowsmc.boss.SnowBoss || e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon
                || e instanceof net.minecraft.world.entity.boss.wither.WitherBoss) return false;
        if (e instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        return le.getMaxHealth() <= 150.0F;
    }

    /** Clic: agarra la criatura que miras. Devuelve la criatura agarrada (o null). */
    @Nullable
    public static Entity grab(ServerPlayer player, HumanoidArm side) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(GRAVITY_RANGE));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        EntityHitResult ehr = ProjectileUtil.getEntityHitResult(level, player, eye, end, player.getBoundingBox().expandTowards(look.scale(GRAVITY_RANGE)).inflate(1.5D),
                RobotArmsV2::canGrab, 0.8F);
        Entity target = ehr != null ? ehr.getEntity() : null;
        if (target == null) {
            double best = 2.0D;
            for (Entity e : level.getEntities(player, new AABB(eye, end).inflate(2.0D), RobotArmsV2::canGrab)) {
                double d = distToSegment(e.position().add(0, e.getBbHeight() * 0.5D, 0), eye, end);
                if (d < best && player.hasLineOfSight(e)) {
                    best = d;
                    target = e;
                }
            }
        }
        if (target == null) return null;
        heldMap(side).put(player.getUUID(), target.getId());
        level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.GRAVITY_GRAB.get(), SoundSource.PLAYERS, 1.0F, 1.2F);
        return target;
    }

    /** Segundo clic: lanza la criatura agarrada a toda velocidad. */
    public static boolean throwHeld(ServerPlayer player, HumanoidArm side, float mult) {
        Entity e = held(player, side);
        heldMap(side).remove(player.getUUID());
        if (e == null) return false;
        Vec3 v = player.getLookAngle().scale(2.6D * mult);
        e.setDeltaMovement(v.x, v.y + 0.25D, v.z);
        e.hurtMarked = true;
        e.fallDistance = 0;
        if (e instanceof LivingEntity le) {
            le.hurt(player.damageSources().playerAttack(player), 4.0F * mult);
            THROWN.put(e.getId(), 40);
        }
        player.level().playSound(null, e.getX(), e.getY(), e.getZ(), ModSounds.GRAVITY_THROW.get(), SoundSource.PLAYERS, 1.0F, 0.8F);
        return true;
    }

    /** Criaturas lanzadas: se hacen dano al chocar contra una pared o el suelo. */
    private static final Map<Integer, Integer> THROWN = new HashMap<>();

    /** Cada tick: la criatura agarrada flota delante del brazo; las lanzadas chocan. */
    public static void tickHeld(ServerPlayer player) {
        for (HumanoidArm side : HumanoidArm.values()) {
            Entity e = held(player, side);
            if (e == null) continue;
            ItemStack armStack = RobotHelper.getArm(RobotHelper.getTorso(player), side);
            if (RobotHelper.armType(armStack) != RobotArmType.GRAVITY) {
                heldMap(side).remove(player.getUUID());
                continue;
            }
            Vec3 target = player.getEyePosition().add(player.getLookAngle().scale(3.0D + e.getBbWidth())).subtract(0, e.getBbHeight() * 0.5D, 0);
            Vec3 pull = target.subtract(e.position()).scale(0.35D);
            e.setDeltaMovement(pull);
            e.hurtMarked = true;
            e.fallDistance = 0;
            if (player.tickCount % 2 == 0)
                player.serverLevel().sendParticles(GRAV, e.getX(), e.getY() + e.getBbHeight() * 0.5D, e.getZ(), 3, e.getBbWidth() * 0.6D, e.getBbHeight() * 0.5D,
                        e.getBbWidth() * 0.6D, 0.0D);
        }
    }

    public static void tickThrown(net.minecraft.server.MinecraftServer server) {
        if (THROWN.isEmpty()) return;
        Iterator<Map.Entry<Integer, Integer>> it = THROWN.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Integer> en = it.next();
            Entity e = null;
            for (ServerLevel l : server.getAllLevels()) {
                e = l.getEntity(en.getKey());
                if (e != null) break;
            }
            int left = en.getValue() - 1;
            if (e == null || left <= 0 || !e.isAlive()) {
                it.remove();
                continue;
            }
            en.setValue(left);
            if (left < 38 && (e.horizontalCollision || e.onGround()) && e instanceof LivingEntity le) {
                double speed = e.getDeltaMovement().length();
                ServerLevel level = (ServerLevel) e.level();
                le.hurt(level.damageSources().flyIntoWall(), (float) Math.max(3.0D, speed * 6.0D));
                level.sendParticles(ParticleTypes.EXPLOSION, e.getX(), e.getY() + 0.5D, e.getZ(), 1, 0, 0, 0, 0);
                it.remove();
            }
        }
    }

    public static void release(Player player) {
        HELD_LEFT.remove(player.getUUID());
        HELD_RIGHT.remove(player.getUUID());
    }

    // ------------------------------------------------------------------ Escudo: barrera de energia

    /** Mientras mantienes el clic: barrera delante que para proyectiles, empuja a los enemigos y te da resistencia. */
    public static int shield(ServerPlayer player, HumanoidArm side, float mult) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 center = player.getEyePosition().add(look.scale(1.6D)).subtract(0, 0.3D, 0);
        Vec3 right = new Vec3(-look.z, 0, look.x).normalize();
        Vec3 up = right.cross(look).normalize();
        double t = player.tickCount * 0.25D;
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI * 2 / 10 + t;
            Vec3 p = center.add(right.scale(Math.cos(a) * 1.4D)).add(up.scale(Math.sin(a) * 1.4D));
            level.sendParticles(SHIELD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        if (player.tickCount % 3 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, 2, 0.6D, 0.6D, 0.6D, 0.02D);
        if (player.tickCount % 20 == 0)
            level.playSound(null, center.x, center.y, center.z, ModSounds.SHIELD_HUM.get(), SoundSource.PLAYERS, 0.6F, 1.0F);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 12, mult > 1.0F ? 2 : 1, false, false, true));
        int blocked = 0;
        // proyectiles enemigos que vienen hacia ti: se desintegran
        for (Entity e : level.getEntities(player, player.getBoundingBox().inflate(5.0D), e -> e instanceof Projectile)) {
            Projectile pr = (Projectile) e;
            if (pr.getOwner() == player) continue;
            Vec3 to = e.position().subtract(player.getEyePosition());
            if (to.normalize().dot(look) < 0.2D) continue;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY(), e.getZ(), 8, 0.2D, 0.2D, 0.2D, 0.2D);
            e.discard();
            blocked++;
        }
        // empuje a lo que tengas delante
        if (player.tickCount % 5 == 0) {
            for (Entity e : level.getEntities(player, player.getBoundingBox().inflate(3.0D), e -> e instanceof LivingEntity && e.isAlive())) {
                Vec3 to = e.position().subtract(player.position());
                if (to.horizontalDistance() < 0.01D || to.normalize().dot(look) < 0.3D) continue;
                Vec3 push = new Vec3(to.x, 0, to.z).normalize().scale(0.9D * mult);
                e.setDeltaMovement(e.getDeltaMovement().add(push.x, 0.25D, push.z));
                e.hurtMarked = true;
                blocked++;
            }
        }
        return blocked;
    }

    private RobotArmsV2() {}
}
