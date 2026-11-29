package com.xpeak.snowsmc.jetpack;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.robot.RobotHelper;
import com.xpeak.snowsmc.robot.RobotTorsoItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Jetpack del torso robot. El cliente empuja hacia arriba mientras mantienes el salto en el aire y avisa al servidor, que
 * gasta el combustible (dura 5 minutos de vuelo), quita el dano de caida y echa fuego por las toberas.
 */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID)
public final class Jetpack {
    public static final String TAG = "Jetpack", FUEL = "JetFuel";
    /** Combustible en ticks de vuelo: 6000 = 5 minutos. Cada bidon de combustible da 1500 (75 s). */
    public static final int MAX_FUEL = 6000, FUEL_PER_ITEM = 1500;
    /** Empuje del jetpack por tick y velocidad maxima de subida (los usa el cliente). */
    public static final double THRUST = 0.11, MAX_UP = 0.55;
    private static final String GRANT = "SnowsJetGrant";
    private static final Map<UUID, Long> THRUSTING = new HashMap<>();
    private static final Map<UUID, Integer> SPENT = new HashMap<>();
    private static final Map<UUID, Integer> GRANTED = new HashMap<>();
    public static int thrustTicks;

    // ------------------------------------------------------------------ datos del torso

    public static boolean hasJetpack(ItemStack torso) {
        return torso.getItem() instanceof RobotTorsoItem && torso.hasTag() && torso.getTag().getBoolean(TAG);
    }

    public static int fuel(ItemStack torso) {
        return hasJetpack(torso) ? torso.getTag().getInt(FUEL) : 0;
    }

    public static void setFuel(ItemStack torso, int fuel) {
        torso.getOrCreateTag().putInt(FUEL, Math.max(0, Math.min(MAX_FUEL, fuel)));
    }

    /** Torso con el jetpack montado y el deposito lleno. */
    public static ItemStack fuse(ItemStack torso) {
        ItemStack out = torso.copy();
        out.setCount(1);
        CompoundTag t = out.getOrCreateTag();
        t.putBoolean(TAG, true);
        t.putInt(FUEL, MAX_FUEL);
        return out;
    }

    // ------------------------------------------------------------------ vuelo

    public static void setThrusting(ServerPlayer p, boolean on) {
        if (on) THRUSTING.put(p.getUUID(), p.level().getGameTime());
        else {
            THRUSTING.remove(p.getUUID());
            flush(p);
        }
    }

    public static boolean isThrusting(ServerPlayer p) {
        Long t = THRUSTING.get(p.getUUID());
        return t != null && p.level().getGameTime() - t < 30;
    }

    /** Combustible que le queda contando lo gastado y aun no apuntado en el torso. */
    public static int fuelLeft(ServerPlayer p) {
        return fuel(RobotHelper.getTorso(p)) - SPENT.getOrDefault(p.getUUID(), 0);
    }

    /** Un tick de vuelo: gasta combustible, quita la caida y echa fuego. Devuelve false si no puede volar. Publico para las pruebas. */
    public static boolean thrustTick(ServerPlayer p) {
        ItemStack torso = RobotHelper.getTorso(p);
        if (!hasJetpack(torso) || RobotHelper.isBroken(torso)) return false;
        UUID id = p.getUUID();
        int spent = SPENT.getOrDefault(id, 0);
        if (fuel(torso) - spent <= 0) return false;
        if (!p.getAbilities().instabuild) spent++;
        SPENT.put(id, spent);
        if (spent >= 10) flush(p);
        p.resetFallDistance();
        thrustTicks++;
        allowFlight(p);
        // fuego y humo por las dos toberas de la espalda
        Vec3 look = Vec3.directionFromRotation(0.0F, p.yBodyRot);
        Vec3 side = new Vec3(-look.z, 0.0, look.x);
        Vec3 base = p.position().add(0.0, 0.55, 0.0).subtract(look.scale(0.38));
        for (int s = -1; s <= 1; s += 2) {
            Vec3 n = base.add(side.scale(0.16 * s));
            p.serverLevel().sendParticles(ParticleTypes.FLAME, n.x, n.y, n.z, 2, 0.03, 0.05, 0.03, 0.01);
            if (p.tickCount % 2 == 0) p.serverLevel().sendParticles(ParticleTypes.SMOKE, n.x, n.y - 0.2, n.z, 1, 0.05, 0.05, 0.05, 0.02);
        }
        if (p.tickCount % 6 == 0)
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.22F, 1.7F + p.getRandom().nextFloat() * 0.2F);
        return true;
    }

    /** Apunta en el torso el combustible gastado. */
    public static void flush(ServerPlayer p) {
        Integer spent = SPENT.remove(p.getUUID());
        if (spent == null || spent <= 0) return;
        ItemStack torso = RobotHelper.getTorso(p);
        if (hasJetpack(torso)) setFuel(torso, fuel(torso) - spent);
    }

    /**
     * Mientras vuelas, el servidor cree que puedes volar (solo en el servidor; tu cliente no lo sabe) para que no te eche
     * por "volar sin permiso". Se quita en cuanto dejas de usar el jetpack.
     */
    private static void allowFlight(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator()) return;
        if (!p.getAbilities().mayfly) {
            p.getAbilities().mayfly = true;
            p.getPersistentData().putBoolean(GRANT, true);
        }
        GRANTED.put(p.getUUID(), 0);
    }

    private static void revokeFlight(ServerPlayer p) {
        GRANTED.remove(p.getUUID());
        if (p.getPersistentData().getBoolean(GRANT)) {
            p.getPersistentData().remove(GRANT);
            if (!p.isCreative() && !p.isSpectator()) {
                p.getAbilities().mayfly = false;
                p.getAbilities().flying = false;
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p instanceof FakePlayer) return;
        UUID id = p.getUUID();
        if (isThrusting(p)) {
            if (!thrustTick(p)) setThrusting(p, false);
        } else if (SPENT.containsKey(id)) flush(p);
        Integer g = GRANTED.get(id);
        if (g != null && !isThrusting(p)) {
            if (g + 1 > 10 || p.onGround()) revokeFlight(p);
            else GRANTED.put(id, g + 1);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && p.getPersistentData().getBoolean(GRANT)) {
            revokeFlight(p);
            p.onUpdateAbilities();
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            flush(p);
            THRUSTING.remove(p.getUUID());
            revokeFlight(p);
        }
    }

    private Jetpack() {}
}
