package com.xpeak.snowsmc.robot;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.network.V4Network;
import com.xpeak.snowsmc.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Vector3f;

import java.util.*;

/**
 * Brazos de la version 6: tenaza, redstone, nuclear, maximizador, minimizador, ametrallador y francotirador.
 */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID)
public final class RobotArmsV6 {
    public static RegistryObject<Block> ROUTED_WIRE;
    private static boolean done;

    public static void init() {
        if (done) return;
        done = true;
        ROUTED_WIRE = ModBlocks.BLOCKS.register("routed_wire", () -> new RoutedWireBlock(BlockBehaviour.Properties.of().noCollission().instabreak()
                .noOcclusion().sound(SoundType.STONE).pushReaction(PushReaction.DESTROY)));
    }

    /** Un tick de un brazo v6 mientras se mantiene pulsado. */
    static boolean tick(ServerPlayer p, ItemStack torso, HumanoidArm side, ItemStack arm, RobotArmType type, boolean prev, int cd,
                        RobotServer.ArmState s, boolean left, float mult) {
        boolean press = !prev;
        switch (type) {
            case CLAW -> {
                boolean r = claw(p, side, arm, press && cd <= 0);
                if (press) cooldown(s, left, 6);
                RobotHelper.setArm(torso, side, arm);
                return r;
            }
            case REDSTONE -> {
                if (!press || cd > 0) return false;
                cooldown(s, left, 5);
                if (redstone(p)) {
                    if (p.getRandom().nextInt(4) == 0) RobotHelper.wear(arm, 1);
                    RobotHelper.setArm(torso, side, arm);
                    return true;
                }
                return false;
            }
            case NUCLEAR -> {
                if (!press || cd > 0) return false;
                if (!hasAmmo(p, arm, 1)) {
                    noAmmo(p, type);
                    return false;
                }
                if (!nuke(p)) return false;
                useAmmo(p, arm, 1);
                RobotHelper.wear(arm, 5);
                RobotHelper.setArm(torso, side, arm);
                cooldown(s, left, 200);
                return true;
            }
            case MAXIMIZER, MINIMIZER -> {
                if (!hasAmmo(p, arm, 1)) {
                    if (press) noAmmo(p, type);
                    return false;
                }
                if (!scaleTick(p, side, type == RobotArmType.MAXIMIZER, press)) return false;
                useAmmo(p, arm, 1);
                if (p.tickCount % 40 == 0) RobotHelper.wear(arm, 1);
                RobotHelper.setArm(torso, side, arm);
                return true;
            }
            case MINIGUN -> {
                if (!hasAmmo(p, arm, 1)) {
                    if (press) noAmmo(p, type);
                    return false;
                }
                minigun(p, side, mult);
                useAmmo(p, arm, 1);
                if (p.tickCount % 20 == 0) RobotHelper.wear(arm, 1);
                RobotHelper.setArm(torso, side, arm);
                return true;
            }
            case SNIPER -> {
                // mantener = apuntar (se dispara al soltar)
                int h = HOLD.merge(holdKey(p, left), 1, Integer::sum);
                if (h == 7) p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    // ------------------------------------------------------------------ utilidades

    private static void cooldown(RobotServer.ArmState s, boolean left, int t) {
        if (left) s.leftCooldown = t;
        else s.rightCooldown = t;
    }

    private static boolean hasAmmo(ServerPlayer p, ItemStack arm, int n) {
        return p.getAbilities().instabuild || RobotHelper.getAmmo(arm) >= n;
    }

    private static void useAmmo(ServerPlayer p, ItemStack arm, int n) {
        if (!p.getAbilities().instabuild) RobotHelper.setAmmo(arm, RobotHelper.getAmmo(arm) - n);
    }

    private static void noAmmo(ServerPlayer p, RobotArmType type) {
        p.level().playSound(null, p.blockPosition(), com.xpeak.snowsmc.registry.ModSounds.ROBOT_NO_AMMO.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        p.displayClientMessage(Component.translatable("item.snowsmc.robot.no_ammo." + type.id).withStyle(ChatFormatting.GOLD), true);
    }

    private static void say(ServerPlayer p, String key, Object... args) {
        p.displayClientMessage(Component.translatable(key, args).withStyle(ChatFormatting.AQUA), true);
    }

    /** Lo primero que hay en la linea de vista: entidad (si la hay antes que un bloque) o bloque. */
    private static HitResult aim(ServerPlayer p, double range, double spread) {
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        if (spread > 0) dir = dir.add((p.getRandom().nextDouble() - 0.5) * spread, (p.getRandom().nextDouble() - 0.5) * spread,
                (p.getRandom().nextDouble() - 0.5) * spread).normalize();
        Vec3 end = eye.add(dir.scale(range));
        BlockHitResult bh = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 stop = bh.getType() == HitResult.Type.MISS ? end : bh.getLocation();
        EntityHitResult eh = ProjectileUtil.getEntityHitResult(p.level(), p, eye, stop, new AABB(eye, stop).inflate(1.0D),
                e -> e.isPickable() && !e.isSpectator() && e != p && e.isAlive());
        return eh != null ? eh : (bh.getType() == HitResult.Type.MISS ? BlockHitResult.miss(end, Direction.UP, BlockPos.containing(end)) : bh);
    }

    private static void trail(ServerLevel l, Vec3 a, Vec3 b, net.minecraft.core.particles.ParticleOptions part, double step) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 0.01) return;
        Vec3 u = d.scale(1.0 / len);
        for (double t = 0.5; t < len; t += step) l.sendParticles(part, a.x + u.x * t, a.y + u.y * t, a.z + u.z * t, 1, 0, 0, 0, 0);
    }

    // ================================================================== TENAZA

    public static final String CLAW_KIND = "ClawKind", CLAW_CHARGE = "ClawCharge", CLAW_BEAM = "ClawBeam";
    public static final String BEAM = "exo_beam";
    private static final Map<UUID, Object[]> BEAMS = new HashMap<>(); // {lado, ticks}

    /**
     * Mantener pulsado: atrapa el proyectil mas cercano (flecha, bola de fuego...) delante del brazo y absorbe su energia poco a
     * poco. Al 100 % forma parte del brazo: con otro clic lo relanzas. Tambien absorbe el rayo del exobrazo (ver absorbBeam).
     */
    static boolean claw(ServerPlayer p, HumanoidArm side, ItemStack arm, boolean press) {
        CompoundTag tag = arm.getOrCreateTag();
        String kind = tag.getString(CLAW_KIND);
        int charge = tag.getInt(CLAW_CHARGE);
        ServerLevel l = p.serverLevel();
        if (!kind.isEmpty() && charge >= 100) {
            if (press) launch(p, side, arm, kind);
            return press;
        }
        Vec3 hold = RobotServer.armOrigin(p, side).add(p.getLookAngle().scale(1.6D));
        Projectile target = null;
        double best = Double.MAX_VALUE;
        for (Projectile pr : l.getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(10.0D),
                e -> e.isAlive() && e.getOwner() != p && !(e instanceof FishingHook) && !(e instanceof HarpoonEntity) && !(e instanceof ThrownBlockEntity))) {
            double d = pr.distanceToSqr(hold);
            if (d < best) {
                best = d;
                target = pr;
            }
        }
        if (target == null) {
            if (p.tickCount % 4 == 0) l.sendParticles(ParticleTypes.ENCHANT, hold.x, hold.y, hold.z, 3, 0.3, 0.3, 0.3, 0.3);
            return true;
        }
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(target.getType());
        String k = id == null ? "minecraft:arrow" : id.toString();
        if (!k.equals(kind)) charge = 0;
        // lo frena y lo arrastra hasta la tenaza (sin dejar que te toque)
        target.setNoGravity(true);
        target.setDeltaMovement(hold.subtract(target.position()).scale(0.4D));
        if (target instanceof AbstractHurtingProjectile h) {
            h.xPower = 0;
            h.yPower = 0;
            h.zPower = 0;
        }
        charge = Math.min(100, charge + 10);
        trail(l, target.position(), hold, ParticleTypes.ELECTRIC_SPARK, 0.5D);
        if (charge >= 100) {
            target.discard();
            l.sendParticles(ParticleTypes.FLASH, hold.x, hold.y, hold.z, 1, 0, 0, 0, 0);
            l.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.6F);
            say(p, "snowsmc.claw.ready");
        } else say(p, "snowsmc.claw.absorbing", charge);
        tag.putString(CLAW_KIND, k);
        tag.putInt(CLAW_CHARGE, charge);
        return true;
    }

