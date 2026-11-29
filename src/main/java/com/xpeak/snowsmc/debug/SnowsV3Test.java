package com.xpeak.snowsmc.debug;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.util.Pair;
import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.content.SnowGuide;
import com.xpeak.snowsmc.scene.SceneId;
import com.xpeak.snowsmc.scene.Scenes;
import com.xpeak.snowsmc.thirst.Thirst;
import com.xpeak.snowsmc.thirst.ThirstContent;
import com.xpeak.snowsmc.world.Builder;
import com.xpeak.snowsmc.world.StructureBuilds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import java.nio.charset.StandardCharsets;
import java.util.*;

/** Pruebas de Snow's MC+ v3: sed y bebidas, Camara de Pruebas y escenas (la parte del servidor). Empieza al acabar SnowsV2Test. */
public final class SnowsV3Test {
    private static final int LENGTH = 700;
    private static int start = -1;
    private static boolean done;
    private static MinecraftServer server;
    private static ServerLevel ow;
    private static BlockPos furnacePos;
    private static final Map<String, BlockPos> found = new HashMap<>();
    private static final String[] NATURAL = {"ancient_city", "nether_fortress", "trial_chamber"};

    public static boolean done() {
        return done;
    }

    private static void check(String name, boolean ok, String detail) {
        SelfTest.check("v3: " + name, ok, detail);
    }

    static void onTick(MinecraftServer srv, int tick) {
        if (done) return;
        if (start < 0) {
            if (!SnowsV2Test.done()) return;
            start = tick + 5;
        }
        int t = tick - start;
        if (t < 0) return;
        server = srv;
        ow = srv.overworld();
        try {
            if (t == 0) prepare();
            if (t == 2) thirstChecks();
            if (t == 4) drinkChecks();
            if (t == 6) recipeChecks();
            if (t == 8) startFurnace();
            if (t == 10) sceneLogic();
            if (t == 12) langChecks();
            if (t == 14) buildTrialChamber();
            if (t >= 20 && t < 20 + NATURAL.length) locate(NATURAL[t - 20]);
            if (t >= 30 && t < 30 + NATURAL.length) detect(NATURAL[t - 30]);
            if (t == 260) furnaceResult();
        } catch (Throwable e) {
            check("sin errores en el paso " + t, false, e.toString());
            SnowsMod.LOGGER.error("[SELFTEST] v3 paso {}", t, e);
        }
        if (t >= 262) {
            for (var p : forced) p.getFirst().setChunkForced(p.getSecond().x, p.getSecond().z, false);
            done = true;
        }
        if (t > LENGTH) done = true;
    }

    private static final List<Pair<ServerLevel, net.minecraft.world.level.ChunkPos>> forced = new ArrayList<>();

