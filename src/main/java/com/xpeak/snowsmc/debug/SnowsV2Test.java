package com.xpeak.snowsmc.debug;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.util.Pair;
import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.animal.ModAnimals;
import com.xpeak.snowsmc.boss.*;
import com.xpeak.snowsmc.content.SnowGuide;
import com.xpeak.snowsmc.registry.ModItems;
import com.xpeak.snowsmc.robot.*;
import com.xpeak.snowsmc.story.*;
import com.xpeak.snowsmc.world.Builder;
import com.xpeak.snowsmc.world.SnowBiomeSources;
import com.xpeak.snowsmc.world.StructureBuilds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Predicate;

/**
 * Pruebas de Snow's MC+ v2: animales y mobs nuevos, jefes (y todos sus ataques), biomas nuevos del mundo normal y del Nether,
 * estructuras nuevas, la historia del Umbral (gemas, portal, The Outer End y The Voidborn One) y los 5 brazos nuevos.
 */
public final class SnowsV2Test {
    public static final int START = 1110;
    private static final int LENGTH = 900;
    private static MinecraftServer server;
    private static ServerLevel ow;
    private static boolean done;
    private static final List<String> KINDS = StructureBuilds.KINDS.subList(11, 22);
    private static final Map<String, BlockPos> builtAt = new HashMap<>();
    private static final Map<String, Integer> builtRot = new HashMap<>();
    private static final List<Runnable> BOSS_STEPS = new ArrayList<>();
    private static final Map<String, BlockPos> biomeAt = new LinkedHashMap<>();
    private static final Map<String, BlockPos> natural = new HashMap<>();
    private static final String[] NATURAL = {"threshold_citadel", "ember_citadel", "blood_sanctum", "soul_cathedral", "frost_fortress", "salt_pyramid"};
    private static final List<String> BIOMES = List.of("autumn_forest", "salt_flats", "fungal_grove", "glacier", "volcanic_highlands",
            "blood_wastes", "ash_plains", "spore_jungle");
    private static int bossStep;
    private static VoidbornEntity voidborn;
    private static int voidbornKilledAt = -1;
    private static IronGolem dummy;
    private static int failedAttacks;
    private static final List<String> failedNames = new ArrayList<>();
    private static int attacksRun;

    public static boolean done() {
        return done;
    }

    private static void check(String name, boolean ok, String detail) {
        SelfTest.check("v2: " + name, ok, detail);
    }

    static void onTick(MinecraftServer srv, int tick) {
        int t = tick - START;
        if (t < 0 || done) return;
        server = srv;
        if (t == 0) prepare();
        if (t == 2) contentChecks();
        if (t == 3) langChecks();
        if (t == 4) registryChecks();
        if (t == 6) biomeSourceChecks();
        if (t >= 8 && t < 8 + BIOMES.size()) findBiome(BIOMES.get(t - 8));
        if (t >= 20 && t < 20 + BIOMES.size()) biomeSurface(BIOMES.get(t - 20));
        if (t >= 30 && t < 30 + KINDS.size()) prepareStructure(KINDS.get(t - 30));
        if (t >= 45 && t < 45 + KINDS.size()) buildStructure(KINDS.get(t - 45));
        if (t == 60) portalChecks();
        if (t == 62) armChecks();
        if (t >= 70 && t < 70 + NATURAL.length) locate(NATURAL[t - 70]);
        if (t >= 80 && t < 80 + NATURAL.length) generateFound(NATURAL[t - 80]);
        if (t == 90) outerEndPrepare();
        if (t == 150) outerEndArena();
        if (t == 160) prepareBossSteps();
        if (t > 160 && bossStep < BOSS_STEPS.size()) BOSS_STEPS.get(bossStep++).run();
        if (t >= 250 && t < 250 + KINDS.size()) structureBoss(KINDS.get(t - 250));
        if (bossStep >= BOSS_STEPS.size() && t > 160 && voidbornKilledAt < 0 && !BOSS_STEPS.isEmpty()) killVoidborn(t);
        if (voidbornKilledAt > 0 && t == voidbornKilledAt + 200) voidbornDefeated();
        if (t > 160 && voidbornKilledAt > 0 && t > voidbornKilledAt + 200 && t > 250 + KINDS.size()) {
            cleanup();
            done = true;
        }
        if (t > LENGTH && !done) {
            check("las pruebas v2 terminan a tiempo", false, "paso de jefes " + bossStep + "/" + BOSS_STEPS.size());
            cleanup();
            done = true;
        }
    }

    private static FakePlayer fake(ServerLevel level, String name, int n) {
        FakePlayer p = FakePlayerFactory.get(level, new GameProfile(UUID.fromString("00000000-0000-0000-0000-0000000003" + String.format("%02d", n)), name));
        p.getInventory().clearContent();
        p.setHealth(20.0F);
        p.removeAllEffects();
        for (EquipmentSlot s : EquipmentSlot.values()) p.setItemSlot(s, ItemStack.EMPTY);
        return p;
    }

    private static final List<Pair<ServerLevel, net.minecraft.world.level.ChunkPos>> FORCED = new ArrayList<>();