    /** Relanza lo absorbido: el proyectil (mas rapido y fuerte) o el rayo completo del exobrazo. */
    static void launch(ServerPlayer p, HumanoidArm side, ItemStack arm, String kind) {
        CompoundTag tag = arm.getOrCreateTag();
        tag.remove(CLAW_KIND);
        tag.remove(CLAW_CHARGE);
        ServerLevel l = p.serverLevel();
        Vec3 o = RobotServer.armOrigin(p, side), look = p.getLookAngle();
        l.playSound(null, p.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.2F, 0.7F);
        if (kind.equals(BEAM)) {
            tag.putBoolean(CLAW_BEAM, true);
            BEAMS.put(p.getUUID(), new Object[]{side, 100});
            return;
        }
        Entity e = EntityType.byString(kind).map(t -> t.create(l)).orElse(null);
        if (!(e instanceof Projectile pr)) return;
        pr.setOwner(p);
        pr.moveTo(o.x, o.y, o.z, p.getYRot(), p.getXRot());
        if (pr instanceof AbstractHurtingProjectile h) {
            h.xPower = look.x * 0.15D;
            h.yPower = look.y * 0.15D;
            h.zPower = look.z * 0.15D;
            h.setDeltaMovement(look.scale(0.6D));
        } else {
            pr.shoot(look.x, look.y, look.z, 3.2F, 0.5F);
            if (pr instanceof AbstractArrow a) {
                a.setBaseDamage(a.getBaseDamage() * 2.0D);
                a.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            }
        }
        l.addFreshEntity(pr);
        l.sendParticles(ParticleTypes.ELECTRIC_SPARK, o.x, o.y, o.z, 12, 0.2, 0.2, 0.2, 0.2);
    }