    private static void force(ServerLevel l, int x0, int z0, int x1, int z1) {
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++)
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                l.setChunkForced(cx, cz, true);
                l.getChunk(cx, cz);
                forced.add(Pair.of(l, new net.minecraft.world.level.ChunkPos(cx, cz)));
            }
    }

    private static FakePlayer fake(String name, int n) {
        FakePlayer p = FakePlayerFactory.get(ow, new GameProfile(UUID.fromString("00000000-0000-0000-0000-0000000004" + String.format("%02d", n)), name));
        p.getPersistentData().remove("SnowsThirst");
        p.getPersistentData().remove(Scenes.TAG);
        p.removeAllEffects();
        p.getInventory().clearContent();
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(0.0F);
        p.getFoodData().setExhaustion(0.0F);
        return p;
    }

    private static void prepare() {
        force(ow, 15000 - 32, 3000 - 32, 15000 + 32, 3000 + 32);
    }

    // ------------------------------------------------------------------ sed

    private static void thirstChecks() {
        FakePlayer p = fake("[Sed]", 1);
        check("la sed empieza llena", Thirst.get(p) == Thirst.MAX, "sed=" + Thirst.get(p));
        Thirst.set(p, 20, 0.0F);
        Thirst.update(p);
        // 8 de cansancio = 2 puntos de hambre; la sed tiene que bajar solo 1
        p.getFoodData().addExhaustion(8.01F);
        Thirst.update(p);
        for (int i = 0; i < 3; i++) {
            p.getFoodData().tick(p);
            Thirst.update(p);
        }
        int food = p.getFoodData().getFoodLevel();
        check("la sed baja la mitad de rapido que el hambre", Thirst.get(p) == 19 && food == 18, "hambre 20->" + food + ", sed 20->" + Thirst.get(p));
        p.getFoodData().addExhaustion(32.0F);
        Thirst.update(p);
        check("con mucho cansancio: 8 de hambre, 4 de sed", Thirst.get(p) == 15, "sed=" + Thirst.get(p));
        // comer no gasta sed
        p.getFoodData().eat(6, 0.6F);
        Thirst.update(p);
        check("comer no da sed", Thirst.get(p) == 15, "sed=" + Thirst.get(p));
        // el frescor se gasta antes que la sed
        Thirst.set(p, 20, 2.0F);
        p.getFoodData().setExhaustion(0.0F); // el cansancio de Minecraft tiene un tope de 40: se vacia antes
        Thirst.update(p);
        p.getFoodData().addExhaustion(16.0F);
        Thirst.update(p);
        check("el frescor se gasta antes que la sed", Thirst.get(p) == 20 && Thirst.quench(p) == 0.0F, "sed=" + Thirst.get(p) + " frescor=" + Thirst.quench(p));
        // sin agua hace dano
        Thirst.set(p, 0, 0.0F);
        p.setHealth(20.0F);
        int before = Thirst.damageTicks;
        for (int i = 0; i < 81; i++) Thirst.update(p);
        check("sin agua, la sed hace dano", Thirst.damageTicks == before + 1, (Thirst.damageTicks - before) + " golpes");
        // en creativo no baja
        Thirst.set(p, 20, 0.0F);
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        Thirst.update(p);
        p.getFoodData().addExhaustion(40.0F);
        Thirst.update(p);
        check("en creativo no da sed", Thirst.get(p) == 20, "sed=" + Thirst.get(p));
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        // morir llena la sed, cambiar de dimension no; las escenas vistas no se olvidan
        FakePlayer q = fake("[Sed2]", 2);
        Thirst.set(p, 7, 0.0F);
        Scenes.markSeen(p, SceneId.NETHER);
        Thirst.copyOnClone(p, q, true);
        boolean dead = Thirst.get(q) == 20 && Scenes.seen(q, SceneId.NETHER);
        q.getPersistentData().remove(Scenes.TAG);
        Thirst.copyOnClone(p, q, false);
        check("al morir la sed se llena y las escenas se recuerdan", dead, "");
        check("al volver del End se conserva la sed", Thirst.get(q) == 7 && Scenes.seen(q, SceneId.NETHER), "sed=" + Thirst.get(q));
    }

    private static void drinkChecks() {
        FakePlayer p = fake("[Beber]", 3);
        Thirst.set(p, 5, 0.0F);
        ItemStack water = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
        Thirst.onConsumed(p, water);
        check("un frasco de agua quita 3 de sed", Thirst.get(p) == 8, "sed=" + Thirst.get(p));
        Thirst.onConsumed(p, new ItemStack(Items.MILK_BUCKET));
        check("la leche quita 4 de sed", Thirst.get(p) == 12, "sed=" + Thirst.get(p));
        Thirst.set(p, 5, 0.0F);
        p.removeAllEffects();
        ItemStack pure = new ItemStack(ThirstContent.PURIFIED_WATER.get());
        ItemStack left = pure.finishUsingItem(ow, p);
        check("el agua purificada quita 6 de sed y deja el frasco", Thirst.get(p) == 11 && left.is(Items.GLASS_BOTTLE) && Thirst.quench(p) > 0,
                "sed=" + Thirst.get(p) + " queda " + left);
        check("el agua purificada no sienta mal", !p.hasEffect(MobEffects.HUNGER) && !p.hasEffect(MobEffects.CONFUSION), "");
        ItemStack energy = new ItemStack(ThirstContent.ENERGY_DRINK.get());
        energy.finishUsingItem(ow, p);
        var speed = p.getEffect(MobEffects.MOVEMENT_SPEED);
        check("la bebida energetica quita mas sed (10)", Thirst.get(p) == 20, "sed=" + Thirst.get(p));
        check("la bebida energetica da velocidad un rato", speed != null && speed.getAmplifier() >= 1 && speed.getDuration() >= 20 * 50,
                speed == null ? "sin efecto" : speed.getAmplifier() + " durante " + speed.getDuration() / 20 + " s");
        ItemStack fresh = new ItemStack(ThirstContent.PURIFIED_WATER.get()); // (la otra ya se ha bebido)
        check("las bebidas se beben (animacion de beber)", fresh.getUseAnimation() == net.minecraft.world.item.UseAnim.DRINK && fresh.getUseDuration() == 32, "");
    }

    private static void recipeChecks() {
        var rm = server.getRecipeManager();
        ItemStack water = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
        ItemStack awkward = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.AWKWARD);
        var smelt = rm.getRecipeFor(RecipeType.SMELTING, new SimpleContainer(water), ow);
        check("el frasco de agua se purifica en el horno", smelt.isPresent()
                && smelt.get().getResultItem(server.registryAccess()).is(ThirstContent.PURIFIED_WATER.get()), smelt.map(r -> r.getId().toString()).orElse("sin receta"));
        check("las pociones no se purifican", rm.getRecipeFor(RecipeType.SMELTING, new SimpleContainer(awkward), ow).isEmpty(), "");
        check("tambien en el ahumador y en la hoguera", rm.getRecipeFor(RecipeType.SMOKING, new SimpleContainer(water), ow).isPresent()
                && rm.getRecipeFor(RecipeType.CAMPFIRE_COOKING, new SimpleContainer(water), ow).isPresent(), "");
        var energy = rm.byKey(new ResourceLocation(SnowsMod.MODID, "energy_drink"));
        boolean ok = energy.isPresent() && energy.get().getResultItem(server.registryAccess()).is(ThirstContent.ENERGY_DRINK.get())
                && energy.get().getIngredients().size() == 2
                && energy.get().getIngredients().stream().anyMatch(i -> i.test(new ItemStack(Items.SUGAR)))
                && energy.get().getIngredients().stream().anyMatch(i -> i.test(new ItemStack(ThirstContent.PURIFIED_WATER.get())));
        check("bebida energetica = agua purificada + azucar", ok, "");
    }

    private static void startFurnace() {
        int x = 15000, z = 3000, y = ow.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        furnacePos = new BlockPos(x, y, z);
        ow.setBlock(furnacePos, Blocks.FURNACE.defaultBlockState(), 3);
        if (ow.getBlockEntity(furnacePos) instanceof FurnaceBlockEntity f) {
            f.setItem(0, PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER));
            f.setItem(1, new ItemStack(Items.COAL));
        }
    }

    private static void furnaceResult() {
        ItemStack out = ow.getBlockEntity(furnacePos) instanceof FurnaceBlockEntity f ? f.getItem(2) : ItemStack.EMPTY;
        check("un horno de verdad purifica el agua", out.is(ThirstContent.PURIFIED_WATER.get()), out.toString());
        ow.removeBlock(furnacePos, false);
    }

    // ------------------------------------------------------------------ escenas (logica del servidor)

    private static void sceneLogic() {
        FakePlayer p = fake("[Escenas]", 5);
        Scenes.reset(p);
        boolean was = Scenes.testEnabled;
        Scenes.testEnabled = true;
        Scenes.onArrive(p, Level.NETHER);
        check("al llegar al Nether la primera vez, toca su escena", Scenes.pending(p) == SceneId.NETHER, String.valueOf(Scenes.pending(p)));
        Scenes.reset(p);
        Scenes.play(p, SceneId.NETHER, 0, 64, 0);
        check("la escena queda vista", Scenes.seen(p, SceneId.NETHER), "");
        check("mientras ve la escena no recibe dano", !ForgeHooks.onPlayerAttack(p, ow.damageSources().generic(), 5.0F), "");
        Scenes.done(p);
        check("al terminar la escena vuelve a recibir dano", ForgeHooks.onPlayerAttack(p, ow.damageSources().generic(), 5.0F), "");
        Scenes.onArrive(p, Level.NETHER);
        check("la escena del Nether no se repite", Scenes.pending(p) == null, String.valueOf(Scenes.pending(p)));
        Scenes.onArrive(p, Level.END);
        check("al llegar al End, su escena", Scenes.pending(p) == SceneId.END, String.valueOf(Scenes.pending(p)));
        Scenes.reset(p);
        Scenes.onArrive(p, com.xpeak.snowsmc.story.OuterEnd.LEVEL);
        check("al llegar a The Outer End, su escena", Scenes.pending(p) == SceneId.OUTER_END, String.valueOf(Scenes.pending(p)));
        Scenes.reset(p);
        Scenes.onArrive(p, Level.OVERWORLD);
        check("volver al mundo normal no tiene escena", Scenes.pending(p) == null, "");
        Scenes.reset(p);
        Scenes.testEnabled = was;
        check("hay 6 escenas (y 6 mas de la v4)", SceneId.values().length >= 6, SceneId.values().length + " escenas");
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
            List<String> keys = new ArrayList<>(List.of("item.snowsmc.purified_water_bottle", "item.snowsmc.energy_drink", "death.attack.snowsmc.thirst",
                    "snowsmc.thirst.dirty", "snowsmc.scene.skip", "item.snowsmc.drink.thirst"));
            for (SceneId s : SceneId.values()) {
                keys.add("snowsmc.scene." + s.id + ".title");
                keys.add("snowsmc.scene." + s.id + ".subtitle");
                for (int i = 0; i < 3; i++) keys.add("snowsmc.scene." + s.id + ".line." + i);
            }
            List<String> miss = keys.stream().filter(k -> !j.has(k)).toList();
            check("textos de la v3 en " + lang, miss.isEmpty(), "faltan " + miss);
        }
        check("la guia explica la sed y las escenas", SnowGuide.pageCount() >= 20, SnowGuide.pageCount() + " paginas");
        check("el dano por sed existe", server.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).containsKey(Thirst.THIRST_DAMAGE), "");
    }

    // ------------------------------------------------------------------ Camara de Pruebas

    private static void buildTrialChamber() {
        BlockPos o = new BlockPos(15000, 40, 3000);
        Builder b = new Builder(ow, StructureBuilds.box("trial_chamber", o), o, 1, RandomSource.create(5));
        StructureBuilds.build("trial_chamber", b);
        BoundingBox box = StructureBuilds.box("trial_chamber", o);
        int chests = 0, spawners = 0;
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            var be = ow.getBlockEntity(p);
            if (be instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c
                    && c.saveWithoutMetadata().getString("LootTable").equals(StructureBuilds.loot("trial_chamber").toString())) chests++;
            if (be instanceof SpawnerBlockEntity) spawners++;
        }
        check("Camara de Pruebas: 4 generadores y tesoro", spawners == 4 && chests >= 4 && b.placed > 2000, spawners + " generadores, " + chests + " cofres, "
                + b.placed + " bloques");
        check("Camara de Pruebas: el atrio esta despejado", ow.getBlockState(b.pos(5, 1, 5)).isAir() && ow.getBlockState(b.pos(5, 5, -5)).isAir(), "");
    }

    private static ServerLevel levelOf(String kind) {
        return kind.equals("nether_fortress") ? server.getLevel(Level.NETHER) : ow;
    }

    private static Structure structureOf(String kind) {
        var reg = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        return switch (kind) {
            case "ancient_city" -> reg.get(BuiltinStructures.ANCIENT_CITY);
            case "nether_fortress" -> reg.get(BuiltinStructures.FORTRESS);
            default -> reg.get(Scenes.TRIAL_CHAMBER);
        };
    }

    private static void locate(String kind) {
        ServerLevel level = levelOf(kind);
        var reg = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Holder<Structure> h = reg.wrapAsHolder(structureOf(kind));
        long t0 = System.currentTimeMillis();
        Pair<BlockPos, Holder<Structure>> p = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(h),
                new BlockPos(0, 0, 0), 60, false);
        check("se encuentra " + kind, p != null, p == null ? "no" : p.getFirst().toShortString() + " (" + (System.currentTimeMillis() - t0) + " ms)");
        if (p != null) found.put(kind, p.getFirst());
    }

    /** Dentro de una pieza de la estructura, el servidor detecta que toca su escena. */
    private static void detect(String kind) {
        BlockPos pos = found.get(kind);
        if (pos == null) return;
        ServerLevel level = levelOf(kind);
        Structure s = structureOf(kind);
        StructureStart start = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4).getStartForStructure(s);
        if (start == null || !start.isValid()) {
            check("estructura " + kind + " generada", false, "sin inicio");
            return;
        }
        StructurePiece piece = start.getPieces().get(start.getPieces().size() / 2);
        BlockPos inside = piece.getBoundingBox().getCenter();
        SceneId got = Scenes.structureAt(level, inside);
        SceneId want = switch (kind) {
            case "ancient_city" -> SceneId.ANCIENT_CITY;
            case "nether_fortress" -> SceneId.NETHER_FORTRESS;
            default -> SceneId.TRIAL_CHAMBER;
        };
        check("dentro de " + kind + " toca su escena", got == want, "en " + inside.toShortString() + " -> " + got);
        check("fuera de " + kind + " no hay escena", Scenes.structureAt(level, inside.offset(0, 200, 0)) == null, "");
        if (kind.equals("trial_chamber")) {
            BoundingBox box = start.getBoundingBox();
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) level.getChunk(cx, cz);
            int spawners = 0;
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++)
                    for (var be : level.getChunk(cx, cz).getBlockEntities().values()) if (be instanceof SpawnerBlockEntity && box.isInside(be.getBlockPos())) spawners++;
            check("la Camara de Pruebas se genera de verdad bajo tierra", spawners == 4 && box.minY() < 0, spawners + " generadores, y=" + box.minY() + ".." + box.maxY());
        }
    }

    private SnowsV3Test() {}
}