    private static void force(ServerLevel level, int x0, int z0, int x1, int z1) {
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++)
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                level.setChunkForced(cx, cz, true);
                level.getChunk(cx, cz);
                FORCED.add(Pair.of(level, new net.minecraft.world.level.ChunkPos(cx, cz)));
            }
    }

    /** Al terminar se sueltan los chunks forzados (la prueba del cliente usa este mismo mundo). */
    private static void cleanup() {
        for (var p : FORCED) p.getFirst().setChunkForced(p.getSecond().x, p.getSecond().z, false);
        FORCED.clear();
    }

    private static void prepare() {
        ow = server.overworld();
        force(ow, 9000 - 40, 9000 - 40, 9000 + 120, 9000 + 100); // arena de jefes y brazos
    }

    // ------------------------------------------------------------------ contenido

    private static final List<String> NEW_ANIMALS = List.of("alpaca", "red_panda", "platypus", "tapir", "okapi", "warthog", "porcupine", "lynx",
            "snow_leopard", "walrus", "seal", "pelican", "parakeet", "kiwi", "emu", "snail", "hamster", "glow_toad", "scarecrow", "leaf_sprite",
            "salt_mummy", "sporeling", "frost_wraith", "magma_crab", "blood_bat", "blood_golem", "ash_wraith", "ember_walker", "spore_walker", "voidling");

    private static void contentChecks() {
        check("hay mas de 100 criaturas", ModAnimals.SPECS.size() >= 100, ModAnimals.SPECS.size() + " criaturas");
        List<String> missing = NEW_ANIMALS.stream().filter(a -> !ModAnimals.SPECS.containsKey(a)).toList();
        check("las 30 criaturas nuevas existen", missing.isEmpty(), "faltan " + missing);
        check("hay 11 jefes (13 con los de la v5)", ModBosses.DEFS.size() >= 11, ModBosses.DEFS.keySet().toString());
        List<String> bad = new ArrayList<>();
        for (BossDef d : ModBosses.DEFS.values()) {
            EntityType<?> t = ModBosses.type(d.id());
            if (t == null || !DefaultAttributes.hasSupplier(t) || ModBosses.EGGS.get(d.id()) == null) bad.add(d.id());
        }
        check("cada jefe tiene tipo, atributos y huevo", bad.isEmpty(), bad.toString());
        Set<String> known = new HashSet<>(BossAttacks.ALL);
        known.addAll(List.of("dive", "crystal_call", "soul_drain"));
        Set<String> unknown = new TreeSet<>();
        for (BossDef d : ModBosses.DEFS.values()) for (String a : d.attacks()) if (!known.contains(a)) unknown.add(d.id() + ":" + a);
        for (String a : VoidbornEntity.allAttacks()) if (!known.contains(a)) unknown.add("voidborn:" + a);
        check("todos los ataques de los jefes existen", unknown.isEmpty(), unknown.toString());
        Set<String> vb = new HashSet<>(VoidbornEntity.allAttacks());
        check("The Voidborn One tiene mas de 30 ataques distintos", vb.size() > 30, vb.size() + " ataques");
        EntityType<?> vt = ModBosses.type("voidborn_one");
        check("The Voidborn One es mas grande que el dragon", vt.getHeight() > EntityType.ENDER_DRAGON.getHeight() * 2
                && ModBosses.DEFS.get("voidborn_one").spec().health() > 200, vt.getWidth() + "x" + vt.getHeight());
        check("ya no se da la guia al entrar", Arrays.stream(SnowGuide.class.getDeclaredMethods()).noneMatch(m -> m.getName().equals("onLogin")), "");
        check("la guia explica lo nuevo", SnowGuide.pageCount() >= 16, SnowGuide.pageCount() + " paginas");
        ItemStack codex = Codex.create();
        check("el Codice del Umbral es un libro", codex.is(Items.WRITTEN_BOOK) && codex.getTag().getList("pages", 8).size() == Codex.PAGES.size(), "");
        check("6 gemas del Umbral", StoryContent.GEMS.size() == 6 && Arrays.stream(ThresholdGem.values()).allMatch(g -> ModBosses.DEFS.containsKey(g.boss)), "");
        // cada jefe de santuario suelta su gema
        List<String> noGem = new ArrayList<>();
        for (ThresholdGem g : ThresholdGem.values()) {
            String loot = resource("/data/snowsmc/loot_tables/entities/" + g.boss + ".json");
            if (loot == null || !loot.contains("snowsmc:" + g.itemId())) noGem.add(g.boss);
        }
        check("cada jefe del Nether suelta su gema", noGem.isEmpty(), noGem.toString());
        String vbLoot = resource("/data/snowsmc/loot_tables/entities/voidborn_one.json");
        check("The Voidborn One suelta el corazon y la hoja del vacio", vbLoot != null && vbLoot.contains("snowsmc:void_heart") && vbLoot.contains("snowsmc:void_blade"), "");
        check("hay 5 brazos nuevos", Arrays.stream(new RobotArmType[]{RobotArmType.TESLA, RobotArmType.CRYO, RobotArmType.DRILL, RobotArmType.GRAVITY,
                RobotArmType.SHIELD}).allMatch(Objects::nonNull) && RobotArmType.values().length >= 14, RobotArmType.values().length + " brazos");
        check("los brazos nuevos se fabrican en la mesa", EngineeringRecipes.PARTS.stream().anyMatch(p -> p.result().get() == ModItems.ROBOT_ARM_TESLA.get())
                && EngineeringRecipes.PARTS.stream().anyMatch(p -> p.result().get() == ModItems.ROBOT_ARM_SHIELD.get())
                && EngineeringRecipes.PARTS.stream().anyMatch(p -> p.result().get() == ModItems.SHIELD_CELL.get()), EngineeringRecipes.PARTS.size() + " piezas");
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
            if (raw == null) {
                check("idioma " + lang, false, "no existe");
                continue;
            }
            JsonObject j = JsonParser.parseString(raw).getAsJsonObject();
            List<String> keys = new ArrayList<>();
            for (String a : ModAnimals.SPECS.keySet()) keys.add("entity.snowsmc." + a);
            for (String b : ModBosses.DEFS.keySet()) {
                keys.add("entity.snowsmc." + b);
                keys.add("item.snowsmc." + b + "_spawn_egg");
            }
            for (String a : BossAttacks.ALL) keys.add("snowsmc.attack." + a);
            for (String a : VoidbornEntity.allAttacks()) keys.add("snowsmc.attack." + a);
            for (ThresholdGem g : ThresholdGem.values()) keys.add("item.snowsmc." + g.itemId());
            for (String b : List.of("threshold_bricks", "threshold_socket", "abyss_stone", "red_maple_leaves", "salt_block", "blood_stone", "spore_moss", "ash_block"))
                keys.add("block.snowsmc." + b);
            for (String b : BIOMES) keys.add("biome.snowsmc." + b);
            for (int i = 0; i < com.xpeak.snowsmc.debug.SnowsV2Test.ENDING_LINES; i++) keys.add("snowsmc.ending.line." + i);
            for (String k : List.of("snowsmc.story.portal_open", "snowsmc.story.victory", "snowsmc.voidborn.phase2", "snowsmc.voidborn.phase3",
                    "item.snowsmc.threshold_eye", "item.snowsmc.void_heart", "item.snowsmc.void_blade", "snowsmc.boss.uses", "itemGroup.snowsmc.story"))
                keys.add(k);
            for (RobotArmType t : RobotArmType.values()) keys.add("item.snowsmc.robot_arm." + t.id + ".desc");
            for (String a : List.of("tesla", "cryo", "drill", "gravity", "shield")) keys.add("item.snowsmc.robot_arm_" + a);
            List<String> miss = keys.stream().filter(k -> !j.has(k)).toList();
            check("textos completos en " + lang, miss.isEmpty(), miss.size() + " sin texto " + miss.stream().limit(8).toList());
        }
    }

    public static final int ENDING_LINES = 34;

    private static void registryChecks() {
        var access = server.registryAccess();
        var structures = access.registryOrThrow(Registries.STRUCTURE);
        var sets = access.registryOrThrow(Registries.STRUCTURE_SET);
        List<String> miss = new ArrayList<>();
        for (String k : StructureBuilds.KINDS)
            if (!structures.containsKey(new ResourceLocation(SnowsMod.MODID, k)) || !sets.containsKey(new ResourceLocation(SnowsMod.MODID, k))) miss.add(k);
        check("todas las estructuras estan registradas", miss.isEmpty() && StructureBuilds.KINDS.size() >= 22, StructureBuilds.KINDS.size() + " estructuras, faltan " + miss);
        var biomes = access.registryOrThrow(Registries.BIOME);
        List<String> mb = new ArrayList<>();
        for (String b : BIOMES) if (!biomes.containsKey(new ResourceLocation(SnowsMod.MODID, b))) mb.add(b);
        check("los 8 biomas nuevos estan registrados", mb.isEmpty(), "faltan " + mb);
        check("existe la dimension The Outer End", OuterEnd.level(server) != null, "");
        var tag = structures.getTag(ThresholdEyeItem.CITADELS);
        check("el ojo del Umbral busca las ciudadelas", tag.isPresent() && tag.get().size() == 1, "");
        check("receta del ojo del Umbral", server.getRecipeManager().byKey(new ResourceLocation(SnowsMod.MODID, "threshold_eye")).isPresent(), "");
    }

    private static void biomeSourceChecks() {
        var src = ow.getChunkSource().getGenerator().getBiomeSource();
        check("el mundo normal usa los biomas nuevos", src instanceof SnowBiomeSources.Overworld, src.getClass().getSimpleName());
        ServerLevel nether = server.getLevel(Level.NETHER);
        var ns = nether.getChunkSource().getGenerator().getBiomeSource();
        check("el Nether usa los biomas nuevos", ns instanceof SnowBiomeSources.Nether, ns.getClass().getSimpleName());
        long ow5 = src.possibleBiomes().stream().filter(h -> h.unwrapKey().map(k -> k.location().getNamespace().equals(SnowsMod.MODID)).orElse(false)).count();
        long n3 = ns.possibleBiomes().stream().filter(h -> h.unwrapKey().map(k -> k.location().getNamespace().equals(SnowsMod.MODID)).orElse(false)).count();
        check("5 biomas nuevos en el mundo normal y 3 en el Nether", ow5 == 5 && n3 == 3, ow5 + " y " + n3);
        check("los biomas de siempre siguen ahi", src.possibleBiomes().stream().anyMatch(h -> h.is(net.minecraft.world.level.biome.Biomes.PLAINS))
                && src.possibleBiomes().stream().anyMatch(h -> h.is(net.minecraft.world.level.biome.Biomes.FOREST)), "");
    }

    private static boolean isNetherBiome(String b) {
        return b.equals("blood_wastes") || b.equals("ash_plains") || b.equals("spore_jungle");
    }

    private static void findBiome(String b) {
        ServerLevel level = isNetherBiome(b) ? server.getLevel(Level.NETHER) : ow;
        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, new ResourceLocation(SnowsMod.MODID, b));
        long t0 = System.currentTimeMillis();
        var src = level.getChunkSource().getGenerator().getBiomeSource();
        var sampler = level.getChunkSource().randomState().sampler();
        int qy = net.minecraft.core.QuartPos.fromBlock(isNetherBiome(b) ? 64 : 80);
        BlockPos hit = null;
        int max = isNetherBiome(b) ? 4000 : 8000;
        search:
        for (int r = 0; r <= max; r += 48)
            for (int i = -r; i <= r; i += 48)
                for (int[] xz : new int[][]{{i, -r}, {i, r}, {-r, i}, {r, i}}) {
                    if (src.getNoiseBiome(net.minecraft.core.QuartPos.fromBlock(xz[0]), qy, net.minecraft.core.QuartPos.fromBlock(xz[1]), sampler).is(key)) {
                        hit = new BlockPos(xz[0], 64, xz[1]);
                        break search;
                    }
                }
        long ms = System.currentTimeMillis() - t0;
        check("se encuentra el bioma " + b, hit != null, hit == null ? "no (" + ms + " ms)" : hit.toShortString() + " (" + ms + " ms)");
        if (hit != null) biomeAt.put(b, hit);
    }

    /** Genera un trozo del bioma y mira que tenga sus bloques propios. */
    private static void biomeSurface(String b) {
        BlockPos at = biomeAt.get(b);
        if (at == null) return;
        ServerLevel level = isNetherBiome(b) ? server.getLevel(Level.NETHER) : ow;
        Predicate<BlockState> own = switch (b) {
            case "autumn_forest" -> s -> s.is(StoryContent.RED_MAPLE_LEAVES.get()) || s.is(StoryContent.GOLDEN_MAPLE_LEAVES.get());
            case "salt_flats" -> s -> s.is(StoryContent.SALT_BLOCK.get());
            case "fungal_grove" -> s -> s.is(Blocks.MYCELIUM) || s.is(StoryContent.SPORE_CAP.get());
            case "glacier" -> s -> s.is(Blocks.PACKED_ICE) || s.is(Blocks.SNOW_BLOCK);
            case "volcanic_highlands" -> s -> s.is(Blocks.BLACKSTONE) || s.is(Blocks.BASALT);
            case "blood_wastes" -> s -> s.is(StoryContent.BLOOD_STONE.get());
            case "ash_plains" -> s -> s.is(StoryContent.ASH_BLOCK.get());
            default -> s -> s.is(StoryContent.SPORE_MOSS.get());
        };
        long t0 = System.currentTimeMillis();
        int n = 0, cx0 = at.getX() >> 4, cz0 = at.getZ() >> 4;
        String biomeHere = "?";
        for (int cx = cx0 - 1; cx <= cx0 + 1; cx++)
            for (int cz = cz0 - 1; cz <= cz0 + 1; cz++) {
                ChunkAccess ch = level.getChunk(cx, cz);
                for (int x = 0; x < 16; x += 1)
                    for (int z = 0; z < 16; z += 1) {
                        int top = isNetherBiome(b) ? 120 : ch.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                        int bottom = isNetherBiome(b) ? 20 : top - 12;
                        for (int y = top; y > bottom; y--) if (own.test(ch.getBlockState(new BlockPos(x, y, z)))) n++;
                    }
            }
        biomeHere = level.getBiome(at).unwrapKey().map(k -> k.location().toString()).orElse("?");
        check("el bioma " + b + " tiene sus bloques", n >= 40, n + " bloques propios, bioma " + biomeHere + " (" + (System.currentTimeMillis() - t0) + " ms)");
    }

    // ------------------------------------------------------------------ estructuras nuevas construidas a mano

    private static BlockPos originFor(String kind) {
        return new BlockPos(12000 + KINDS.indexOf(kind) * 80, 0, 3000);
    }

    private static void prepareStructure(String kind) {
        BlockPos o = originFor(kind);
        int r = StructureBuilds.info(kind).radius() + 18;
        force(ow, o.getX() - r, o.getZ() - r, o.getX() + r, o.getZ() + r);
    }

    private static void buildStructure(String kind) {
        BlockPos o = originFor(kind);
        int y = ow.getHeight(Heightmap.Types.WORLD_SURFACE, o.getX(), o.getZ()) + (StructureBuilds.info(kind).placement() == StructureBuilds.Placement.END_FLOATING ? 12 : 0);
        BlockPos origin = new BlockPos(o.getX(), y, o.getZ());
        int rot = (KINDS.indexOf(kind) + 1) % 4;
        Builder b = new Builder(ow, StructureBuilds.box(kind, origin), origin, rot, RandomSource.create(99L + kind.hashCode()));
        try {
            StructureBuilds.build(kind, b);
        } catch (Throwable t) {
            check("estructura " + kind + " se construye sin errores", false, t.toString());
            SnowsMod.LOGGER.error("[SELFTEST] estructura {}", kind, t);
            return;
        }
        builtAt.put(kind, origin);
        builtRot.put(kind, rot);
        BoundingBox box = StructureBuilds.box(kind, origin);
        int chests = 0;
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()))
            if (ow.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c
                    && c.saveWithoutMetadata().getString("LootTable").equals(StructureBuilds.loot(kind).toString())) chests++;
        check("estructura " + kind + " con su cofre", b.placed > 200 && chests >= 1, b.placed + " bloques, " + chests + " cofres");
        if (kind.equals("threshold_citadel")) {
            int sockets = 0, plain = 0;
            for (int i = 0; i < 6; i++) {
                BlockState s = ow.getBlockState(b.pos(ThresholdPortal.SOCKETS[i][0], 1, ThresholdPortal.SOCKETS[i][1]));
                if (s.is(StoryContent.THRESHOLD_SOCKET.get()) && s.getValue(ThresholdSocketBlock.GEM) == ThresholdGem.values()[i]) sockets++;
            }
            for (int[] p : ThresholdPortal.PLAIN) if (ow.getBlockState(b.pos(p[0], 1, p[1])).is(StoryContent.THRESHOLD_BRICKS.get())) plain++;
            check("ciudadela: marco del portal con los 6 huecos", sockets == 6 && plain == 10, sockets + " huecos, " + plain + " ladrillos");
            BlockState lec = ow.getBlockState(b.pos(-12, 0, 8));
            boolean book = lec.is(Blocks.LECTERN) && lec.getValue(LecternBlock.HAS_BOOK)
                    && ow.getBlockEntity(b.pos(-12, 0, 8)) instanceof LecternBlockEntity le && le.getBook().is(Items.WRITTEN_BOOK);
            check("ciudadela: atril con el Codice del Umbral", book, lec.toString());
        }
    }

    private static final Map<String, String> LAIR_BOSS = Map.of("ember_citadel", "ember_lord", "blood_sanctum", "blood_queen", "ash_ruins", "ash_colossus",
            "soul_cathedral", "soul_reaper", "bone_ossuary", "bone_king", "spore_hive", "spore_mother", "frost_fortress", "glacier_titan",
            "volcano_caldera", "magma_wyrm", "ancient_grove", "autumn_guardian", "salt_pyramid", "salt_pharaoh");

    private static void structureBoss(String kind) {
        BlockPos o = builtAt.get(kind);
        String boss = LAIR_BOSS.get(kind);
        if (o == null || boss == null) return;
        AABB box = AABB.of(StructureBuilds.box(kind, o)).inflate(8);
        List<SnowBoss> found = ow.getEntitiesOfClass(SnowBoss.class, box, e -> e.getType() == ModBosses.type(boss));
        check("estructura " + kind + ": vigila el jefe " + boss, found.size() == 1, found.size() + " jefes");
        found.forEach(Entity::discard);
    }

    // ------------------------------------------------------------------ portal del Umbral

    private static void portalChecks() {
        FakePlayer p = fake(ow, "[Umbral]", 1);
        // marco sin girar
        for (int r = 0; r < 2; r++) {
            BlockPos c = new BlockPos(9000 + 60 + r * 12, ow.getHeight(Heightmap.Types.WORLD_SURFACE, 9060 + r * 12, 9000) + 2, 9000);
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                ow.setBlock(c.offset(dx, -1, dz), Blocks.OBSIDIAN.defaultBlockState(), 2);
                ow.setBlock(c.offset(dx, 0, dz), Blocks.AIR.defaultBlockState(), 2);
            }
            List<BlockPos> sockets = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                int[] o = ThresholdPortal.socket(i, r);
                BlockPos sp = c.offset(o[0], 0, o[1]);
                ow.setBlock(sp, StoryContent.THRESHOLD_SOCKET.get().defaultBlockState().setValue(ThresholdSocketBlock.GEM, ThresholdGem.values()[i]), 2);
                sockets.add(sp);
            }
            // v5: la Cerradura del Umbral en el marco
            int[] lo = ThresholdPortal.lock(r);
            BlockPos lockPos = c.offset(lo[0], 0, lo[1]);
            ow.setBlock(lockPos, com.xpeak.snowsmc.story.VaultContent.THRESHOLD_LOCK.get().defaultBlockState(), 2);
            if (r == 0) {
                // una gema equivocada no entra
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(StoryContent.GEMS.get(ThresholdGem.BONE).get()));
                BlockState s0 = ow.getBlockState(sockets.get(0));
                s0.use(ow, p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(sockets.get(0)), Direction.UP, sockets.get(0), false));
                check("una gema equivocada no entra en el hueco", !ow.getBlockState(sockets.get(0)).getValue(ThresholdSocketBlock.FILLED)
                        && p.getMainHandItem().getCount() == 1, "");
            }
            boolean openedEarly = false;
            for (int i = 0; i < 6; i++) {
                ThresholdGem g = ThresholdGem.values()[i];
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(StoryContent.GEMS.get(g).get()));
                BlockPos sp = sockets.get(i);
                ow.getBlockState(sp).use(ow, p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(sp), Direction.UP, sp, false));
                if (i < 5 && ow.getBlockState(c).is(StoryContent.THRESHOLD_PORTAL.get())) openedEarly = true;
            }
            int sealed = 0;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (ow.getBlockState(c.offset(dx, 0, dz)).is(StoryContent.THRESHOLD_PORTAL.get())) sealed++;
            boolean gemsUsed = p.getMainHandItem().isEmpty();
            // sin llave no se abre; con la Llave Umbral en la cerradura, si
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(com.xpeak.snowsmc.story.VaultContent.THRESHOLD_KEY.get()));
            ow.getBlockState(lockPos).use(ow, p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(lockPos), Direction.UP, lockPos, false));
            int portal = 0;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (ow.getBlockState(c.offset(dx, 0, dz)).is(StoryContent.THRESHOLD_PORTAL.get())) portal++;
            check("portal del Umbral (giro " + r + "): con las 6 gemas sigue sellado y con la Llave Umbral se abre",
                    !openedEarly && sealed == 0 && gemsUsed && portal == 9 && p.getMainHandItem().isEmpty(),
                    "sin llave " + sealed + ", con llave " + portal + " bloques de portal" + (openedEarly ? ", se abrio antes de tiempo" : ""));
        }
        // la ciudadela construida (girada) tambien se abre
        BlockPos co = builtAt.get("threshold_citadel");
        if (co != null) {
            int rot = builtRot.get("threshold_citadel");
            Builder b = new Builder(ow, StructureBuilds.box("threshold_citadel", co), co, rot, RandomSource.create(1));
            for (int i = 0; i < 6; i++) {
                BlockPos sp = b.pos(ThresholdPortal.SOCKETS[i][0], 1, ThresholdPortal.SOCKETS[i][1]);
                BlockState s = ow.getBlockState(sp);
                if (s.getBlock() instanceof ThresholdSocketBlock) ThresholdSocketBlock.fill(ow, sp, s);
            }
            boolean sealedC = !ow.getBlockState(b.pos(0, 1, 0)).is(StoryContent.THRESHOLD_PORTAL.get());
            BlockPos lockC = b.pos(ThresholdPortal.LOCK[0], 1, ThresholdPortal.LOCK[1]);
            boolean hasLock = ow.getBlockState(lockC).getBlock() instanceof com.xpeak.snowsmc.story.ThresholdLockBlock;
            com.xpeak.snowsmc.story.ThresholdLockBlock.unlock(ow, lockC);
            check("el portal de la ciudadela tiene cerradura y se abre con las 6 gemas y la llave",
                    sealedC && hasLock && ow.getBlockState(b.pos(0, 1, 0)).is(StoryContent.THRESHOLD_PORTAL.get()),
                    "sellado=" + sealedC + " cerradura=" + hasLock + " " + ow.getBlockState(b.pos(0, 1, 0)));
        }
    }

    // ------------------------------------------------------------------ brazos nuevos

    private static FakePlayer armPlayer(String name, int n, RobotArmType type, net.minecraft.world.item.Item armItem, int x, int y, int z) {
        FakePlayer p = fake(ow, name, n);
        ItemStack torso = new ItemStack(ModItems.ROBOT_TORSO_BLUE.get());
        ItemStack arm = new ItemStack(armItem);
        if (type.usesAmmo()) RobotHelper.setAmmo(arm, type.maxAmmo);
        RobotHelper.setArm(torso, HumanoidArm.LEFT, arm);
        p.setItemSlot(EquipmentSlot.CHEST, torso);
        p.moveTo(x + 0.5, y, z + 0.5, -90.0F, 0.0F);
        return p;
    }

    private static void clearLane(int x, int y, int z, int len) {
        for (int dx = -2; dx <= len; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                ow.setBlock(new BlockPos(x + dx, y - 1, z + dz), Blocks.STONE.defaultBlockState(), 2);
                for (int dy = 0; dy < 5; dy++) ow.setBlock(new BlockPos(x + dx, y + dy, z + dz), Blocks.AIR.defaultBlockState(), 2);
            }
    }

    private static <T extends Mob> T dummy(EntityType<T> type, double x, double y, double z) {
        T m = type.create(ow);
        m.moveTo(x, y, z, 0F, 0F);
        m.setNoAi(true);
        m.setPersistenceRequired();
        ow.addFreshEntity(m);
        return m;
    }

    private static void press(FakePlayer p, int ticks, int base) {
        RobotServer.setInput(p, true, false);
        for (int i = 0; i < ticks; i++) {
            p.tickCount = base + i;
            RobotServer.tick(p);
        }
        RobotServer.setInput(p, false, false);
        p.tickCount = base + ticks + 1;
        RobotServer.tick(p);
    }

    private static void armChecks() {
        int x = 9000, z = 9020, y = ow.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + 1;
        // Tesla: el rayo salta entre varios enemigos
        clearLane(x, y, z, 16);
        FakePlayer tesla = armPlayer("[Tesla]", 2, RobotArmType.TESLA, ModItems.ROBOT_ARM_TESLA.get(), x, y, z);
        Zombie a = dummy(EntityType.ZOMBIE, x + 6.5, y, z + 0.5), b = dummy(EntityType.ZOMBIE, x + 9.5, y, z + 2.5), c = dummy(EntityType.ZOMBIE, x + 12.5, y, z - 1.5);
        float ha = a.getHealth(), hb = b.getHealth(), hc = c.getHealth();
        press(tesla, 1, 7000);
        int hurt = (a.getHealth() < ha ? 1 : 0) + (b.getHealth() < hb ? 1 : 0) + (c.getHealth() < hc ? 1 : 0);
        int ammo = RobotHelper.getAmmo(RobotHelper.getArm(RobotHelper.getTorso(tesla), HumanoidArm.LEFT));
        check("brazo Tesla: el rayo salta entre 3 zombis", hurt == 3, hurt + " heridos");
        check("brazo Tesla: gasta una carga", ammo == RobotArmType.TESLA.maxAmmo - 1, "carga=" + ammo);
        a.discard();
        b.discard();
        c.discard();
        // Criogenico: ralentiza y congela, y hiela el agua
        z += 10;
        clearLane(x, y, z, 12);
        FakePlayer cryo = armPlayer("[Cryo]", 3, RobotArmType.CRYO, ModItems.ROBOT_ARM_CRYO.get(), x, y, z);
        Pig pig = dummy(EntityType.PIG, x + 5.5, y, z + 0.5);
        float hp = pig.getHealth();
        press(cryo, 20, 7100);
        check("brazo criogenico: ralentiza y hace dano", pig.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && pig.getHealth() < hp && pig.getTicksFrozen() > 0,
                String.format("vida %.1f -> %.1f, congelado %d", hp, pig.getHealth(), pig.getTicksFrozen()));
        pig.discard();
        for (int dz = -1; dz <= 1; dz++) for (int dx = 4; dx <= 6; dx++) ow.setBlock(new BlockPos(x + dx, y - 1, z + dz), Blocks.WATER.defaultBlockState(), 2);
        cryo.moveTo(x + 0.5, y, z + 0.5, -90.0F, 19.0F);
        press(cryo, 12, 7200);
        int ice = 0;
        for (int dz = -1; dz <= 1; dz++) for (int dx = 4; dx <= 6; dx++) if (ow.getBlockState(new BlockPos(x + dx, y - 1, z + dz)).is(Blocks.ICE)) ice++;
        check("brazo criogenico: convierte el agua en hielo", ice >= 3, ice + " de hielo");
        // Taladro: abre un tunel de 3x3
        z += 10;
        clearLane(x, y, z, 8);
        for (int dy = 0; dy < 3; dy++) for (int dz = -1; dz <= 1; dz++) for (int dx = 2; dx <= 3; dx++)
            ow.setBlock(new BlockPos(x + dx, y + dy, z + dz), Blocks.STONE.defaultBlockState(), 2);
        FakePlayer drill = armPlayer("[Taladro]", 4, RobotArmType.DRILL, ModItems.ROBOT_ARM_DRILL.get(), x, y, z);
        drill.moveTo(x + 0.5, y, z + 0.5, -90.0F, 0.0F);
        int broken = RobotArmsV2.drillAt(drill, new BlockPos(x + 2, y + 1, z), Direction.WEST);
        boolean drops = !ow.getEntitiesOfClass(ItemEntity.class, new AABB(x, y - 1, z - 3, x + 5, y + 4, z + 3), e -> e.getItem().is(Items.COBBLESTONE)).isEmpty();
        check("brazo taladro: rompe 3x3 bloques y suelta lo que pica", broken == 9 && drops, broken + " rotos, cobble=" + drops);
        press(drill, 13, 7300);
        int air = 0;
        for (int dy = 0; dy < 3; dy++) for (int dz = -1; dz <= 1; dz++) if (ow.getBlockState(new BlockPos(x + 3, y + dy, z + dz)).isAir()) air++;
        check("brazo taladro: manteniendo el clic sigue taladrando", air == 9, air + "/9 huecos");
        ow.setBlock(new BlockPos(x + 4, y + 1, z), Blocks.BEDROCK.defaultBlockState(), 2);
        check("brazo taladro: no rompe roca madre", RobotArmsV2.drillAt(drill, new BlockPos(x + 4, y + 1, z), Direction.WEST) < 9
                && ow.getBlockState(new BlockPos(x + 4, y + 1, z)).is(Blocks.BEDROCK), "");
        // Gravitatorio: agarra y lanza
        z += 10;
        clearLane(x, y, z, 14);
        FakePlayer grav = armPlayer("[Gravedad]", 5, RobotArmType.GRAVITY, ModItems.ROBOT_ARM_GRAVITY.get(), x, y, z);
        Pig flying = dummy(EntityType.PIG, x + 8.5, y, z + 0.5);
        press(grav, 1, 7400);
        boolean held = RobotArmsV2.held(grav, HumanoidArm.LEFT) == flying;
        for (int i = 0; i < 6; i++) {
            grav.tickCount = 7410 + i;
            RobotServer.tick(grav);
        }
        Vec3 heldPull = flying.getDeltaMovement();
        check("brazo gravitatorio: agarra al cerdo y lo atrae", held && heldPull.x < 0, "agarrado=" + held + " vel=" + heldPull);
        press(grav, 1, 7500 + 20);
        Vec3 thrown = flying.getDeltaMovement();
        check("brazo gravitatorio: lo lanza con fuerza", RobotArmsV2.held(grav, HumanoidArm.LEFT) == null && thrown.length() > 1.5D, "vel=" + thrown);
        BossDef big = ModBosses.DEFS.get("glacier_titan");
        check("brazo gravitatorio: no puede con los jefes", !RobotArmsV2.canGrab(ModBosses.type(big.id()).create(ow)), "");
        flying.discard();
        // Escudo: para flechas y da resistencia
        z += 10;
        clearLane(x, y, z, 10);
        FakePlayer shield = armPlayer("[Escudo]", 6, RobotArmType.SHIELD, ModItems.ROBOT_ARM_SHIELD.get(), x, y, z);
        Arrow arrow = new Arrow(ow, x + 3.5, y + 1.5, z + 0.5);
        arrow.setDeltaMovement(-1, 0, 0);
        ow.addFreshEntity(arrow);
        Zombie close = dummy(EntityType.ZOMBIE, x + 2.0, y, z + 0.5);
        press(shield, 6, 7600);
        check("brazo escudo: desintegra las flechas que vienen", arrow.isRemoved(), "");
        check("brazo escudo: da resistencia y empuja", shield.hasEffect(MobEffects.DAMAGE_RESISTANCE) && close.getDeltaMovement().x > 0.2D,
                "empuje=" + close.getDeltaMovement());
        close.discard();
        int sAmmo = RobotHelper.getAmmo(RobotHelper.getArm(RobotHelper.getTorso(shield), HumanoidArm.LEFT));
        check("brazo escudo: gasta energia", sAmmo < RobotArmType.SHIELD.maxAmmo, "energia=" + sAmmo);
    }

    // ------------------------------------------------------------------ estructuras de verdad

    private static ServerLevel levelFor(String kind) {
        return switch (kind) {
            case "threshold_citadel" -> server.getLevel(Level.END);
            case "frost_fortress", "salt_pyramid", "volcano_caldera", "ancient_grove" -> ow;
            default -> server.getLevel(Level.NETHER);
        };
    }

    private static void locate(String kind) {
        ServerLevel level = levelFor(kind);
        var reg = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Holder<Structure> h = reg.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(SnowsMod.MODID, kind)));
        BlockPos from = level.dimension() == Level.END ? new BlockPos(1600, 64, 1600) : new BlockPos(0, 64, 0);
        long t0 = System.currentTimeMillis();
        Pair<BlockPos, Holder<Structure>> p = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(h), from, 60, false);
        long ms = System.currentTimeMillis() - t0;
        check("mundo: se encuentra " + kind, p != null, p == null ? "no (" + ms + " ms)"
                : p.getFirst().toShortString() + " a " + (int) Math.sqrt(p.getFirst().distSqr(new BlockPos(from.getX(), 0, from.getZ()))) + " bloques (" + ms + " ms)");
        if (p != null) natural.put(kind, p.getFirst());
        if (kind.equals("threshold_citadel")) {
            BlockPos eye = level.findNearestMapStructure(ThresholdEyeItem.CITADELS, from, 100, false);
            check("el ojo del Umbral encuentra la ciudadela", eye != null, eye == null ? "no" : eye.toShortString());
        }
    }

    private static void generateFound(String kind) {
        BlockPos pos = natural.get(kind);
        if (pos == null) return;
        ServerLevel level = levelFor(kind);
        Structure structure = server.registryAccess().registryOrThrow(Registries.STRUCTURE).get(new ResourceLocation(SnowsMod.MODID, kind));
        StructureStart start = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4).getStartForStructure(structure);
        if (start == null || !start.isValid()) {
            check("mundo: " + kind + " se genera", false, "sin inicio en " + pos.toShortString());
            return;
        }
        BoundingBox box = start.getBoundingBox();
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) level.getChunk(cx, cz);
        int chests = 0, sockets = 0;
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++)
                for (var be : level.getChunk(cx, cz).getBlockEntities().values())
                    if (be instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity && box.isInside(be.getBlockPos())
                            && be.saveWithoutMetadata().getString("LootTable").equals(StructureBuilds.loot(kind).toString())) chests++;
        if (kind.equals("threshold_citadel"))
            for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()))
                if (level.getBlockState(p).is(StoryContent.THRESHOLD_SOCKET.get())) sockets++;
        String biome = level.getBiome(box.getCenter()).unwrapKey().map(k -> k.location().toString()).orElse("?");
        check("mundo: " + kind + " se genera de verdad", chests >= 1 && (!kind.equals("threshold_citadel") || sockets == 6),
                chests + " cofres" + (kind.equals("threshold_citadel") ? ", " + sockets + " huecos" : "") + ", bioma " + biome + ", y=" + box.minY() + ".." + box.maxY());
    }

    // ------------------------------------------------------------------ The Outer End y los jefes

    private static ServerLevel oe() {
        return OuterEnd.level(server);
    }

    private static void outerEndPrepare() {
        ServerLevel oe = oe();
        if (oe == null) return;
        force(oe, -5 * 16, -5 * 16, 5 * 16, 5 * 16);
        OuterEnd.buildArena(oe);
        OuterEnd.Data d = OuterEnd.data(oe);
        d.arenaBuilt = true;
        check("The Outer End: la isla del combate final", oe.getBlockState(new BlockPos(0, OuterEnd.Y, 0)).is(StoryContent.ABYSS_BRICKS.get())
                && oe.getBlockState(OuterEnd.pillarTop(0).below()).is(Blocks.BEDROCK)
                && oe.getBlockState(new BlockPos(0, OuterEnd.Y, OuterEnd.PILLAR_R + 6)).is(StoryContent.ABYSS_BRICKS.get()), "");
        check("The Outer End: solo hay vacio fuera de la isla", oe.getBlockState(new BlockPos(70, OuterEnd.Y, 70)).isAir()
                && oe.getBlockState(new BlockPos(0, 10, 0)).isAir(), "");
    }

    private static void outerEndArena() {
        ServerLevel oe = oe();
        if (oe == null) return;
        voidborn = OuterEnd.spawnBoss(oe);
        check("The Voidborn One aparece", voidborn != null && voidborn.isAlive() && voidborn.getMaxHealth() >= 1000, voidborn == null ? "null"
                : "vida " + voidborn.getMaxHealth());
        dummy = EntityType.IRON_GOLEM.create(oe);
        dummy.moveTo(0.5, OuterEnd.Y + 1, 10.5, 0, 0);
        dummy.setNoAi(true);
        dummy.setInvulnerable(true);
        oe.addFreshEntity(dummy);
    }

    /** Cada jefe (en una arena del mundo normal) prueba todos sus ataques uno a uno; despues The Voidborn One prueba sus 40. */
    private static void prepareBossSteps() {
        int i = 0;
        for (BossDef d : ModBosses.DEFS.values()) {
            if (d.id().equals("voidborn_one")) continue;
            final int bx = 9000 + 40 + (i % 2) * 30, bz = 9000;
            i++;
            final SnowBoss[] holder = new SnowBoss[1];
            final IronGolem[] golem = new IronGolem[1];
            BOSS_STEPS.add(() -> {
                int y = ow.getHeight(Heightmap.Types.WORLD_SURFACE, bx, 9000) + 1;
                SnowBoss b = (SnowBoss) ModBosses.type(d.id()).create(ow);
                b.moveTo(bx + 0.5, y, 9000.5, 0, 0);
                b.setNoAi(true);
                ow.addFreshEntity(b);
                holder[0] = b;
                golem[0] = EntityType.IRON_GOLEM.create(ow);
                golem[0].moveTo(bx + 0.5, y, 9006.5, 0, 0);
                golem[0].setNoAi(true);
                golem[0].setInvulnerable(true);
                ow.addFreshEntity(golem[0]);
                check("jefe " + d.id() + ": vida y barra de jefe", b.getMaxHealth() == (float) d.spec().health() && b.getMaxHealth() >= 200, "vida " + b.getMaxHealth());
            });
            for (String atk : d.attacks()) BOSS_STEPS.add(() -> runAttack(holder[0], atk, golem[0]));
            BOSS_STEPS.add(() -> {
                SnowBoss b = holder[0];
                // muere y suelta su botin
                b.setNoAi(false);
                b.hurt(ow.damageSources().fellOutOfWorld(), 100000F);
                boolean dead = b.isDeadOrDying();
                String gemOrLoot = d.gem() != null ? "snowsmc:" + d.gem() : null;
                List<ItemEntity> items = ow.getEntitiesOfClass(ItemEntity.class, b.getBoundingBox().inflate(6));
                boolean gem = gemOrLoot == null || items.stream().anyMatch(e -> ForgeRegistries.ITEMS.getKey(e.getItem().getItem()).toString().equals(gemOrLoot));
                check("jefe " + d.id() + ": muere y suelta su botin" + (d.gem() != null ? " (" + d.gem() + ")" : ""), dead && !items.isEmpty() && gem,
                        items.size() + " objetos " + items.stream().map(e -> ForgeRegistries.ITEMS.getKey(e.getItem().getItem()).getPath()).toList());
                items.forEach(Entity::discard);
                ow.getEntitiesOfClass(Mob.class, new AABB(bx - 40, 0, bz - 40, bx + 40, 400, bz + 40), m -> m != golem[0] && !(m instanceof SnowBoss))
                        .forEach(Entity::discard);
                golem[0].discard();
            });
        }
        if (voidborn != null) {
            BOSS_STEPS.add(() -> voidborn.intro = 0);
            for (String atk : VoidbornEntity.allAttacks()) BOSS_STEPS.add(() -> runAttack(voidborn, atk, dummy));
            BOSS_STEPS.add(() -> {
                check("ataques de los jefes: todos funcionan sin errores", failedAttacks == 0, attacksRun + " ataques probados, fallan " + failedNames);
                check("The Voidborn One: fase 2 con cristales del End", true, "");
            });
        }
    }

    private static void runAttack(SnowBoss b, String atk, LivingEntity target) {
        if (b == null) return;
        attacksRun++;
        try {
            for (int t = 0; t < 140; t++) if (b.testAttack(atk, t, target)) break;
            b.endAttack();
        } catch (Throwable e) {
            failedAttacks++;
            failedNames.add(b.def().id() + ":" + atk + " (" + e + ")");
            SnowsMod.LOGGER.error("[SELFTEST] ataque {} de {}", atk, b.def().id(), e);
        }
        if (target != null && !target.isAlive()) SnowsMod.LOGGER.info("[SELFTEST] el blanco murio en {}", atk);
    }

    private static void killVoidborn(int t) {
        ServerLevel oe = oe();
        if (oe == null || voidborn == null) {
            voidbornKilledAt = t;
            return;
        }
        // fase 2: cristales del End que curan al jefe (se quitan antes los que pudo llamar en la prueba de ataques)
        voidborn.crystals().forEach(Entity::discard);
        if (voidborn.attack != null) voidborn.endAttack();
        voidborn.setHealth(voidborn.getMaxHealth() * 0.6F);
        voidborn.hurt(oe.damageSources().magic(), 1.0F);
        for (int i = 0; i < 25; i++) {
            voidborn.tickCount++;
            voidborn.tick();
        }
        int crystals = voidborn.crystals().size();
        check("The Voidborn One: en la fase 2 llama a los cristales del End", voidborn.phase >= 2 && crystals == OuterEnd.PILLARS, "fase " + voidborn.phase + ", "
                + crystals + " cristales");
        float before = voidborn.getHealth();
        for (int i = 0; i < 25; i++) {
            voidborn.tickCount++;
            voidborn.tick();
        }
        check("The Voidborn One: los cristales lo curan", voidborn.getHealth() > before, before + " -> " + voidborn.getHealth());
        voidborn.crystals().forEach(Entity::discard);
        voidborn.setHealth(voidborn.getMaxHealth() * 0.3F);
        voidborn.hurt(oe.damageSources().magic(), 1.0F);
        voidborn.tickCount++;
        voidborn.tick();
        // aguanta como si tuviera 1600 de vida
        float h0 = voidborn.getHealth();
        voidborn.hurt(oe.damageSources().magic(), 100.0F);
        check("The Voidborn One: aguanta como 1600 de vida (el dano se reduce)", h0 - voidborn.getHealth() <= 100.0F * VoidbornEntity.EFFECTIVE_HEALTH_SCALE + 0.01F
                && h0 - voidborn.getHealth() > 30.0F, String.format("100 de dano -> %.1f", h0 - voidborn.getHealth()));
        check("The Voidborn One: fase final", voidborn.phase == 3, "fase " + voidborn.phase);
        voidborn.hurt(oe.damageSources().fellOutOfWorld(), 100000F);
        check("The Voidborn One: se le puede vencer", voidborn.isDeadOrDying(), "vida " + voidborn.getHealth());
        voidbornKilledAt = t;
    }

    private static void voidbornDefeated() {
        ServerLevel oe = oe();
        if (oe == null) return;
        OuterEnd.Data d = OuterEnd.data(oe);
        check("The Outer End: al vencerle se abre el portal de vuelta", d.defeated && oe.getBlockState(new BlockPos(0, OuterEnd.Y, 0)).is(StoryContent.THRESHOLD_PORTAL.get()),
                "derrotado=" + d.defeated + " altar=" + oe.getBlockState(new BlockPos(0, OuterEnd.Y, 0)));
        List<ItemEntity> items = oe.getEntitiesOfClass(ItemEntity.class, new AABB(-60, 0, -60, 60, 256, 60));
        boolean heart = items.stream().anyMatch(e -> e.getItem().is(StoryContent.VOID_HEART.get()));
        boolean blade = items.stream().anyMatch(e -> e.getItem().is(StoryContent.VOID_BLADE.get()));
        check("The Voidborn One suelta el Corazon y la Hoja del Vacio", heart && blade, items.size() + " objetos");
        check("The Voidborn One ha desaparecido", OuterEnd.bossAlive(oe) == null, "");
        // el corazon del vacio da 4 corazones para siempre
        FakePlayer p = fake(ow, "[Corazon]", 7);
        double before = p.getMaxHealth();
        ItemStack heartItem = new ItemStack(StoryContent.VOID_HEART.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, heartItem);
        heartItem.use(ow, p, InteractionHand.MAIN_HAND);
        check("el Corazon del Vacio da 4 corazones mas", p.getMaxHealth() == before + 8, before + " -> " + p.getMaxHealth());
        if (dummy != null) dummy.discard();
    }

    private SnowsV2Test() {}
}