    /**
     * El rayo del exobrazo de otro jugador te da: si estas absorbiendo con la tenaza (clic mantenido), en vez de hacerte dano
     * se carga en el brazo. Devuelve true si lo ha absorbido.
     */
    public static boolean absorbBeam(ServerPlayer target) {
        ItemStack torso = RobotHelper.getTorso(target);
        if (torso.isEmpty()) return false;
        RobotServer.ArmState s = RobotServer.state(target);
        for (HumanoidArm side : HumanoidArm.values()) {
            boolean down = side == HumanoidArm.LEFT ? s.leftDown : s.rightDown;
            ItemStack arm = RobotHelper.getArm(torso, side);
            if (!down || RobotHelper.armType(arm) != RobotArmType.CLAW) continue;
            CompoundTag tag = arm.getOrCreateTag();
            int charge = BEAM.equals(tag.getString(CLAW_KIND)) ? tag.getInt(CLAW_CHARGE) : 0;
            if (charge >= 100) return true;
            charge = Math.min(100, charge + 10);
            tag.putString(CLAW_KIND, BEAM);
            tag.putInt(CLAW_CHARGE, charge);
            RobotHelper.setArm(torso, side, arm);
            say(target, charge >= 100 ? "snowsmc.claw.beam_ready" : "snowsmc.claw.absorbing", charge);
            return true;
        }
        return false;
    }

    // ================================================================== REDSTONE

