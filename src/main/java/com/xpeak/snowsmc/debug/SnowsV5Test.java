package com.xpeak.snowsmc.debug;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.util.Pair;
import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.animal.AnimalSpec;
import com.xpeak.snowsmc.animal.ModAnimals;
import com.xpeak.snowsmc.animal.SnowAnimal;
import com.xpeak.snowsmc.animal.SnowFlyingAnimal;
import com.xpeak.snowsmc.animal.SnowMonster;
import com.xpeak.snowsmc.animal.SnowSwimmer;
import com.xpeak.snowsmc.aqua.*;
import com.xpeak.snowsmc.boss.ModBosses;
import com.xpeak.snowsmc.boss.SnowBoss;
import com.xpeak.snowsmc.content.SnowGuide;
import com.xpeak.snowsmc.dialogue.Dialogues;
import com.xpeak.snowsmc.scene.SceneId;
import com.xpeak.snowsmc.scene.Scenes;
import com.xpeak.snowsmc.sky.CloudBlock;
import com.xpeak.snowsmc.sky.SkyContent;
import com.xpeak.snowsmc.sky.SkyRealm;
import com.xpeak.snowsmc.story.*;
import com.xpeak.snowsmc.temperature.BodyTemp;
import com.xpeak.snowsmc.world.Builder;
import com.xpeak.snowsmc.world.StructureBuilds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Pruebas de SnowMCPlus v5 (servidor): arreglos (Sky Stairway, nubes), la Llave Umbral y la Boveda del Guardian, los mobs
 * nuevos, el Santuario Hundido, Aquaria (cuevas, tuneles, bolsas de aire, zonas, gruta), acualdeanos y el Golem de coral.
 * Empieza al acabar SnowsV4Test.
 */
public final class SnowsV5Test {
    private static final int LENGTH = 1400;
    private static int start = -1;
    private static boolean done;
    private static MinecraftServer server;
    private static ServerLevel ow, aq, sky;
    private static final BlockPos C = new BlockPos(23000, 150, 3000);
    private static final BlockPos V = new BlockPos(23200, -30, 3000);
    private static final BlockPos S = new BlockPos(23400, 40, 3000);
    private static final List<Pair<ServerLevel, net.minecraft.world.level.ChunkPos>> forced = new ArrayList<>();
    static final List<String> NEW_MOBS = List.of("soul_moth", "basalt_brute", "cinder_imp", "chorus_hopper", "ender_stalker", "void_ray", "shark",
            "jellyfish", "manta_ray", "seahorse", "octopus", "anglerfish", "electric_eel", "abyssal_jelly");
    static final List<String> SWIMMERS = List.of("shark", "jellyfish", "manta_ray", "seahorse", "octopus", "anglerfish", "electric_eel", "abyssal_jelly");

    public static boolean done() {
        return done;
    }

    private static void check(String name, boolean ok, String detail) {
        SelfTest.check("v5: " + name, ok, detail);
    }

    static void onTick(MinecraftServer srv, int tick) {
        if (done) return;
        if (start < 0) {
            if (!SnowsV4Test.done()) return;
            start = tick + 5;
        }
        int t = tick - start;
        if (t < 0) return;
        server = srv;
        ow = srv.overworld();
        aq = AquaRealm.level(srv);
        sky = SkyRealm.level(srv);
        try {
            if (t == 0) prepare();
            if (t == 2) registryChecks();
            if (t == 3) langChecks();
            if (t == 4) cloudChecks();
            if (t == 5) stairwayChecks();
            if (t == 6) storyChecks();
            if (t == 8) buildVault();
            if (t == 10) lightBraziers(3);
            if (t == 12) lightBraziers(4);
            if (t == 30) killKeeper();
            if (t == 50) keyDropCheck();
            if (t == 52) locateVault();
            if (t == 56) mobChecks();
            if (t == 58) membraneSetup();
            if (t == 150) mobResults();
            if (t == 152) membraneResult();
            if (t == 154) buildShrine();
            if (t == 156) locateShrine();
            if (t == 160) aquariaChecks();
            if (t == 166) zoneChecks();
            if (t == 172) grottoChecks();
            if (t == 176) npcChecks();
            if (t == 300) golemResult();
            if (t == 302) miscChecks();
        } catch (Throwable e) {
            check("sin errores en el paso " + t, false, e.toString());
            SnowsMod.LOGGER.error("[SELFTEST] v5 paso {}", t, e);
        }
        if (t >= 310) {
            for (var p : forced) p.getFirst().setChunkForced(p.getSecond().x, p.getSecond().z, false);
            done = true;
        }
        if (t > LENGTH) done = true;
    }

