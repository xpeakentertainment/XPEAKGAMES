package com.xpeak.snowsmc.sky;

import com.xpeak.snowsmc.SnowsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * La dimension del cielo. Se llega subiendo la Sky Stairway y cruzando la Puerta del Cielo; apareces en una plataforma de
 * nubes y la unica forma de volver es bajar por sus escaleras hasta la Puerta de Bajada. Alli arriba no llueve, no hay
 * monstruos y si te caes por las nubes una burbuja te lleva a la nube mas cercana.
 */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID)
public final class SkyRealm {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(SnowsMod.MODID, "sky"));
    public static final TagKey<Structure> VILLAGES = TagKey.create(Registries.STRUCTURE, new ResourceLocation(SnowsMod.MODID, "sky_villages"));
    /** Altura del suelo de la plataforma de llegada (donde pisas). */
    public static final int FLOOR = 122;
    /** Por debajo de esto, si estas cayendo, te recoge una burbuja. */
    public static final int FALL_Y = 98;
    public static final String RETURN = "SnowsSkyReturn", SAFE = "SnowsSkySafe", COOLDOWN = "SnowsGateCD";
    public static int entered, left, rescued;

    public static ServerLevel level(MinecraftServer s) {
        return s.getLevel(LEVEL);
    }

    // ------------------------------------------------------------------ datos: plataformas de llegada construidas

    public static class Data extends SavedData {
        public final List<BlockPos> platforms = new ArrayList<>();

        static Data load(CompoundTag tag) {
            Data d = new Data();
            for (Tag t : tag.getList("Platforms", Tag.TAG_LONG)) d.platforms.add(BlockPos.of(((LongTag) t).getAsLong()));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
            for (BlockPos p : platforms) l.add(LongTag.valueOf(p.asLong()));
            tag.put("Platforms", l);
            return tag;
        }
    }

    public static Data data(ServerLevel l) {
        return l.getDataStorage().computeIfAbsent(Data::load, Data::new, "snowsmc_sky");
    }

    // ------------------------------------------------------------------ ir y volver

    private record Trip(BlockPos gate, boolean back) {}

    private static final java.util.Map<java.util.UUID, Trip> TRIPS = new java.util.HashMap<>();

    /** Apunta que el jugador ha cruzado una puerta (se le lleva en su siguiente tick). */
    public static void queue(ServerPlayer p, BlockPos gate, boolean back) {
        TRIPS.putIfAbsent(p.getUUID(), new Trip(gate.immutable(), back));
    }

    public static boolean gateReady(ServerPlayer p) {
        return p.level().getGameTime() >= p.getPersistentData().getLong(COOLDOWN);
    }

    private static void cooldown(ServerPlayer p) {
        p.getPersistentData().putLong(COOLDOWN, p.level().getGameTime() + 80);
    }

    /** Cruza la Puerta del Cielo: guarda por donde volver y te lleva a la plataforma de llegada. */
    public static void enter(ServerPlayer p, BlockPos gate) {
        ServerLevel sky = level(p.server);
        if (sky == null || p.level().dimension() == LEVEL) return;
        Vec3 back = Vec3.directionFromRotation(0.0F, p.getYRot()).scale(-2.5);
        CompoundTag r = new CompoundTag();
        r.putString("Dim", p.level().dimension().location().toString());
        r.putDouble("X", p.getX() + back.x);
        r.putDouble("Y", p.getY());
        r.putDouble("Z", p.getZ() + back.z);
        r.putFloat("Yaw", p.getYRot() + 180.0F);
        p.getPersistentData().put(RETURN, r);
        BlockPos spawn = arrival(sky, gate.getX(), gate.getZ());
        cooldown(p);
        p.teleportTo(sky, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, -90.0F, 0.0F);
        p.resetFallDistance();
        p.getPersistentData().putLong(SAFE, spawn.asLong());
        sky.playSound(null, spawn, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.2F);
        entered++;
        hintVillage(p, sky, spawn);
    }

    /** Dice hacia donde queda la aldea de nubes mas cercana. */
    private static void hintVillage(ServerPlayer p, ServerLevel sky, BlockPos from) {
        try {
            BlockPos v = sky.findNearestMapStructure(VILLAGES, from, 40, false);
            if (v == null) return;
            int dx = v.getX() - from.getX(), dz = v.getZ() - from.getZ();
            int dist = (int) Math.sqrt(dx * dx + dz * dz);
            String dir = compass(dx, dz);
            p.displayClientMessage(Component.translatable("snowsmc.sky.village_hint", dist, Component.translatable("snowsmc.dir." + dir)), false);
        } catch (Exception e) {
            SnowsMod.LOGGER.warn("No se pudo buscar la aldea del cielo", e);
        }
    }

    public static String compass(int dx, int dz) {
        double a = Math.toDegrees(Math.atan2(dx, -dz));
        String[] n = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};
        return n[Math.floorMod((int) Math.round(a / 45.0), 8)];
    }

    /** Cruza la Puerta de Bajada: vuelves a lo alto de la escalera por la que subiste. */
    public static void leave(ServerPlayer p) {
        MinecraftServer s = p.server;
        CompoundTag r = p.getPersistentData().getCompound(RETURN);
        ServerLevel to = null;
        if (r.contains("Dim")) to = s.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(r.getString("Dim"))));
        cooldown(p);
        left++;
        if (to == null || to.dimension() == LEVEL) {
            to = s.overworld();
            BlockPos sp = to.getSharedSpawnPos();
            p.teleportTo(to, sp.getX() + 0.5, to.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sp.getX(), sp.getZ()), sp.getZ() + 0.5, p.getYRot(), 0.0F);
            return;
        }
        p.teleportTo(to, r.getDouble("X"), r.getDouble("Y"), r.getDouble("Z"), r.getFloat("Yaw"), 0.0F);
        p.resetFallDistance();
        to.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    // ------------------------------------------------------------------ plataforma de llegada

    /** Donde apareces al llegar (usa la plataforma mas cercana o construye una nueva). Publico para las pruebas. */
    public static BlockPos arrival(ServerLevel sky, int x, int z) {
        Data d = data(sky);
        BlockPos best = null;
        double bd = 96 * 96;
        for (BlockPos p : d.platforms) {
            double dd = (p.getX() - x) * (double) (p.getX() - x) + (p.getZ() - z) * (double) (p.getZ() - z);
            if (dd < bd) {
                bd = dd;
                best = p;
            }
        }
        if (best == null) {
            best = new BlockPos(x, FLOOR, z);
            buildPlatform(sky, best);
            d.platforms.add(best);
            d.setDirty();
        }
        return best;
    }

    private static BlockState s(Block b) {
        return b.defaultBlockState();
    }

    private static void put(ServerLevel l, int x, int y, int z, BlockState st) {
        l.setBlock(new BlockPos(x, y, z), st, 2);
    }

    /**
     * Plataforma de nubes con suelo de cuarzo y oro. Por el este salen unas escaleras que bajan hasta un rellano con la
     * Puerta de Bajada (la unica forma de volver). Publico para las pruebas.
     */
    public static void buildPlatform(ServerLevel l, BlockPos c) {
        int cx = c.getX(), cz = c.getZ(), y = c.getY();
        for (int ccx = (cx - 10) >> 4; ccx <= (cx + 26) >> 4; ccx++)
            for (int ccz = (cz - 10) >> 4; ccz <= (cz + 10) >> 4; ccz++) l.getChunk(ccx, ccz);
        BlockState cloud = s(SkyContent.CLOUD.get());
        // aire por encima (por si cae dentro de una isla)
        for (int x = cx - 8; x <= cx + 25; x++)
            for (int z = cz - 8; z <= cz + 8; z++)
                for (int yy = y; yy <= y + 6; yy++) {
                    boolean onDisc = (x - cx) * (x - cx) + (z - cz) * (z - cz) <= 64;
                    boolean onStairs = x > cx + 6 && Math.abs(z - cz) <= 3;
                    if (onDisc || onStairs) put(l, x, yy - (onStairs ? Math.max(0, Math.min(9, x - cx - 7)) : 0), z, s(Blocks.AIR));
                }
        // disco de nubes con el suelo decorado
        for (int x = -7; x <= 7; x++)
            for (int z = -7; z <= 7; z++) {
                int d2 = x * x + z * z;
                if (d2 > 52) continue;
                int depth = d2 < 20 ? 4 : d2 < 38 ? 3 : 2;
                for (int k = 2; k <= depth; k++) put(l, cx + x, y - k, cz + z, cloud);
                BlockState floor = cloud;
                if (Math.abs(x) <= 1 && Math.abs(z) <= 1) floor = x == 0 && z == 0 ? s(Blocks.GOLD_BLOCK) : s(Blocks.SMOOTH_QUARTZ);
                else if (d2 >= 9 && d2 <= 13) floor = s(Blocks.QUARTZ_BRICKS);
                else if (d2 >= 36 && d2 <= 44) floor = s(Blocks.CHISELED_QUARTZ_BLOCK);
                put(l, cx + x, y - 1, cz + z, floor);
            }
        // farolas en el borde
        for (int[] o : new int[][]{{-5, -5}, {-5, 5}, {5, -5}, {5, 5}}) {
            put(l, cx + o[0], y, cz + o[1], s(Blocks.QUARTZ_PILLAR));
            put(l, cx + o[0], y + 1, cz + o[1], s(Blocks.QUARTZ_PILLAR));
            put(l, cx + o[0], y + 2, cz + o[1], s(Blocks.GOLD_BLOCK));
            put(l, cx + o[0], y + 3, cz + o[1], s(Blocks.LANTERN));
        }
        for (int[] o : new int[][]{{-3, 0}, {0, -3}, {0, 3}}) put(l, cx + o[0], y, cz + o[1], s(SkyContent.SKY_FLOWER.get()));
        // escaleras de bajada hacia el este: 9 escalones, de x+7 a x+15
        BlockState stair = s(Blocks.QUARTZ_STAIRS).setValue(StairBlock.FACING, Direction.WEST);
        BlockState rail = s(Blocks.SMOOTH_QUARTZ_SLAB).setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int i = 0; i <= 8; i++) {
            int x = cx + 7 + i, sy = y - 1 - i;
            for (int z = -1; z <= 1; z++) {
                put(l, x, sy, cz + z, stair);
                put(l, x, sy - 1, cz + z, cloud);
            }
            put(l, x, sy, cz - 2, s(Blocks.QUARTZ_BRICKS));
            put(l, x, sy + 1, cz - 2, rail);
            put(l, x, sy, cz + 2, s(Blocks.QUARTZ_BRICKS));
            put(l, x, sy + 1, cz + 2, rail);
        }
        // rellano de abajo con la Puerta de Bajada
        int ly = y - 10; // bloques del suelo del rellano (pisas en ly + 1)
        for (int x = cx + 16; x <= cx + 22; x++)
            for (int z = cz - 3; z <= cz + 3; z++) {
                put(l, x, ly, cz + (z - cz), (x + z) % 2 == 0 ? s(Blocks.SMOOTH_QUARTZ) : s(Blocks.QUARTZ_BRICKS));
                put(l, x, ly - 1, z, cloud);
                if ((x - cx - 19) * (x - cx - 19) + (z - cz) * (z - cz) < 10) put(l, x, ly - 2, z, cloud);
            }
        int gx = cx + 21;
        for (int z = -2; z <= 2; z++)
            for (int k = 1; k <= 6; k++) {
                boolean frame = Math.abs(z) == 2 || k == 6;
                put(l, gx, ly + k, cz + z, frame ? (k == 6 && z == 0 ? s(Blocks.CHISELED_QUARTZ_BLOCK) : s(Blocks.GOLD_BLOCK))
                        : k <= 4 ? s(SkyContent.RETURN_GATE.get()) : s(Blocks.QUARTZ_BRICKS));
            }
        put(l, cx + 17, ly + 1, cz - 3, s(Blocks.LANTERN));
        put(l, cx + 17, ly + 1, cz + 3, s(Blocks.LANTERN));
        // nubecitas alrededor del rellano
        for (int i = 0; i < 6; i++) {
            int px = cx + 15 + (i * 7) % 9, pz = cz + (i % 2 == 0 ? -6 : 6), py = ly - 1 + (i % 3);
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -1; dz <= 1; dz++)
                    if (dx * dx + dz * dz * 3 <= 5 && l.getBlockState(new BlockPos(px + dx, py, pz + dz)).isAir()) put(l, px + dx, py, pz + dz, cloud);
        }
    }

    // ------------------------------------------------------------------ caer por las nubes: la burbuja

    /** Nube mas cercana donde poder estar de pie (busca en espiral). */
    public static BlockPos nearestCloud(ServerLevel l, BlockPos from) {
        for (int r = 0; r <= 64; r += 2) {
            BlockPos best = null;
            double bd = Double.MAX_VALUE;
            for (int dx = -r; dx <= r; dx += 2)
                for (int dz = -r; dz <= r; dz += 2) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int x = from.getX() + dx, z = from.getZ() + dz;
                    if (!l.hasChunk(x >> 4, z >> 4)) continue;
                    int top = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    if (top <= FALL_Y + 4 || top > 250) continue;
                    BlockState below = l.getBlockState(new BlockPos(x, top - 1, z));
                    if (!below.getFluidState().isEmpty() || below.isAir()) continue;
                    double d = dx * dx + dz * dz;
                    if (d < bd) {
                        bd = d;
                        best = new BlockPos(x, top, z);
                    }
                }
            if (best != null) return best;
        }
        return null;
    }

    /** Mete al jugador en una burbuja que le lleva a la nube mas cercana. Publico para las pruebas. */
    public static SkyBubble rescue(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        BlockPos target = nearestCloud(l, p.blockPosition());
        if (target == null && p.getPersistentData().contains(SAFE)) target = BlockPos.of(p.getPersistentData().getLong(SAFE));
        if (target == null) target = arrival(l, p.getBlockX(), p.getBlockZ());
        SkyBubble b = SkyContent.BUBBLE.get().create(l);
        if (b == null) return null;
        b.moveTo(p.getX(), p.getY() - 0.3, p.getZ(), p.getYRot(), 0.0F);
        b.setTarget(Vec3.atBottomCenterOf(target).add(0, 0.2, 0));
        l.addFreshEntity(b);
        p.startRiding(b, true);
        p.resetFallDistance();
        p.setDeltaMovement(Vec3.ZERO);
        l.playSound(null, p.blockPosition(), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.PLAYERS, 1.5F, 1.0F);
        p.displayClientMessage(Component.translatable("snowsmc.sky.bubble"), true);
        rescued++;
        return b;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p instanceof FakePlayer) return;
        Trip trip = TRIPS.remove(p.getUUID());
        if (trip != null && p.isAlive() && gateReady(p)) {
            if (trip.back()) leave(p);
            else enter(p, trip.gate());
            return;
        }
        // nada de dano por caida justo despues de cruzar una puerta
        if (p.level().getGameTime() < p.getPersistentData().getLong(COOLDOWN)) p.resetFallDistance();
        if (p.level().dimension() != LEVEL || p.isSpectator()) return;
        if (p.onGround() && p.getY() > FALL_Y + 4 && p.tickCount % 10 == 0 && !p.isPassenger())
            p.getPersistentData().putLong(SAFE, p.blockPosition().asLong());
        if (!p.isPassenger() && !p.getAbilities().flying && p.getY() < FALL_Y && p.getDeltaMovement().y < -0.25) rescue(p);
    }

    /** Mientras la burbuja te lleva no te puedes bajar. */
    @SubscribeEvent
    public static void onMount(EntityMountEvent event) {
        if (event.getLevel().isClientSide || !event.isDismounting()) return;
        if (event.getEntityBeingMounted() instanceof SkyBubble b && !b.released && b.isAlive()) event.setCanceled(true);
    }

    /** Botas de nube: sin dano por caida. */
    @SubscribeEvent
    public static void onFall(net.minecraftforge.event.entity.living.LivingFallEvent event) {
        if (event.getEntity().getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).is(SkyContent.CLOUD_BOOTS.get())) {
            event.setDistance(0.0F);
            event.setDamageMultiplier(0.0F);
        }
    }

    /** En el cielo no se pueden abrir portales al Nether: solo se vuelve por las escaleras. */
    @SubscribeEvent
    public static void onPortal(BlockEvent.PortalSpawnEvent event) {
        if (event.getLevel() instanceof Level l && l.dimension() == LEVEL) event.setCanceled(true);
    }

    /** Bloques que se usan para encontrar donde poner las estructuras del cielo (altura de las islas). */
    public static int clamp(int y) {
        return Mth.clamp(y, 100, 140);
    }

    private SkyRealm() {}
}