    /** Toca redstone: la convierte en redstone dirigida y cambia hacia donde va; repetidores, comparadores y observadores giran. */
    static boolean redstone(ServerPlayer p) {
        HitResult h = p.pick(6.0D, 0.0F, false);
        if (!(h instanceof BlockHitResult bh) || h.getType() != HitResult.Type.BLOCK) return false;
        ServerLevel l = p.serverLevel();
        BlockPos pos = bh.getBlockPos();
        BlockState st = l.getBlockState(pos);
        if (!p.mayBuild()) return false;
        if (st.getBlock() instanceof RoutedWireBlock) {
            if (p.isShiftKeyDown()) {
                l.setBlock(pos, Block.updateFromNeighbourShapes(Blocks.REDSTONE_WIRE.defaultBlockState(), l, pos), 3);
                say(p, "snowsmc.redstone.reverted");
            } else {
                BlockState n = RoutedWireBlock.cycle(l, pos, st);
                say(p, "snowsmc.redstone.mode", Component.translatable("snowsmc.redstone.mode." + n.getValue(RoutedWireBlock.MODE)));
            }
        } else if (st.getBlock() instanceof RedStoneWireBlock) {
            BlockState n = ROUTED_WIRE.get().defaultBlockState();
            l.setBlock(pos, n, 3);
            RoutedWireBlock.update(l, pos, n);
            say(p, "snowsmc.redstone.mode", Component.translatable("snowsmc.redstone.mode.0"));
        } else if (st.hasProperty(HorizontalDirectionalBlock.FACING) && (st.getBlock() instanceof DiodeBlock)) {
            Direction f = st.getValue(HorizontalDirectionalBlock.FACING).getClockWise();
            l.setBlock(pos, st.setValue(HorizontalDirectionalBlock.FACING, f), 3);
            say(p, "snowsmc.redstone.rotated", Component.translatable("snowsmc.dir." + dirKey(f.getOpposite())));
        } else if (st.hasProperty(DirectionalBlock.FACING) && (st.getBlock() instanceof ObserverBlock || st.is(Blocks.DISPENSER) || st.is(Blocks.DROPPER))) {
            Direction f = st.getValue(DirectionalBlock.FACING);
            Direction[] all = Direction.values();
            Direction n = all[(f.ordinal() + 1) % all.length];
            l.setBlock(pos, st.setValue(DirectionalBlock.FACING, n), 3);
            say(p, "snowsmc.redstone.rotated", Component.translatable("snowsmc.dir." + dirKey(n)));
        } else return false;
        l.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 1.0F, 1.2F);
        l.sendParticles(new DustParticleOptions(new Vector3f(1.0F, 0.1F, 0.1F), 1.0F), pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 12,
                0.3, 0.1, 0.3, 0);
        return true;
    }

    private static String dirKey(Direction d) {
        return switch (d) {
            case NORTH -> "n";
            case SOUTH -> "s";
            case EAST -> "e";
            case WEST -> "w";
            case UP -> "up";
            default -> "down";
        };
    }

    // ================================================================== NUCLEAR

    private static final class Nuke {
        final ResourceKey<Level> dim;
        final BlockPos at;
        final UUID owner;
        int ticks = 160;

        Nuke(ResourceKey<Level> dim, BlockPos at, UUID owner) {
            this.dim = dim;
            this.at = at;
            this.owner = owner;
        }
    }

    private static final List<Nuke> NUKES = new ArrayList<>();
    public static int detonations;

    /** El clic elige donde cae la bomba (hasta 300 bloques). Suena la alarma y a los 8 segundos explota. */
    static boolean nuke(ServerPlayer p) {
        HitResult h = p.pick(300.0D, 0.0F, false);
        if (h.getType() != HitResult.Type.BLOCK) {
            p.displayClientMessage(Component.translatable("snowsmc.nuke.out_of_range").withStyle(ChatFormatting.RED), true);
            return false;
        }
        BlockPos at = ((BlockHitResult) h).getBlockPos();
        NUKES.add(new Nuke(p.level().dimension(), at, p.getUUID()));
        alarm(p.serverLevel(), at, 8);
        return true;
    }

    private static SoundEvent sound(String id) {
        SoundEvent s = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
        return s != null ? s : SoundEvents.COMPARATOR_CLICK;
    }

    private static void alarm(ServerLevel l, BlockPos at, int secs) {
        for (ServerPlayer pl : l.players()) {
            if (pl.blockPosition().distSqr(at) > 600 * 600) continue;
            pl.playNotifySound(sound("minecraft:event.raid.horn"), SoundSource.HOSTILE, 1.0F, 0.8F);
            pl.displayClientMessage(Component.translatable("snowsmc.nuke.alert", secs, at.getX(), at.getY(), at.getZ())
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        Iterator<Nuke> it = NUKES.iterator();
        while (it.hasNext()) {
            Nuke n = it.next();
            ServerLevel l = server.getLevel(n.dim);
            if (l == null) {
                it.remove();
                continue;
            }
            n.ticks--;
            if (n.ticks % 20 == 0 && n.ticks > 0) alarm(l, n.at, n.ticks / 20);
            if (n.ticks % 10 == 0)
                for (ServerPlayer pl : l.players())
                    if (pl.blockPosition().distSqr(n.at) < 600 * 600) pl.playNotifySound(sound("minecraft:block.note_block.bell"), SoundSource.HOSTILE, 1.0F, 2.0F);
            l.sendParticles(new DustParticleOptions(new Vector3f(1.0F, 0.0F, 0.0F), 3.0F), n.at.getX() + 0.5, n.at.getY() + 1.0 + (n.ticks % 20), n.at.getZ() + 0.5,
                    6, 0.2, 2.0, 0.2, 0);
            if (n.ticks <= 0) {
                it.remove();
                detonate(l, n.at, n.owner);
            }
        }
        // rayo del exobrazo absorbido por la tenaza
        Iterator<Map.Entry<UUID, Object[]>> bi = BEAMS.entrySet().iterator();
        while (bi.hasNext()) {
            var e = bi.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            HumanoidArm side = (HumanoidArm) e.getValue()[0];
            int t = (Integer) e.getValue()[1] - 1;
            e.getValue()[1] = t;
            if (p == null || !p.isAlive() || t <= 0) {
                bi.remove();
                if (p != null) setBeamFlag(p, side, false);
                continue;
            }
            RobotServer.exoBeam(p, side, 1.5F);
        }
    }

    private static void setBeamFlag(ServerPlayer p, HumanoidArm side, boolean on) {
        ItemStack torso = RobotHelper.getTorso(p);
        if (torso.isEmpty()) return;
        ItemStack arm = RobotHelper.getArm(torso, side);
        if (RobotHelper.armType(arm) != RobotArmType.CLAW) return;
        if (on) arm.getOrCreateTag().putBoolean(CLAW_BEAM, true);
        else arm.getOrCreateTag().remove(CLAW_BEAM);
        RobotHelper.setArm(torso, side, arm);
    }

    /** La explosion: tan grande como la de 100 creepers juntos (un crater enorme, fuego y una nube de hongo). */
    public static void detonate(ServerLevel l, BlockPos at, UUID owner) {
        detonations++;
        l.getChunk(at.getX() >> 4, at.getZ() >> 4);
        Entity src = owner == null ? null : l.getEntity(owner);
        double x = at.getX() + 0.5, y = at.getY() + 0.5, z = at.getZ() + 0.5;
        l.explode(src, x, y, z, 24.0F, true, Level.ExplosionInteraction.TNT);
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI * 2 / 10;
            l.explode(src, x + Math.cos(a) * 16, y, z + Math.sin(a) * 16, 9.0F, true, Level.ExplosionInteraction.TNT);
        }
        // onda: dano y fuego hasta 60 bloques
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(at).inflate(60.0D))) {
            double d = Math.sqrt(e.distanceToSqr(x, y, z));
            if (d > 60) continue;
            float dmg = (float) (80.0D * (1.0D - d / 60.0D));
            e.hurt(l.damageSources().explosion(null, src), dmg);
            e.setSecondsOnFire(8);
            Vec3 push = e.position().subtract(x, y, z).normalize().scale(3.0D * (1.0D - d / 60.0D));
            e.setDeltaMovement(e.getDeltaMovement().add(push.x, 0.8D, push.z));
            e.hurtMarked = true;
        }
        l.sendParticles(ParticleTypes.FLASH, x, y + 2, z, 3, 0, 0, 0, 0);
        for (int i = 0; i < 40; i++)
            l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x + (l.random.nextDouble() - 0.5) * 30, y + l.random.nextDouble() * 10,
                    z + (l.random.nextDouble() - 0.5) * 30, 1, 0, 0, 0, 0);
        // nube de hongo
        for (int k = 0; k < 40; k++) l.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, x, y + k * 1.5, z, 6, 1.5, 0.5, 1.5, 0.02);
        for (int k = 0; k < 60; k++) {
            double a = k * Math.PI * 2 / 60;
            l.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, x + Math.cos(a) * 14, y + 60, z + Math.sin(a) * 14, 4, 3, 2, 3, 0.02);
            l.sendParticles(ParticleTypes.LAVA, x + Math.cos(a) * 8, y + 4, z + Math.sin(a) * 8, 2, 2, 1, 2, 0.2);
        }
        for (ServerPlayer pl : l.players())
            if (pl.blockPosition().distSqr(at) < 800 * 800) {
                pl.playNotifySound(SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4.0F, 0.4F);
                pl.playNotifySound(SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 4.0F, 0.5F);
            }
    }

    // ================================================================== MAXIMIZADOR / MINIMIZADOR

    public static final String SCALE = "SnowsScale";
    public static final float MIN_SCALE = 0.5F, MAX_SCALE = 2.0F;

    public static float scale(Entity e) {
        float s = e.getPersistentData().getFloat(SCALE);
        return s <= 0.0F ? 1.0F : s;
    }

    public static void setScale(Entity e, float s) {
        s = Mth.clamp(s, MIN_SCALE, MAX_SCALE);
        if (Math.abs(s - 1.0F) < 0.005F) e.getPersistentData().remove(SCALE);
        else e.getPersistentData().putFloat(SCALE, s);
        e.refreshDimensions();
        if (!e.level().isClientSide) V4Network.sendScale(e, s);
    }

    /** Mantener apuntando a una criatura: crece (o encoge). Si no apuntas a nada, te pasa a ti. No funciona con otros jugadores. */
    static boolean scaleTick(ServerPlayer p, HumanoidArm side, boolean grow, boolean press) {
        HitResult h = aim(p, 24.0D, 0.0D);
        Entity target = h instanceof EntityHitResult eh ? eh.getEntity() : p;
        if (target instanceof Player && target != p) {
            if (press) p.displayClientMessage(Component.translatable("snowsmc.scale.players").withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (!(target instanceof LivingEntity)) target = p;
        float s = scale(target);
        float n = Mth.clamp(s + (grow ? 0.02F : -0.02F), MIN_SCALE, MAX_SCALE);
        if (n == s) {
            if (p.tickCount % 10 == 0) say(p, "snowsmc.scale.limit", Math.round(s * 100));
            return false;
        }
        setScale(target, n);
        ServerLevel l = p.serverLevel();
        Vector3f c = grow ? new Vector3f(0.3F, 1.0F, 0.3F) : new Vector3f(1.0F, 0.55F, 0.1F);
        Vec3 o = RobotServer.armOrigin(p, side);
        if (target != p) trail(l, o, target.position().add(0, target.getBbHeight() * 0.5, 0), new DustParticleOptions(c, 0.8F), 0.6D);
        else l.sendParticles(new DustParticleOptions(c, 1.0F), p.getX(), p.getY() + 1, p.getZ(), 6, 0.4, 0.8, 0.4, 0);
        if (p.tickCount % 5 == 0) l.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, grow ? 0.6F : 1.8F);
        if (p.tickCount % 5 == 0) say(p, "snowsmc.scale.size", Math.round(n * 100));
        return true;
    }

    @SubscribeEvent
    public static void onSize(EntityEvent.Size event) {
        Entity e = event.getEntity();
        float s = scale(e);
        if (s == 1.0F) return;
        float eye = event.getNewEyeHeight();
        event.setNewSize(event.getNewSize().scale(s), false);
        event.setNewEyeHeight(eye * s);
    }

    @SubscribeEvent
    public static void onTrack(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer sp && scale(event.getTarget()) != 1.0F)
            V4Network.sendScaleTo(sp, event.getTarget(), scale(event.getTarget()));
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (scale(event.getEntity()) != 1.0F) {
            event.getEntity().refreshDimensions();
            if (!event.getLevel().isClientSide && event.getEntity() instanceof ServerPlayer sp) V4Network.sendScaleTo(sp, sp, scale(sp));
        }
    }

    // ================================================================== AMETRALLADOR

    /** Un disparo por tick (cada 0,05 s): mucho dano, sin pausa entre impactos. */
    static void minigun(ServerPlayer p, HumanoidArm side, float mult) {
        ServerLevel l = p.serverLevel();
        HitResult h = aim(p, 64.0D, 0.06D);
        Vec3 o = RobotServer.armOrigin(p, side), hit = h.getLocation();
        if (h instanceof EntityHitResult eh && eh.getEntity() instanceof LivingEntity le) {
            le.invulnerableTime = 0;
            le.hurt(p.damageSources().playerAttack(p), 5.0F * mult);
            le.invulnerableTime = 0;
            l.sendParticles(ParticleTypes.CRIT, hit.x, hit.y, hit.z, 3, 0.1, 0.1, 0.1, 0.1);
        } else if (h instanceof BlockHitResult bh && h.getType() == HitResult.Type.BLOCK) {
            l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, l.getBlockState(bh.getBlockPos())), hit.x, hit.y, hit.z, 3, 0.05, 0.05, 0.05, 0.1);
        }
        if (p.tickCount % 2 == 0) trail(l, o, hit, ParticleTypes.CRIT, 3.0D);
        l.sendParticles(ParticleTypes.SMOKE, o.x, o.y, o.z, 1, 0.02, 0.02, 0.02, 0.01);
        l.playSound(null, o.x, o.y, o.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.35F, 1.9F + p.getRandom().nextFloat() * 0.2F);
        if (p.tickCount % 3 == 0) l.playSound(null, o.x, o.y, o.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.3F, 2.0F);
    }

    // ================================================================== FRANCOTIRADOR

    private static final Map<String, Integer> HOLD = new HashMap<>();
    /** Dano de un disparo: a un jugador sin armadura con la vida llena lo deja a medio corazon. */
    public static final float SNIPER_DAMAGE = 19.0F;

    private static String holdKey(Player p, boolean left) {
        return p.getUUID() + (left ? "L" : "R");
    }

    /** Al soltar el clic: dispara. Si lo has mantenido (apuntando con la mira) va recto; si fue un clic rapido, con algo de desvio. */
    static void sniperRelease(ServerPlayer p, ItemStack torso, HumanoidArm side, ItemStack arm, boolean left, RobotServer.ArmState s) {
        Integer held = HOLD.remove(holdKey(p, left));
        int cd = left ? s.leftCooldown : s.rightCooldown;
        if (cd > 0 || RobotHelper.isBroken(arm)) return;
        if (!hasAmmo(p, arm, 1)) {
            noAmmo(p, RobotArmType.SNIPER);
            return;
        }
        boolean aimed = held != null && held >= 7;
        ServerLevel l = p.serverLevel();
        HitResult h = aim(p, 200.0D, aimed ? 0.0D : 0.05D);
        Vec3 o = RobotServer.armOrigin(p, side), hit = h.getLocation();
        if (h instanceof EntityHitResult eh && eh.getEntity() instanceof LivingEntity le) {
            le.invulnerableTime = 0;
            le.hurt(p.damageSources().playerAttack(p), SNIPER_DAMAGE);
            l.sendParticles(ParticleTypes.DAMAGE_INDICATOR, hit.x, hit.y, hit.z, 8, 0.2, 0.2, 0.2, 0.2);
        } else if (h instanceof BlockHitResult bh && h.getType() == HitResult.Type.BLOCK) {
            l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, l.getBlockState(bh.getBlockPos())), hit.x, hit.y, hit.z, 12, 0.1, 0.1, 0.1, 0.2);
        }
        trail(l, o, hit, ParticleTypes.END_ROD, 1.0D);
        l.sendParticles(ParticleTypes.FLASH, o.x, o.y, o.z, 1, 0, 0, 0, 0);
        l.playSound(null, o.x, o.y, o.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2F, 1.9F);
        l.playSound(null, o.x, o.y, o.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.5F, 0.5F);
        useAmmo(p, arm, 1);
        RobotHelper.wear(arm, 2);
        RobotHelper.setArm(torso, side, arm);
        cooldown(s, left, 80);
    }

    /** Ticks que llevas apuntando (para el cliente de un jugador local no hace falta; el cliente cuenta los suyos). */
    public static int holdTicks(Player p, boolean left) {
        return HOLD.getOrDefault(holdKey(p, left), 0);
    }

    private RobotArmsV6() {}
}