    private static void force(ServerLevel l, int x0, int z0, int x1, int z1) {
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++)
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                l.setChunkForced(cx, cz, true);
                l.getChunk(cx, cz);
                forced.add(Pair.of(l, new net.minecraft.world.level.ChunkPos(cx, cz)));
            }
    }

    private static FakePlayer fake(ServerLevel l, String name, int n) {
        FakePlayer p = FakePlayerFactory.get(l, new GameProfile(UUID.fromString("00000000-0000-0000-0000-0000000006" + String.format("%02d", n)), name));
        p.removeAllEffects();
        p.getInventory().clearContent();
        for (EquipmentSlot s : EquipmentSlot.values()) p.setItemSlot(s, ItemStack.EMPTY);
        p.setHealth(p.getMaxHealth());
        return p;
    }

    private static Block block(String id) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(SnowsMod.MODID, id));
    }

    private static void prepare() {
        force(ow, C.getX() - 8, C.getZ() - 8, C.getX() + 64, C.getZ() + 40);
        force(ow, V.getX() - 30, V.getZ() - 30, V.getX() + 30, V.getZ() + 30);
        force(ow, S.getX() - 12, S.getZ() - 12, S.getX() + 12, S.getZ() + 12);
        for (int x = -6; x <= 62; x++)
            for (int z = -6; z <= 38; z++) {
                ow.setBlock(C.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                for (int y = 0; y <= 6; y++) ow.setBlock(C.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
            }
        if (sky != null) force(sky, -16, -16, 16, 16);
        ow.setDayTime(6000);
    }

    // ------------------------------------------------------------------ registros y textos

    private static void registryChecks() {
        List<String> miss = new ArrayList<>();
        for (String b : List.of("threshold_lock", "vault_brazier", "vault_seal", "keeper_altar", "abyssal_rock", "bubble_membrane", "aqua_portal",
                "aqua_return_portal"))
            if (!ForgeRegistries.BLOCKS.containsKey(new ResourceLocation(SnowsMod.MODID, b))) miss.add(b);
        for (String i : List.of("threshold_key", "vault_compass", "air_kelp", "bubble_helmet", "acualdeano_spawn_egg", "coral_golem_spawn_egg"))
            if (!ForgeRegistries.ITEMS.containsKey(new ResourceLocation(SnowsMod.MODID, i))) miss.add(i);
        check("bloques y objetos nuevos registrados", miss.isEmpty(), "faltan " + miss);
        List<String> bad = new ArrayList<>();
        for (String id : NEW_MOBS) {
            if (!ModAnimals.SPECS.containsKey(id)) {
                bad.add(id + " (no existe)");
                continue;
            }
            EntityType<?> t = ModAnimals.type(id);
            if (!DefaultAttributes.hasSupplier(t) || ModAnimals.EGGS.get(id) == null) bad.add(id);
        }
        check("los 14 mobs nuevos existen con atributos y huevo", bad.isEmpty(), bad.toString());
        List<String> notSwim = new ArrayList<>();
        for (String id : SWIMMERS) {
            Entity e = ModAnimals.type(id).create(ow);
            if (!(e instanceof SnowSwimmer) || !(e instanceof WaterAnimal) || !ModAnimals.SPECS.get(id).swims()) notSwim.add(id);
        }
        check("los 8 acuaticos nadan (son criaturas de agua)", notSwim.isEmpty(), notSwim.toString());
        boolean kinds = ModAnimals.type("chorus_hopper").create(ow) instanceof SnowAnimal && ModAnimals.type("ender_stalker").create(ow) instanceof SnowMonster
                && ModAnimals.type("void_ray").create(ow) instanceof SnowFlyingAnimal && ModAnimals.type("basalt_brute").create(ow) instanceof SnowMonster;
        check("mobs del Nether y del End con su tipo", kinds, "");
        check("mobs del Nether resistentes al fuego", ModAnimals.type("basalt_brute").fireImmune() && ModAnimals.type("cinder_imp").fireImmune()
                && ModAnimals.type("soul_moth").fireImmune(), "");
        check("jefes nuevos: Guardian de la Llave y Kraken", ModBosses.DEFS.containsKey("key_keeper") && ModBosses.DEFS.containsKey("kraken")
                && "threshold_key".equals(ModBosses.DEFS.get("key_keeper").gem()), ModBosses.DEFS.keySet().toString());
        Entity kr = ModBosses.type("kraken").create(ow);
        check("el Kraken vive en el agua", kr instanceof SnowBoss b && b.aquatic() && b.canBreatheUnderwater(), "");
        check("acualdeano y golem de coral con atributos", DefaultAttributes.hasSupplier(AquaContent.ACUALDEANO.get())
                && DefaultAttributes.hasSupplier(AquaContent.CORAL_GOLEM.get()), "");
        var structs = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        check("estructuras nuevas: Boveda, Santuario Hundido y zonas de Aquaria",
                structs.containsKey(new ResourceLocation(SnowsMod.MODID, "keeper_vault")) && structs.containsKey(new ResourceLocation(SnowsMod.MODID, "sunken_shrine"))
                        && structs.containsKey(new ResourceLocation(SnowsMod.MODID, "aquaria_zone")), "");
        check("la dimension Aquaria existe", aq != null, "");
        List<String> noSpawn = new ArrayList<>();
        for (String id : NEW_MOBS) if (resource("/data/snowsmc/forge/biome_modifier/spawn_" + id + "_0.json") == null) noSpawn.add(id);
        check("los mobs nuevos aparecen solos en sus biomas", noSpawn.isEmpty(), noSpawn.toString());
    }

    private static String resource(String path) {
        try (var in = SnowsMod.class.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    private static void langChecks() {
        for (String lang : List.of("es_es", "en_us")) {
            String raw = resource("/assets/snowsmc/lang/" + lang + ".json");
            JsonObject j = raw == null ? new JsonObject() : JsonParser.parseString(raw).getAsJsonObject();
            List<String> keys = new ArrayList<>(List.of("block.snowsmc.threshold_lock", "block.snowsmc.vault_brazier", "block.snowsmc.vault_seal",
                    "block.snowsmc.keeper_altar", "block.snowsmc.bubble_membrane", "block.snowsmc.aqua_portal", "item.snowsmc.threshold_key",
                    "item.snowsmc.vault_compass", "item.snowsmc.air_kelp", "item.snowsmc.bubble_helmet", "entity.snowsmc.acualdeano",
                    "entity.snowsmc.coral_golem", "entity.snowsmc.key_keeper", "entity.snowsmc.kraken", "snowsmc.story.portal_sealed",
                    "snowsmc.vault.seal_broken", "snowsmc.aqua.arrived", "itemGroup.snowsmc.aquaria", "snowsmc.dialogue.acualdeano.greet.0",
                    "snowsmc.dialogue.acualdeano.trade", "snowsmc.dialogue.acualdeano.bye", "snowsmc.scene.aquaria.title",
                    "snowsmc.scene.keeper_vault.line.2", "item.snowsmc.vault_compass.distance"));
            for (String id : NEW_MOBS) keys.add("entity.snowsmc." + id);
            List<String> miss = keys.stream().filter(k -> !j.has(k)).toList();
            check("textos de la v5 en " + lang, miss.isEmpty(), "faltan " + miss);
        }
        String es = resource("/assets/snowsmc/lang/es_es.json");
        check("los nombres van en espanol", es != null && es.contains("\"Tiburón\"") && es.contains("\"Llave Umbral\"") && es.contains("Gólem de coral"), "");
    }

    // ------------------------------------------------------------------ arreglos: nubes y Sky Stairway

    private static Pig cloudPig;
    private static BlockPos cloudPos;

    private static void cloudChecks() {
        BlockState cloud = SkyContent.CLOUD.get().defaultBlockState();
        cloudPos = C.offset(2, 3, 12);
        ow.setBlock(cloudPos, cloud, 3);
        cloudPig = EntityType.PIG.create(ow);
        cloudPig.moveTo(cloudPos.getX() + 0.5, cloudPos.getY() + 1.0, cloudPos.getZ() + 0.5, 0, 0);
        cloudPig.setPersistenceRequired();
        ow.addFreshEntity(cloudPig);
        boolean passOw = cloud.getCollisionShape(ow, cloudPos, CollisionContext.of(cloudPig)).isEmpty();
        check("en el mundo normal la nube se atraviesa", passOw && cloud.getBlock() instanceof CloudBlock, "");
        if (sky != null) {
            BlockPos sp = new BlockPos(3, 140, 3);
            sky.setBlock(sp, cloud, 3);
            Pig sk = EntityType.PIG.create(sky);
            sk.moveTo(sp.getX() + 0.5, sp.getY() + 1.0, sp.getZ() + 0.5, 0, 0);
            boolean solid = !cloud.getCollisionShape(sky, sp, CollisionContext.of(sk)).isEmpty();
            check("en el cielo la nube se pisa", solid, "");
        }
    }

    private static void stairwayChecks() {
        BlockPos top = SnowsV4Test.stairwayTop;
        if (top == null) {
            check("Sky Stairway: se puede revisar", false, "no se construyo en la v4");
            return;
        }
        int x0 = top.getX(), z0 = top.getZ();
        int ground = ow.getHeight(Heightmap.Types.WORLD_SURFACE, x0 + 30, z0);
        int gold = 0, wool = 0;
        for (BlockPos p : BlockPos.betweenClosed(x0 - 16, ground - 2, z0 - 16, x0 + 16, 312, z0 + 16)) {
            BlockState st = ow.getBlockState(p);
            if (st.is(Blocks.GOLD_BLOCK)) gold++;
            else if (st.is(Blocks.YELLOW_WOOL)) wool++;
        }
        check("Sky Stairway: sin oro, con lana amarilla", gold == 0 && wool > 60, gold + " de oro, " + wool + " de lana amarilla");
        // salida: encima de los ultimos escalones no hay techo (antes la plataforma tapaba la escalera)
        int blocked = 0, highest = Integer.MIN_VALUE;
        BlockPos hp = null;
        for (BlockPos p : BlockPos.betweenClosed(x0 - 6, 290, z0 - 6, x0 + 6, 306, z0 + 6)) {
            if (!ow.getBlockState(p).is(Blocks.QUARTZ_STAIRS)) continue;
            if (p.getY() > highest) {
                highest = p.getY();
                hp = p.immutable();
            }
            if (p.getY() >= 300)
                for (int dy = 1; dy <= 2; dy++) if (!ow.getBlockState(p.above(dy)).isAir() && p.getY() + dy <= 306) blocked++;
        }
        check("Sky Stairway: los ultimos escalones tienen sitio para pasar (no hay que picar)", blocked == 0 && highest >= 302,
                blocked + " bloques encima, escalon mas alto y=" + highest);
        // el escalon mas alto llega a la altura de la plataforma (y=306) o justo debajo, con aire encima
        boolean front = hp != null && hp.getY() >= 303 && ow.getBlockState(hp.above()).isAir() && ow.getBlockState(hp.above(2)).isAir();
        check("Sky Stairway: el ultimo escalon desemboca delante de la plataforma del portal", front, hp == null ? "-" : hp.toShortString());
    }

    // ------------------------------------------------------------------ la Llave Umbral

    private static void storyChecks() {
        FakePlayer p = fake(ow, "Llavero", 1);
        // marco nuevo: cerradura sin llave
        BlockPos c1 = C.offset(10, 0, 22);
        frame(c1, true, false);
        BlockPos lock1 = c1.offset(ThresholdPortal.LOCK[0], 0, ThresholdPortal.LOCK[1]);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ow.getBlockState(lock1).use(ow, p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(lock1), Direction.UP, lock1, false));
        check("la cerradura no se abre sin la Llave Umbral", !ow.getBlockState(lock1).getValue(ThresholdLockBlock.UNLOCKED), "");
        // con la llave pero sin gemas: la cerradura gira pero no hay portal; al poner las gemas, se abre
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VaultContent.THRESHOLD_KEY.get()));
        ow.getBlockState(lock1).use(ow, p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(lock1), Direction.UP, lock1, false));
        boolean turned = ow.getBlockState(lock1).getValue(ThresholdLockBlock.UNLOCKED) && p.getMainHandItem().isEmpty();
        boolean noPortal = !ow.getBlockState(c1).is(StoryContent.THRESHOLD_PORTAL.get());
        for (int i = 0; i < 6; i++) {
            BlockPos sp = c1.offset(ThresholdPortal.SOCKETS[i][0], 0, ThresholdPortal.SOCKETS[i][1]);
            ThresholdSocketBlock.fill(ow, sp, ow.getBlockState(sp));
        }
        check("con la llave puesta, el portal se abre al poner la ultima gema", turned && noPortal && ow.getBlockState(c1).is(StoryContent.THRESHOLD_PORTAL.get()),
                "giro=" + turned + " sin portal antes=" + noPortal);
        // marco antiguo (sin cerradura) con las 6 gemas: la llave funciona sobre el marco
        BlockPos c2 = C.offset(24, 0, 22);
        frame(c2, false, true);
        boolean sealed = !ow.getBlockState(c2).is(StoryContent.THRESHOLD_PORTAL.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VaultContent.THRESHOLD_KEY.get()));
        BlockPos s0 = c2.offset(ThresholdPortal.SOCKETS[0][0], 0, ThresholdPortal.SOCKETS[0][1]);
        new ItemStack(VaultContent.THRESHOLD_KEY.get()).getItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(s0), Direction.UP, s0, false)));
        int portal = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (ow.getBlockState(c2.offset(dx, 0, dz)).is(StoryContent.THRESHOLD_PORTAL.get())) portal++;
        check("marcos antiguos: sin llave sellado; con la llave en el marco se abre", sealed && portal == 9, "portal " + portal);
        check("el Codice cuenta lo de la Llave Umbral", Codex.PAGES.stream().anyMatch(s -> s.contains("Llave Umbral")), "");
        check("la brujula de la boveda: rumbos", VaultCompassItem.direction(10, 0).equals("e") && VaultCompassItem.direction(0, -10).equals("n")
                && VaultCompassItem.direction(-7, 7).equals("sw"), VaultCompassItem.direction(10, 0) + VaultCompassItem.direction(0, -10));
    }

    /** Marco del portal del Umbral (giro 0) con o sin cerradura; con o sin las 6 gemas puestas. */
    private static void frame(BlockPos c, boolean withLock, boolean gems) {
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                ow.setBlock(c.offset(dx, -1, dz), Blocks.OBSIDIAN.defaultBlockState(), 2);
                ow.setBlock(c.offset(dx, 0, dz), Blocks.AIR.defaultBlockState(), 2);
            }
        for (int i = 0; i < 6; i++) {
            BlockPos sp = c.offset(ThresholdPortal.SOCKETS[i][0], 0, ThresholdPortal.SOCKETS[i][1]);
            ow.setBlock(sp, StoryContent.THRESHOLD_SOCKET.get().defaultBlockState().setValue(ThresholdSocketBlock.GEM, ThresholdGem.values()[i])
                    .setValue(ThresholdSocketBlock.FILLED, gems), 2);
        }
        for (int[] o : ThresholdPortal.PLAIN) ow.setBlock(c.offset(o[0], 0, o[1]), StoryContent.THRESHOLD_BRICKS.get().defaultBlockState(), 2);
        if (withLock) ow.setBlock(c.offset(ThresholdPortal.LOCK[0], 0, ThresholdPortal.LOCK[1]), VaultContent.THRESHOLD_LOCK.get().defaultBlockState(), 2);
    }

    // ------------------------------------------------------------------ Boveda del Guardian

    private static final List<BlockPos> braziers = new ArrayList<>();
    private static BlockPos altar;

    private static void buildVault() {
        BoundingBox box = StructureBuilds.box("keeper_vault", V);
        Builder b = new Builder(ow, box, V, 0, RandomSource.create(5));
        StructureBuilds.build("keeper_vault", b);
        int seals = 0, chests = 0;
        braziers.clear();
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState st = ow.getBlockState(p);
            if (st.getBlock() instanceof VaultBrazierBlock) braziers.add(p.immutable());
            else if (st.is(VaultContent.VAULT_SEAL.get())) seals++;
            else if (st.getBlock() instanceof KeeperAltarBlock) altar = p.immutable();
            else if (st.getBlock() instanceof ChestBlock) chests++;
        }
        check("Boveda del Guardian: 4 braseros, sello, altar y cofres", braziers.size() == 4 && seals == 12 && altar != null && chests >= 6,
                braziers.size() + " braseros, " + seals + " sellos, altar=" + (altar != null) + ", " + chests + " cofres, " + b.placed + " bloques");
        check("Boveda del Guardian: en las cuevas profundas", V.getY() <= -24 && V.getY() >= -38, "y=" + V.getY());
    }

    private static int sealsBefore;

    private static void lightBraziers(int n) {
        if (braziers.size() < 4) return;
        if (n == 3) sealsBefore = KeeperVault.sealsBroken;
        FakePlayer p = fake(ow, "Fuego", 2);
        for (int i = 0; i < n; i++) {
            BlockPos bp = braziers.get(i);
            if (i == 0 && n == 3) {
                // sin fuego en la mano no se enciende
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.STICK));
                ow.getBlockState(bp).use(ow, p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(bp), Direction.UP, bp, false));
                check("el brasero no se enciende sin fuego", !ow.getBlockState(bp).getValue(VaultBrazierBlock.LIT), "");
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.FLINT_AND_STEEL));
                ow.getBlockState(bp).use(ow, p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(bp), Direction.UP, bp, false));
                check("con un mechero el brasero se enciende", ow.getBlockState(bp).getValue(VaultBrazierBlock.LIT), "");
            } else VaultBrazierBlock.light(ow, bp, p);
        }
        int seals = 0;
        for (BlockPos q : BlockPos.betweenClosed(V.offset(-3, 0, 5), V.offset(3, 5, 9))) if (ow.getBlockState(q).is(VaultContent.VAULT_SEAL.get())) seals++;
        if (n == 3) check("con 3 braseros el sello sigue cerrado", seals == 12 && KeeperVault.sealsBroken == sealsBefore, seals + " sellos");
        else {
            List<SnowBoss> keepers = ow.getEntitiesOfClass(SnowBoss.class, new AABB(V).inflate(16), e -> e.getType() == ModBosses.type("key_keeper"));
            check("con los 4 braseros se rompe el sello y despierta el Guardian de la Llave", seals == 0 && keepers.size() == 1
                    && ow.getBlockState(altar).getValue(KeeperAltarBlock.AWAKENED), seals + " sellos, " + keepers.size() + " guardianes");
        }
    }

    private static void killKeeper() {
        List<SnowBoss> keepers = ow.getEntitiesOfClass(SnowBoss.class, new AABB(V).inflate(20), e -> e.getType() == ModBosses.type("key_keeper"));
        for (SnowBoss b : keepers) {
            b.setNoAi(false);
            b.hurt(ow.damageSources().fellOutOfWorld(), 100000F);
        }
    }

    private static void keyDropCheck() {
        List<ItemEntity> keys = ow.getEntitiesOfClass(ItemEntity.class, new AABB(V).inflate(24), e -> e.getItem().is(VaultContent.THRESHOLD_KEY.get()));
        check("el Guardian de la Llave suelta la Llave Umbral", !keys.isEmpty(), keys.size() + " llaves");
        for (ItemEntity e : ow.getEntitiesOfClass(ItemEntity.class, new AABB(V).inflate(24))) e.discard();
    }

    private static void locateVault() {
        BlockPos found = ow.findNearestMapStructure(VaultContent.VAULTS, new BlockPos(0, -30, 0), 100, false);
        check("la Boveda del Guardian aparece sola en el mundo", found != null, found == null ? "no" : found.toShortString());
        if (found == null) return;
        var reg = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure s = reg.get(Scenes.KEEPER_VAULT);
        StructureStart st = ow.getChunk(found.getX() >> 4, found.getZ() >> 4).getStartForStructure(s);
        if (st == null || !st.isValid()) {
            check("la Boveda se genera de verdad", false, "sin inicio");
            return;
        }
        BoundingBox box = st.getBoundingBox();
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) ow.getChunk(cx, cz);
        int br = 0, seals = 0;
        for (BlockPos q : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState x = ow.getBlockState(q);
            if (x.getBlock() instanceof VaultBrazierBlock) br++;
            else if (x.is(VaultContent.VAULT_SEAL.get())) seals++;
        }
        check("la Boveda generada tiene sus 4 braseros y el sello", br == 4 && seals == 12, br + " braseros, " + seals + " sellos, y=" + box.minY() + ".." + box.maxY());
        check("dentro de la Boveda toca su escena", Scenes.structureAt(ow, box.getCenter()) == SceneId.KEEPER_VAULT, box.getCenter().toShortString());
    }

    // ------------------------------------------------------------------ mobs nuevos

    private static final Map<String, Mob> mobs = new HashMap<>();
    private static FakePlayer stung, inked, shocked, bitten;
    private static float bittenHp;

    private static Mob put(ServerLevel l, String id, BlockPos at, boolean noAi) {
        Entity e = ModAnimals.type(id).create(l);
        if (!(e instanceof Mob m)) return null;
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        m.setNoAi(noAi);
        m.setPersistenceRequired();
        l.addFreshEntity(m);
        mobs.put(id, m);
        return m;
    }

    private static void mobChecks() {
        // piscina de cristal con agua
        BlockPos pool = C.offset(30, 0, 0);
        for (int x = -1; x <= 14; x++)
            for (int z = -1; z <= 10; z++)
                for (int y = -1; y <= 5; y++) {
                    boolean wall = x == -1 || x == 14 || z == -1 || z == 10 || y == -1;
                    ow.setBlock(pool.offset(x, y, z), wall ? Blocks.GLASS.defaultBlockState() : y == 5 ? Blocks.AIR.defaultBlockState()
                            : Blocks.WATER.defaultBlockState(), 2);
                }
        int i = 0;
        for (String id : SWIMMERS) put(ow, id, pool.offset(1 + (i % 4) * 3, 1, 1 + (i++ / 4) * 4), !id.equals("shark"));
        i = 0;
        for (String id : List.of("soul_moth", "basalt_brute", "cinder_imp", "chorus_hopper", "ender_stalker", "void_ray"))
            put(ow, id, C.offset(2 + i++ * 4, 0, 30), true);
        // la medusa pica, el pulpo suelta tinta, la anguila da descargas, el tiburon muerde
        Mob jelly = mobs.get("jellyfish");
        stung = fake(ow, "Picado", 3);
        stung.moveTo(jelly.getX(), jelly.getY(), jelly.getZ());
        ((SnowSwimmer) jelly).sting(stung);
        Mob octo = mobs.get("octopus");
        inked = fake(ow, "Entintado", 4);
        inked.moveTo(octo.getX() + 2, octo.getY(), octo.getZ());
        octo.hurt(ow.damageSources().playerAttack(inked), 1.0F);
        check("el pulpo suelta tinta y ciega a quien le pega", inked.hasEffect(MobEffects.BLINDNESS), "");
        Mob eel = mobs.get("electric_eel");
        shocked = fake(ow, "Electrocutado", 5);
        shocked.moveTo(eel.getX() + 1, eel.getY(), eel.getZ());
        eel.doHurtTarget(shocked);
        check("la anguila electrica da descargas (te deja lento)", shocked.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "");
        Mob shark = mobs.get("shark");
        bitten = fake(ow, "Mordido", 7);
        bitten.moveTo(shark.getX() + 1.5, shark.getY(), shark.getZ());
        bittenHp = bitten.getHealth();
        shark.setTarget(bitten);
        // un pez fuera del agua se queda sin aire
        Entity dry = ModAnimals.type("seahorse").create(ow);
        dry.moveTo(C.getX() + 4.5, C.getY(), C.getZ() + 4.5, 0, 0);
        ((Mob) dry).setNoAi(true);
        ow.addFreshEntity(dry);
    }

    private static void mobResults() {
        List<String> dry = new ArrayList<>();
        for (String id : SWIMMERS) {
            Mob m = mobs.get(id);
            if (m == null || !m.isAlive() || !m.isInWater()) dry.add(id);
        }
        check("los acuaticos estan vivos y en el agua", dry.isEmpty(), dry.toString());
        check("la medusa pica al tocarla (veneno)", stung.hasEffect(MobEffects.POISON) && stung.getHealth() < stung.getMaxHealth(),
                "vida " + stung.getHealth());
        check("el tiburon persigue y muerde", bitten.getHealth() < bittenHp, "vida " + bitten.getHealth() + " de " + bittenHp);
        Mob dryHorse = ow.getEntitiesOfClass(SnowSwimmer.class, new AABB(C.offset(4, 0, 4)).inflate(4)).stream().findFirst().orElse(null);
        check("fuera del agua se ahogan", dryHorse != null && dryHorse.getAirSupply() < dryHorse.getMaxAirSupply(),
                dryHorse == null ? "-" : dryHorse.getAirSupply() + "");
        List<String> dead = new ArrayList<>();
        for (String id : List.of("soul_moth", "basalt_brute", "cinder_imp", "chorus_hopper", "ender_stalker", "void_ray")) {
            Mob m = mobs.get(id);
            if (m == null || !m.isAlive()) dead.add(id);
        }
        check("los mobs del Nether y del End aparecen bien", dead.isEmpty(), dead.toString());
        check("una nube en el mundo normal no aguanta peso (el cerdo la atraviesa)", cloudPig != null && cloudPig.getY() < cloudPos.getY(),
                cloudPig == null ? "-" : String.format("cerdo y=%.2f nube y=%d", cloudPig.getY(), cloudPos.getY()));
        for (Mob m : mobs.values()) m.discard();
        mobs.clear();
    }

    // ------------------------------------------------------------------ membrana de burbuja y portal

    private static BlockPos memb, ctrl, portalTest;

    private static void membraneSetup() {
        memb = C.offset(48, 0, 2);
        ctrl = C.offset(48, 0, 8);
        for (BlockPos base : List.of(memb, ctrl)) {
            for (int x = -1; x <= 6; x++)
                for (int z = -2; z <= 2; z++)
                    for (int y = -1; y <= 3; y++) {
                        boolean wall = x == -1 || x == 6 || Math.abs(z) == 2 || y == -1 || y == 3;
                        ow.setBlock(base.offset(x, y, z), wall ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                    }
            boolean withMembrane = base == memb;
            for (int z = -1; z <= 1; z++)
                for (int y = 0; y <= 2; y++)
                    if (withMembrane) ow.setBlock(base.offset(1, y, z), AquaContent.BUBBLE_MEMBRANE.get().defaultBlockState(), 3);
            for (int z = -1; z <= 1; z++) for (int y = 0; y <= 2; y++) ow.setBlock(base.offset(0, y, z), Blocks.WATER.defaultBlockState(), 3);
        }
        portalTest = C.offset(56, 0, 14);
        ow.setBlock(portalTest, AquaContent.AQUA_PORTAL.get().defaultBlockState(), 3);
        ow.setBlock(portalTest.above(), Blocks.WATER.defaultBlockState(), 3);
        check("la membrana se atraviesa andando", AquaContent.BUBBLE_MEMBRANE.get().defaultBlockState().getCollisionShape(ow, memb.offset(1, 0, 0)).isEmpty(), "");
    }

    private static void membraneResult() {
        int wetM = 0, wetC = 0;
        for (int x = 2; x <= 5; x++)
            for (int z = -1; z <= 1; z++)
                for (int y = 0; y <= 2; y++) {
                    if (!ow.getFluidState(memb.offset(x, y, z)).isEmpty()) wetM++;
                    if (!ow.getFluidState(ctrl.offset(x, y, z)).isEmpty()) wetC++;
                }
        check("el agua no atraviesa la membrana de burbuja (sin membrana si pasa)", wetM == 0 && wetC > 0, "con membrana " + wetM + ", sin membrana " + wetC);
        check("el agua no borra el portal de Aquaria", ow.getBlockState(portalTest).is(AquaContent.AQUA_PORTAL.get()), "");
    }

    // ------------------------------------------------------------------ Santuario Hundido

    private static void buildShrine() {
        for (int x = -8; x <= 8; x++)
            for (int z = -8; z <= 8; z++)
                for (int y = -12; y <= 12; y++)
                    ow.setBlock(S.offset(x, y, z), y < 0 ? Blocks.STONE.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
        BoundingBox box = StructureBuilds.box("sunken_shrine", S);
        Builder b = new Builder(ow, box, S, 0, RandomSource.create(3));
        StructureBuilds.build("sunken_shrine", b);
        int portal = 0, water = 0, flatRing = 0;
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) {
                if (ow.getBlockState(S.offset(x, -6, z)).is(AquaContent.AQUA_PORTAL.get())) portal++;
                for (int y = -5; y <= -1; y++) if (ow.getBlockState(S.offset(x, y, z)).is(Blocks.WATER)) water++;
            }
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++)
                if (Math.max(Math.abs(x), Math.abs(z)) == 2 && ow.getBlockState(S.offset(x, -1, z)).isSolid()) flatRing++;
        check("Santuario Hundido: pozo 3x3 de 5 bloques de agua y portal 3x3 en el sexto", portal == 9 && water == 45 && flatRing == 16,
                portal + " portal, " + water + " agua, borde " + flatRing);
    }

    private static void locateShrine() {
        TagKey<Structure> tag = TagKey.create(Registries.STRUCTURE, new ResourceLocation(SnowsMod.MODID, "sunken_shrines"));
        BlockPos found = ow.findNearestMapStructure(tag, new BlockPos(0, 40, 0), 100, false);
        check("el Santuario Hundido aparece solo en el mar", found != null, found == null ? "no" : found.toShortString());
        if (found == null) return;
        int portal = 0;
        for (int cx = (found.getX() - 12) >> 4; cx <= (found.getX() + 12) >> 4; cx++)
            for (int cz = (found.getZ() - 12) >> 4; cz <= (found.getZ() + 12) >> 4; cz++) ow.getChunk(cx, cz);
        for (BlockPos q : BlockPos.betweenClosed(found.getX() - 10, -40, found.getZ() - 10, found.getX() + 10, 80, found.getZ() + 10))
            if (ow.getBlockState(q).is(AquaContent.AQUA_PORTAL.get())) portal++;
        check("el Santuario Hundido generado tiene su portal 3x3 bajo el agua", portal == 9, portal + " bloques de portal");
    }

    // ------------------------------------------------------------------ Aquaria

    private static void loadAround(BlockPos c, int r) {
        for (int cx = (c.getX() - r) >> 4; cx <= (c.getX() + r) >> 4; cx++) for (int cz = (c.getZ() - r) >> 4; cz <= (c.getZ() + r) >> 4; cz++) aq.getChunk(cx, cz);
    }

    private static boolean wet(BlockPos p) {
        return aq.getFluidState(p).is(FluidTags.WATER);
    }

    private static void aquariaChecks() {
        if (aq == null) return;
        check("Aquaria: con techo, sin cielo y 160 de alto", aq.dimensionType().hasCeiling() && !aq.dimensionType().hasSkyLight()
                && aq.getMinBuildHeight() == 0 && aq.getHeight() == 160, aq.getMinBuildHeight() + "/" + aq.getHeight());
        long seed = aq.getSeed();
        BlockPos zone = AquaGeometry.nearestZone(seed, 0, 0);
        loadAround(zone, 40);
        int water = 0;
        for (int a = 0; a < 6; a++) {
            double ang = a * Math.PI / 3;
            BlockPos p = zone.offset((int) (Math.cos(ang) * 29), 3, (int) (Math.sin(ang) * 29));
            if (wet(p) || aq.getBlockState(p).isAir()) water++;
        }
        BlockState floor = aq.getBlockState(zone.offset(30, -1, 0));
        boolean ceiling = aq.getBlockState(zone.offset(0, 42, 0)).is(AquaContent.ABYSSAL_ROCK.get());
        check("Aquaria: cueva inundada en cada zona (agua, suelo de arena y techo de roca abisal)", water >= 4 && ceiling
                        && (floor.is(Blocks.SAND) || floor.is(Blocks.GRAVEL) || floor.is(Blocks.CLAY) || floor.is(Blocks.PRISMARINE) || floor.is(Blocks.SMOOTH_SANDSTONE)),
                water + "/6 con agua, suelo " + floor.getBlock() + ", techo " + ceiling + ", zona " + zone.toShortString());
        check("Aquaria: la roca abisal rellena el resto", aq.getBlockState(zone.offset(0, 100, 0)).is(AquaContent.ABYSSAL_ROCK.get())
                && aq.getBlockState(new BlockPos(zone.getX(), 0, zone.getZ())).is(Blocks.BEDROCK), "");
        // tuneles: el que va de esta zona a la del este
        int cx = AquaGeometry.cellOf(zone.getX()), cz = AquaGeometry.cellOf(zone.getZ());
        AquaGeometry.Tunnel tn = AquaGeometry.tunnel(zone, AquaGeometry.zoneCenter(seed, cx + 1, cz));
        int wetPts = 0;
        for (int i = 3; i <= 9; i++) {
            double[] pt = tn.pts()[i];
            BlockPos p = BlockPos.containing(pt[0], pt[1], pt[2]);
            loadAround(p, 2);
            if (wet(p)) wetPts++;
        }
        check("Aquaria: tunel de agua entre zonas vecinas", wetPts >= 6, wetPts + "/7 puntos con agua");
        List<BlockPos> pockets = tn.pockets();
        int good = 0;
        for (BlockPos pk : pockets.subList(0, Math.min(3, pockets.size()))) {
            loadAround(pk, 2);
            int ceil = (int) Math.floor(pk.getY() + AquaGeometry.TUNNEL_R);
            if (wet(pk) && aq.getBlockState(pk.atY(ceil + 1)).isAir() && aq.getBlockState(pk.atY(ceil + 2)).isAir()
                    && aq.getBlockState(pk.atY(ceil + 3)).is(Blocks.SEA_LANTERN)) good++;
        }
        check("Aquaria: bolsas de aire con luz en el techo de los tuneles", !pockets.isEmpty() && good == Math.min(3, pockets.size()),
                good + " de " + pockets.size() + " bolsas");
        check("Aquaria: el tunel une las dos zonas (empieza y acaba en sus cuevas)", AquaGeometry.caveTop(zone, (int) tn.pts()[0][0], (int) tn.pts()[0][2]) != Integer.MIN_VALUE
                && AquaGeometry.caveTop(tn.to(), (int) tn.pts()[12][0], (int) tn.pts()[12][2]) != Integer.MIN_VALUE, "");
        check("Aquaria: las zonas son las mismas que las estructuras", AquaGeometry.zoneChunk(seed, cx, cz).getMiddleBlockX() == zone.getX(), "");
    }

    private static final Map<String, BlockPos> kinds = new LinkedHashMap<>();

    private static void zoneChecks() {
        if (aq == null) return;
        long seed = aq.getSeed();
        for (int i = -4; i <= 4; i++)
            for (int j = -4; j <= 4; j++) {
                BlockPos z = AquaGeometry.zoneCenter(seed, i, j);
                kinds.putIfAbsent(AquaGeometry.zoneKind(z), z);
            }
        check("Aquaria: hay aldeas, palacios, templos, guaridas del Kraken y jardines", kinds.size() == 5, kinds.keySet().toString());
        BlockPos v = kinds.get("village");
        if (v != null) {
            loadAround(v, 34);
            int acu = aq.getEntitiesOfClass(Acualdeano.class, new AABB(v).inflate(30)).size();
            int gol = aq.getEntitiesOfClass(CoralGolem.class, new AABB(v).inflate(30)).size();
            int memb = 0;
            for (int a = 0; a < 8; a++) {
                double ang = a * Math.PI / 4;
                BlockPos p = v.offset((int) Math.round(Math.cos(ang) * 25.4), 1, (int) Math.round(Math.sin(ang) * 25.4));
                for (int k = -1; k <= 1; k++) if (aq.getBlockState(p.offset(k, 0, 0)).is(AquaContent.BUBBLE_MEMBRANE.get())) {
                    memb++;
                    break;
                }
            }
            boolean airIn = aq.getBlockState(v.offset(0, 6, 0)).isAir() && !wet(v.offset(8, 1, -8)) && !wet(v.offset(-10, 3, 3)) && !wet(v.offset(4, 12, 4));
            boolean wetOut = wet(v.offset(30, 2, 0)) || wet(v.offset(-30, 2, 0));
            check("aldea burbuja: cupula de membrana con aire dentro y agua fuera", memb >= 7 && airIn && !wet(v.offset(0, 6, 0)) && wetOut,
                    memb + "/8 membrana, aire dentro " + airIn + ", agua fuera " + wetOut);
            check("aldea burbuja: acualdeanos y su Golem de coral", acu >= 4 && gol >= 1, acu + " acualdeanos, " + gol + " golems");
        }
        BlockPos p = kinds.get("palace");
        if (p != null) {
            loadAround(p, 16);
            check("palacio de coral: torre con cupula y luz arriba", aq.getBlockState(p.offset(0, 20, 0)).is(Blocks.SEA_LANTERN), aq.getBlockState(p.offset(0, 20, 0)).toString());
        }
        BlockPos tp = kinds.get("temple");
        if (tp != null) {
            loadAround(tp, 16);
            check("templo sumergido: piramide con tesoro dentro", aq.getBlockState(tp).is(Blocks.GOLD_BLOCK) && wet(tp.offset(0, 3, 0)), aq.getBlockState(tp).toString());
        }
        BlockPos k = kinds.get("kraken_lair");
        if (k != null) {
            loadAround(k, 24);
            List<SnowBoss> kr = aq.getEntitiesOfClass(SnowBoss.class, new AABB(k).inflate(30), e -> e.getType() == ModBosses.type("kraken"));
            check("guarida del Kraken: el Kraken esta en el agua", kr.size() == 1 && wet(kr.get(0).blockPosition()), kr.size() + " krakens");
        }
        BlockPos r = kinds.get("reef_garden");
        if (r != null) {
            loadAround(r, 30);
            check("jardin de arrecife: santuario con luz y cofre", aq.getBlockState(r.offset(0, 4, 0)).is(Blocks.SEA_LANTERN)
                    && aq.getBlockState(r).getBlock() instanceof ChestBlock, aq.getBlockState(r).toString());
        }
        BlockPos found = aq.findNearestMapStructure(TagKey.create(Registries.STRUCTURE, new ResourceLocation(SnowsMod.MODID, "aquaria_zones")),
                new BlockPos(0, AquaGeometry.FLOOR, 0), 20, false);
        check("Aquaria: las zonas se pueden localizar", found != null, found == null ? "no" : found.toShortString());
    }

    private static void grottoChecks() {
        if (aq == null) return;
        BlockPos at = AquaRealm.arrival(aq, 100, 100);
        boolean safe = aq.getBlockState(at).isAir() && aq.getBlockState(at.above()).isAir() && aq.getBlockState(at.below()).isSolid();
        int portal = 0, memb = 0;
        BlockPos chest = null;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-9, -2, -9), at.offset(9, 4, 9))) {
            BlockState st = aq.getBlockState(q);
            if (st.is(AquaContent.AQUA_RETURN_PORTAL.get())) portal++;
            else if (st.is(AquaContent.BUBBLE_MEMBRANE.get())) memb++;
            else if (st.getBlock() instanceof ChestBlock) chest = q.immutable();
        }
        boolean kelp = chest != null && aq.getBlockEntity(chest) instanceof ChestBlockEntity cbe && cbe.getItem(0).is(AquaContent.AIR_KELP.get());
        check("gruta de llegada: seca, con portal de vuelta 3x3, salida de membrana y cofre con algas de aire",
                safe && portal == 9 && memb == 9 && kelp, "seca=" + safe + " portal=" + portal + " membrana=" + memb + " cofre=" + kelp);
        check("la gruta se reutiliza para la misma zona", AquaRealm.arrival(aq, 104, 96).equals(at), "");
        check("dentro de la gruta no hay agua", !wet(at) && !wet(at.above()), "");
    }

    // ------------------------------------------------------------------ acualdeanos y Golem de coral

    private static Husk husk;
    private static CoralGolem golem;

    private static void npcChecks() {
        check("acualdeanos: muchos tratos del mar", Acualdeano.allOffers().size() >= 12, Acualdeano.allOffers().size() + "");
        BlockPos g = C.offset(52, 0, 28);
        Acualdeano a = AquaContent.ACUALDEANO.get().create(ow);
        a.moveTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5, 0, 0);
        a.setNoAi(true);
        ow.addFreshEntity(a);
        boolean kelp = a.getOffers().stream().anyMatch(o -> o.getResult().is(AquaContent.AIR_KELP.get()));
        check("acualdeano: comercia (siempre algas de aire) y respira bajo el agua", a.getOffers().size() >= 5 && kelp && a.canBreatheUnderwater(),
                a.getOffers().size() + " tratos");
        check("acualdeano: tiene dialogo antes de comerciar", Dialogues.isNpc(a) && "acualdeano".equals(Dialogues.npcKey(a)) && Dialogues.canTrade(a), "");
        golem = AquaContent.CORAL_GOLEM.get().create(ow);
        golem.moveTo(g.getX() + 3.5, g.getY(), g.getZ() + 0.5, 0, 0);
        golem.setHome(g);
        ow.addFreshEntity(golem);
        golem.setTarget(a);
        check("el Golem de coral nunca ataca a un acualdeano", golem.getTarget() == null, "");
        husk = EntityType.HUSK.create(ow);
        husk.moveTo(g.getX() + 8.5, g.getY(), g.getZ() + 0.5, 0, 0);
        husk.setNoAi(true);
        husk.setPersistenceRequired();
        ow.addFreshEntity(husk);
        a.hurt(ow.damageSources().mobAttack(husk), 1.0F);
        check("si atacan a un acualdeano, el Golem de coral va a por el atacante", golem.getTarget() == husk, String.valueOf(golem.getTarget()));
    }

    private static void golemResult() {
        boolean hit = husk == null || !husk.isAlive() || husk.getHealth() < husk.getMaxHealth();
        check("el Golem de coral pega a los monstruos", hit, husk == null ? "-" : "vida husk " + husk.getHealth());
        if (golem != null) golem.discard();
        if (husk != null) husk.discard();
        for (Acualdeano a : ow.getEntitiesOfClass(Acualdeano.class, new AABB(C).inflate(80))) a.discard();
        BlockPos v = kinds.get("village");
        if (v != null && aq != null) {
            int leaks = 0;
            for (int a = 0; a < 12; a++) {
                double ang = a * Math.PI / 6;
                if (wet(v.offset((int) (Math.cos(ang) * 20), 1, (int) (Math.sin(ang) * 20)))) leaks++;
            }
            check("aldea burbuja: pasado un rato sigue seca por dentro", leaks == 0, leaks + " puntos mojados");
        }
    }

    private static void miscChecks() {
        FakePlayer p = fake(ow, "Buzo", 8);
        ItemStack kelp = new ItemStack(AquaContent.AIR_KELP.get());
        kelp.finishUsingItem(ow, p);
        check("algas de aire: respirar y ver bajo el agua", p.hasEffect(MobEffects.WATER_BREATHING) && p.hasEffect(MobEffects.NIGHT_VISION), "");
        check("casco burbuja: es un casco", AquaContent.BUBBLE_HELMET.get() instanceof net.minecraft.world.item.ArmorItem ai
                && ai.getEquipmentSlot() == EquipmentSlot.HEAD, "");
        if (aq != null) {
            FakePlayer d = fake(aq, "Buzo2", 9);
            BlockPos zone = AquaGeometry.nearestZone(aq.getSeed(), 0, 0);
            d.moveTo(zone.getX() + 30.5, zone.getY() + 2, zone.getZ() + 0.5);
            float t = BodyTemp.ambient(d);
            check("en Aquaria el agua es templada (no te congelas)", t > -3.0F, "temperatura " + t);
        }
        check("escenas nuevas: Boveda del Guardian y Aquaria", Arrays.asList(SceneId.values()).containsAll(List.of(SceneId.KEEPER_VAULT, SceneId.AQUARIA)), "");
        check("la guia explica la v5", SnowGuide.pageCount() >= 33, SnowGuide.pageCount() + " paginas");
    }

    private SnowsV5Test() {}
}
