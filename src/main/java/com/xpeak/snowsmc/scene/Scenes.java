package com.xpeak.snowsmc.scene;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.network.ModNetwork;
import com.xpeak.snowsmc.story.OuterEnd;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Escenas: la primera vez que un jugador entra en el Nether, una fortaleza del Nether, el End, The Outer End, una Ciudad
 * Antigua o una Camara de Pruebas, el servidor le manda ver su escena (una camara de cine con textos). Mientras la ve no
 * recibe dano. Lo ya visto se guarda en el jugador y no se repite.
 */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID)
public final class Scenes {
    public static final String TAG = "SnowsScenes";
    public static final ResourceKey<Structure> TRIAL_CHAMBER = ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(SnowsMod.MODID, "trial_chamber"));
    public static final ResourceKey<Structure> KEEPER_VAULT = ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(SnowsMod.MODID, "keeper_vault"));
    public static final ResourceKey<Structure> SKY_STAIRWAY = ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(SnowsMod.MODID, "sky_stairway"));
    @SuppressWarnings("unchecked")
    private static final ResourceKey<Structure>[] VILLAGES = new ResourceKey[]{BuiltinStructures.VILLAGE_PLAINS, BuiltinStructures.VILLAGE_DESERT,
            BuiltinStructures.VILLAGE_SAVANNA, BuiltinStructures.VILLAGE_SNOWY, BuiltinStructures.VILLAGE_TAIGA,
            ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(SnowsMod.MODID, "swamp_village"))};
    /** Tiempo maximo protegido (por si el cliente no avisa de que ha terminado). */
    public static final int PROTECT_TICKS = 20 * 22;
    /** En la prueba del cliente las escenas se encienden solo cuando toca probarlas. */
    public static volatile boolean testEnabled = !Boolean.getBoolean("snowsmc.clienttest");
    /** Escenas de la version 4 (en la prueba del cliente se encienden solo cuando toca probarlas). */
    public static volatile boolean v4Enabled = !Boolean.getBoolean("snowsmc.clienttest");

    private record Pending(SceneId scene, int delay, double fx, double fy, double fz) {}

    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final Map<UUID, Long> WATCHING = new HashMap<>();

    public static boolean seen(ServerPlayer p, SceneId s) {
        return p.getPersistentData().getCompound(TAG).getBoolean(s.id);
    }

    public static void markSeen(ServerPlayer p, SceneId s) {
        CompoundTag t = p.getPersistentData().getCompound(TAG);
        t.putBoolean(s.id, true);
        p.getPersistentData().put(TAG, t);
    }

    public static void reset(ServerPlayer p) {
        p.getPersistentData().remove(TAG);
        PENDING.remove(p.getUUID());
        WATCHING.remove(p.getUUID());
    }

    public static boolean isWatching(ServerPlayer p) {
        Long until = WATCHING.get(p.getUUID());
        return until != null && p.level().getGameTime() < until;
    }

    /** Pide una escena (si no la ha visto ya). Devuelve true si queda pendiente. */
    public static boolean request(ServerPlayer p, SceneId s, int delay, double fx, double fy, double fz) {
        if (!testEnabled || seen(p, s) || PENDING.containsKey(p.getUUID())) return false;
        PENDING.put(p.getUUID(), new Pending(s, delay, fx, fy, fz));
        return true;
    }

    @Nullable
    public static SceneId pending(ServerPlayer p) {
        Pending pe = PENDING.get(p.getUUID());
        return pe == null ? null : pe.scene;
    }

    /** El cliente ha terminado (o saltado) la escena. */
    public static void done(ServerPlayer p) {
        WATCHING.remove(p.getUUID());
    }

    // ------------------------------------------------------------------ deteccion

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer) return;
        onArrive(p, event.getTo());
    }

    /** Llegada a una dimension (publico para las pruebas). */
    public static void onArrive(ServerPlayer p, ResourceKey<Level> to) {
        if (to == Level.NETHER) request(p, SceneId.NETHER, 50, p.getX(), p.getEyeY(), p.getZ());
        else if (to == Level.END) request(p, SceneId.END, 50, 0.5, 70, 0.5);
        else if (to == OuterEnd.LEVEL) request(p, SceneId.OUTER_END, 30, 0.5, OuterEnd.Y + 10, 0.5);
        else if (to == com.xpeak.snowsmc.sky.SkyRealm.LEVEL && v4Enabled) request(p, SceneId.SKY_REALM, 30, p.getX(), p.getEyeY() + 2, p.getZ());
        else if (to == com.xpeak.snowsmc.aqua.AquaRealm.LEVEL && v4Enabled) request(p, SceneId.AQUARIA, 30, p.getX(), p.getEyeY(), p.getZ());
    }

    /** Si la posicion esta dentro de una pieza de alguna estructura con escena, cual es. */
    @Nullable
    public static SceneId structureAt(ServerLevel level, BlockPos pos) {
        var reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        if (level.dimension() == Level.OVERWORLD) {
            if (inside(level, pos, reg.get(BuiltinStructures.ANCIENT_CITY))) return SceneId.ANCIENT_CITY;
            if (inside(level, pos, reg.get(TRIAL_CHAMBER))) return SceneId.TRIAL_CHAMBER;
            if (v4Enabled && inside(level, pos, reg.get(SKY_STAIRWAY))) return SceneId.SKY_STAIRWAY;
            if (v4Enabled && inside(level, pos, reg.get(KEEPER_VAULT))) return SceneId.KEEPER_VAULT;
            if (v4Enabled) for (ResourceKey<Structure> v : VILLAGES) if (inside(level, pos, reg.get(v))) return SceneId.VILLAGE;
        } else if (level.dimension() == Level.NETHER) {
            if (inside(level, pos, reg.get(BuiltinStructures.FORTRESS))) return SceneId.NETHER_FORTRESS;
        }
        return null;
    }

    private static boolean inside(ServerLevel level, BlockPos pos, @Nullable Structure s) {
        if (s == null) return false;
        StructureStart start = level.structureManager().getStructureWithPieceAt(pos, s);
        return start != null && start.isValid();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p instanceof FakePlayer) return;
        Pending pe = PENDING.get(p.getUUID());
        if (pe != null) {
            if (pe.delay > 0) PENDING.put(p.getUUID(), new Pending(pe.scene, pe.delay - 1, pe.fx, pe.fy, pe.fz));
            else {
                PENDING.remove(p.getUUID());
                play(p, pe.scene, pe.fx, pe.fy, pe.fz);
            }
            return;
        }
        if (!testEnabled || p.tickCount % 20 != 7 || p.isSpectator()) return;
        SceneId s = structureAt(p.serverLevel(), p.blockPosition());
        if (s != null && !seen(p, s)) {
            request(p, s, 10, p.getX(), p.getEyeY(), p.getZ());
            return;
        }
        gameplay(p);
    }

    /** Escenas del juego: la primera noche, el primer jefe que ves (los diamantes van al picar la mena). */
    public static void gameplay(ServerPlayer p) {
        if (!v4Enabled) return;
        ServerLevel l = p.serverLevel();
        if (!seen(p, SceneId.FIRST_NIGHT) && l.dimension() == Level.OVERWORLD && !l.isDay() && l.canSeeSky(p.blockPosition().above())
                && p.tickCount > 200) {
            request(p, SceneId.FIRST_NIGHT, 10, p.getX(), p.getEyeY() + 1, p.getZ());
            return;
        }
        if (!seen(p, SceneId.FIRST_BOSS) && l.dimension() != OuterEnd.LEVEL) {
            var bosses = l.getEntitiesOfClass(com.xpeak.snowsmc.boss.SnowBoss.class, p.getBoundingBox().inflate(24.0), b -> b.isAlive() && p.hasLineOfSight(b));
            if (!bosses.isEmpty()) {
                var b = bosses.get(0);
                request(p, SceneId.FIRST_BOSS, 5, b.getX(), b.getEyeY(), b.getZ());
            }
        }
    }

    @SubscribeEvent
    public static void onBreak(net.minecraftforge.event.level.BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer p && !(p instanceof FakePlayer)) brokeBlock(p, event.getState(), event.getPos());
    }

    /** Ha picado un bloque: si son sus primeros diamantes, escena (publico para las pruebas). */
    public static void brokeBlock(ServerPlayer p, net.minecraft.world.level.block.state.BlockState st, BlockPos pos) {
        if (!v4Enabled) return;
        if (st.is(net.minecraft.world.level.block.Blocks.DIAMOND_ORE) || st.is(net.minecraft.world.level.block.Blocks.DEEPSLATE_DIAMOND_ORE))
            request(p, SceneId.DIAMONDS, 15, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    /** Envia la escena al jugador y le protege mientras la ve. */
    public static void play(ServerPlayer p, SceneId s, double fx, double fy, double fz) {
        if (seen(p, s)) return;
        markSeen(p, s);
        WATCHING.put(p.getUUID(), p.level().getGameTime() + PROTECT_TICKS);
        ModNetwork.sendScene(p, s.ordinal(), fx, fy, fz);
        SnowsMod.LOGGER.info("Escena {} para {}", s.id, p.getGameProfile().getName());
    }

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && isWatching(p)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING.remove(event.getEntity().getUUID());
        WATCHING.remove(event.getEntity().getUUID());
    }

    private Scenes() {}
}
