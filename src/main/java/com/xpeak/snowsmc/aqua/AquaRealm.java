package com.xpeak.snowsmc.aqua;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.sky.SkyRealm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ir y volver de Aquaria. Al tocar el portal del Santuario Hundido apareces en una gruta seca junto a la zona mas cercana
 * (con un portal de vuelta en el suelo); al tocar ese portal vuelves al santuario por el que entraste.
 */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID)
public final class AquaRealm {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(SnowsMod.MODID, "aquaria"));
    public static final String RETURN = "SnowsAquaReturn", COOLDOWN = "SnowsAquaCD";
    public static int entered, left;

    public static ServerLevel level(MinecraftServer s) {
        return s.getLevel(LEVEL);
    }

    // ------------------------------------------------------------------ grutas de llegada ya construidas

    public static class Data extends SavedData {
        /** Por cada zona (centro), su gruta (sitio donde apareces). */
        public final Map<Long, BlockPos> grottos = new HashMap<>();

        static Data load(CompoundTag tag) {
            Data d = new Data();
            ListTag l = tag.getList("Grottos", Tag.TAG_COMPOUND);
            for (int i = 0; i < l.size(); i++) {
                CompoundTag t = l.getCompound(i);
                d.grottos.put(t.getLong("Zone"), BlockPos.of(t.getLong("At")));
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag l = new ListTag();
            for (Map.Entry<Long, BlockPos> e : grottos.entrySet()) {
                CompoundTag t = new CompoundTag();
                t.putLong("Zone", e.getKey());
                t.putLong("At", e.getValue().asLong());
                l.add(t);
            }
            tag.put("Grottos", l);
            return tag;
        }
    }

    public static Data data(ServerLevel l) {
        return l.getDataStorage().computeIfAbsent(Data::load, Data::new, "snowsmc_aquaria");
    }

    // ------------------------------------------------------------------ viajes (se hacen en el tick del jugador)

    private record Trip(BlockPos portal, boolean back) {}

    private static final Map<UUID, Trip> TRIPS = new HashMap<>();

    public static void queue(ServerPlayer p, BlockPos portal, boolean back) {
        TRIPS.putIfAbsent(p.getUUID(), new Trip(portal.immutable(), back));
    }

    public static boolean ready(ServerPlayer p) {
        return p.level().getGameTime() >= p.getPersistentData().getLong(COOLDOWN);
    }

    private static void cooldown(ServerPlayer p) {
        p.getPersistentData().putLong(COOLDOWN, p.level().getGameTime() + 100);
    }

    /** Centro del portal 3x3 que contiene este bloque de portal. */
    private static BlockPos portalCenter(Level l, BlockPos any) {
        Block b = l.getBlockState(any).getBlock();
        int minX = any.getX(), minZ = any.getZ();
        while (l.getBlockState(new BlockPos(minX - 1, any.getY(), any.getZ())).is(b) && any.getX() - minX < 3) minX--;
        while (l.getBlockState(new BlockPos(any.getX(), any.getY(), minZ - 1)).is(b) && any.getZ() - minZ < 3) minZ--;
        return new BlockPos(minX + 1, any.getY(), minZ + 1);
    }

    /** Entra en Aquaria: guarda el santuario por el que vuelves y te deja en la gruta de la zona mas cercana. */
    public static void enter(ServerPlayer p, BlockPos portal) {
        ServerLevel aq = level(p.server);
        if (aq == null || p.level().dimension() == LEVEL) return;
        BlockPos c = portalCenter(p.level(), portal);
        CompoundTag r = new CompoundTag();
        r.putString("Dim", p.level().dimension().location().toString());
        r.putDouble("X", c.getX() + 0.5D);
        r.putDouble("Y", c.getY() + 6.1D); // arriba del pozo (en la boca, a la altura del fondo del mar)
        r.putDouble("Z", c.getZ() + 0.5D);
        r.putFloat("Yaw", p.getYRot());
        p.getPersistentData().put(RETURN, r);
        BlockPos at = arrival(aq, c.getX(), c.getZ());
        cooldown(p);
        p.teleportTo(aq, at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, p.getYRot(), 0.0F);
        p.resetFallDistance();
        p.setAirSupply(p.getMaxAirSupply());
        aq.playSound(null, at, SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.0F);
        p.displayClientMessage(Component.translatable("snowsmc.aqua.arrived").withStyle(net.minecraft.ChatFormatting.AQUA), false);
        entered++;
    }

    /** Vuelve al santuario por el que entraste (o al spawn si no se sabe). */
    public static void leave(ServerPlayer p) {
        MinecraftServer s = p.server;
        CompoundTag r = p.getPersistentData().getCompound(RETURN);
        ServerLevel to = null;
        if (r.contains("Dim")) to = s.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(r.getString("Dim"))));
        cooldown(p);
        p.getPersistentData().putLong(COOLDOWN, p.level().getGameTime() + 200); // tiempo para nadar hacia arriba
        left++;
        if (to == null || to.dimension() == LEVEL) {
            to = s.overworld();
            BlockPos sp = to.getSharedSpawnPos();
            p.teleportTo(to, sp.getX() + 0.5, to.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sp.getX(), sp.getZ()), sp.getZ() + 0.5,
                    p.getYRot(), 0.0F);
            return;
        }
        p.teleportTo(to, r.getDouble("X"), r.getDouble("Y"), r.getDouble("Z"), r.getFloat("Yaw"), 0.0F);
        p.resetFallDistance();
        p.setAirSupply(p.getMaxAirSupply());
        // un momento de respiracion para subir por el pozo
        p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 400, 0, false, true));
        to.playSound(null, p.blockPosition(), SoundEvents.CONDUIT_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    // ------------------------------------------------------------------ gruta de llegada

    /** Donde apareces al llegar a Aquaria (la gruta de la zona mas cercana; si no existe se construye). Publico para las pruebas. */
    public static BlockPos arrival(ServerLevel aq, int x, int z) {
        long seed = aq.getSeed();
        BlockPos zone = AquaGeometry.nearestZone(seed, x, z);
        Data d = data(aq);
        BlockPos at = d.grottos.get(zone.asLong());
        if (at == null) {
            at = buildGrotto(aq, zone);
            d.grottos.put(zone.asLong(), at);
            d.setDirty();
        }
        return at;
    }

    /**
     * Gruta seca junto a la cueva de una zona, hacia el lado donde no salen tuneles: sala de 9x9 de prismarina con el portal de
     * vuelta (3x3) en el centro del suelo, un cofre con algas de aire y una salida (con membrana de burbuja) a un tunel corto
     * que llega a la cueva. Devuelve donde aparece el jugador.
     */
    public static BlockPos buildGrotto(ServerLevel l, BlockPos zone) {
        long seed = l.getSeed();
        int cx = AquaGeometry.cellOf(zone.getX()), cz = AquaGeometry.cellOf(zone.getZ());
        // direccion con mas hueco entre los tuneles
        List<Double> angles = new ArrayList<>();
        for (BlockPos n : AquaGeometry.linkedNeighbours(seed, cx, cz))
            angles.add(Math.atan2(n.getZ() - zone.getZ(), n.getX() - zone.getX()));
        angles.sort(Double::compare);
        double bestA = 0, bestGap = -1;
        for (int i = 0; i < angles.size(); i++) {
            double a = angles.get(i), b = i + 1 < angles.size() ? angles.get(i + 1) : angles.get(0) + Math.PI * 2;
            if (b - a > bestGap) {
                bestGap = b - a;
                bestA = (a + b) / 2;
            }
        }
        double R = AquaGeometry.caveRadius(zone, bestA);
        int gx = zone.getX() + (int) Math.round(Math.cos(bestA) * (R + 14)), gz = zone.getZ() + (int) Math.round(Math.sin(bestA) * (R + 14));
        int gy = AquaGeometry.FLOOR + 1;
        // cargar (y generar) la zona de la obra
        for (int x = (gx - 24) >> 4; x <= (gx + 24) >> 4; x++)
            for (int z = (gz - 24) >> 4; z <= (gz + 24) >> 4; z++) l.getChunk(x, z);
        for (int x = Math.min(gx, zone.getX()) >> 4; x <= Math.max(gx, zone.getX()) >> 4; x++)
            for (int z = Math.min(gz, zone.getZ()) >> 4; z <= Math.max(gz, zone.getZ()) >> 4; z++) l.getChunk(x, z);
        BlockState bricks = Blocks.PRISMARINE_BRICKS.defaultBlockState(), dark = Blocks.DARK_PRISMARINE.defaultBlockState();
        BlockState lamp = Blocks.SEA_LANTERN.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        // caja de 11x11x7 (paredes) con 9x9x5 de aire dentro
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++)
                for (int y = -1; y <= 5; y++) {
                    boolean wall = Math.abs(x) == 5 || Math.abs(z) == 5 || y == -1 || y == 5;
                    BlockState s = !wall ? air : (y == -1 ? ((x + z & 1) == 0 ? dark : bricks)
                            : (Math.abs(x) == 5 && Math.abs(z) == 5 ? dark : y == 5 && Math.abs(x) == 3 && Math.abs(z) == 3 ? lamp : bricks));
                    put(l, gx + x, gy + y, gz + z, s);
                }
        // portal de vuelta en el centro del suelo (3x3) con un marco oscuro
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++)
                put(l, gx + x, gy - 1, gz + z, Math.abs(x) <= 1 && Math.abs(z) <= 1 ? AquaContent.AQUA_RETURN_PORTAL.get().defaultBlockState() : dark);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) put(l, gx + x, gy - 2, gz + z, dark);
        // farolillos en las esquinas
        for (int[] c : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) {
            put(l, gx + c[0], gy, gz + c[1], Blocks.PRISMARINE_WALL.defaultBlockState());
            put(l, gx + c[0], gy + 1, gz + c[1], lamp);
        }
        // salida hacia la cueva: hueco de 3x3 cerrado con membrana y tunel corto de agua hasta la cueva
        double ux = zone.getX() - gx, uz = zone.getZ() - gz;
        Direction out = Math.abs(ux) > Math.abs(uz) ? (ux > 0 ? Direction.EAST : Direction.WEST) : (uz > 0 ? Direction.SOUTH : Direction.NORTH);
        BlockState membrane = AquaContent.BUBBLE_MEMBRANE.get().defaultBlockState();
        for (int a = -1; a <= 1; a++)
            for (int y = 0; y <= 2; y++) {
                BlockPos p = new BlockPos(gx, gy + y, gz).relative(out, 5).relative(out.getClockWise(), a);
                l.setBlock(p, membrane, 2);
            }
        BlockPos door = new BlockPos(gx, gy + 1, gz).relative(out, 6);
        double len = Math.sqrt(AquaGeometry.sq(zone.getX() - door.getX()) + AquaGeometry.sq(zone.getZ() - door.getZ()));
        BlockState water = Blocks.WATER.defaultBlockState();
        for (double t = 0; t <= len; t += 0.5) {
            double f = t / len;
            int x = (int) Math.round(door.getX() + (zone.getX() - door.getX()) * f), z = (int) Math.round(door.getZ() + (zone.getZ() - door.getZ()) * f);
            if (AquaGeometry.caveTop(zone, x, z) != Integer.MIN_VALUE && t > 3) break;
            for (int ax = -1; ax <= 1; ax++)
                for (int az = -1; az <= 1; az++)
                    for (int y = -1; y <= 1; y++) {
                        BlockPos p = new BlockPos(x + ax, door.getY() + y, z + az);
                        if (Math.abs(p.getX() - gx) <= 5 && Math.abs(p.getZ() - gz) <= 5) continue; // no romper la gruta
                        l.setBlock(p, water, 2);
                    }
        }
        // cofre de bienvenida con algas de aire y un casco burbuja
        BlockPos chest = new BlockPos(gx, gy, gz).relative(out.getOpposite(), 4);
        l.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, out), 2);
        if (l.getBlockEntity(chest) instanceof ChestBlockEntity cbe) {
            cbe.setItem(0, new ItemStack(AquaContent.AIR_KELP.get(), 8));
            cbe.setItem(1, new ItemStack(AquaContent.BUBBLE_HELMET.get()));
            cbe.setItem(2, new ItemStack(net.minecraft.world.item.Items.COOKED_COD, 6));
        }
        // apareces junto a la pared contraria a la salida, sin pisar el portal
        BlockPos spawn = new BlockPos(gx, gy, gz).relative(out.getOpposite(), 3).relative(out.getClockWise(), 2);
        SnowsMod.LOGGER.info("Aquaria: gruta de llegada en {} para la zona {}", spawn, zone);
        return spawn;
    }

    private static void put(ServerLevel l, int x, int y, int z, BlockState s) {
        l.setBlock(new BlockPos(x, y, z), s, 2);
    }

    // ------------------------------------------------------------------ eventos

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p instanceof FakePlayer) return;
        Trip trip = TRIPS.remove(p.getUUID());
        if (trip != null && p.isAlive() && ready(p) && SkyRealm.gateReady(p)) {
            if (trip.back()) leave(p);
            else enter(p, trip.portal());
            return;
        }
        if (p.level().getGameTime() < p.getPersistentData().getLong(COOLDOWN)) p.resetFallDistance();
        // casco burbuja: bajo el agua respiras y ves
        if (p.tickCount % 20 == 0 && p.isEyeInFluid(net.minecraft.tags.FluidTags.WATER)
                && p.getItemBySlot(EquipmentSlot.HEAD).is(AquaContent.BUBBLE_HELMET.get())) {
            p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false, true));
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, true));
            if (p.tickCount % 400 == 0) p.getItemBySlot(EquipmentSlot.HEAD).hurtAndBreak(1, p, pl -> pl.broadcastBreakEvent(EquipmentSlot.HEAD));
        }
    }

    private AquaRealm() {}
}
