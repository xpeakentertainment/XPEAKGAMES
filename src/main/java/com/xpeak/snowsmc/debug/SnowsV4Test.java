package com.xpeak.snowsmc.debug;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.util.Pair;
import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.content.SnowGuide;
import com.xpeak.snowsmc.dialogue.Dialogues;
import com.xpeak.snowsmc.jetpack.Jetpack;
import com.xpeak.snowsmc.jetpack.JetpackContent;
import com.xpeak.snowsmc.jetpack.JetpackRecipe;
import com.xpeak.snowsmc.redstone.*;
import com.xpeak.snowsmc.registry.ModItems;
import com.xpeak.snowsmc.robot.EngineeringRecipes;
import com.xpeak.snowsmc.scene.SceneId;
import com.xpeak.snowsmc.scene.Scenes;
import com.xpeak.snowsmc.sky.*;
import com.xpeak.snowsmc.temperature.BodyTemp;
import com.xpeak.snowsmc.thirst.ThirstContent;
import com.xpeak.snowsmc.world.Builder;
import com.xpeak.snowsmc.world.StructureBuilds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.fml.ModList;

import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Pruebas de SnowMCPlus v4 (servidor): redstone nueva, temperatura, jetpack, dialogos, el cielo (dimension, islas, plataforma,
 * burbuja, angelanos, Iron Godlem), Sky Stairway, aldeas de nubes y escenas nuevas. Empieza al acabar SnowsV3Test.
 */
public final class SnowsV4Test {
    private static final int LENGTH = 900;
    private static int start = -1;
    private static boolean done;
    private static MinecraftServer server;
    private static ServerLevel ow, sky;
    private static final BlockPos B = new BlockPos(17000, 140, 3000);
    private static final List<Pair<ServerLevel, net.minecraft.world.level.ChunkPos>> forced = new ArrayList<>();

    public static boolean done() {
        return done;
    }

    private static void check(String name, boolean ok, String detail) {
        SelfTest.check("v4: " + name, ok, detail);
    }

    static void onTick(MinecraftServer srv, int tick) {
        if (done) return;
        if (start < 0) {
            if (!SnowsV3Test.done()) return;
            start = tick + 5;
        }
        int t = tick - start;
        if (t < 0) return;
        server = srv;
        ow = srv.overworld();
        sky = SkyRealm.level(srv);
        try {
            if (t == 0) prepare();
            if (t == 2) registryChecks();
            if (t == 3) langChecks();
            if (t == 4) temperatureChecks();
            if (t == 6) jetpackChecks();
            if (t == 8) dialogueChecks();
            redstone(t);
            if (t == 120) skyChecks();
            if (t == 122) npcChecks();
            if (t == 124) itemChecks();
            if (t == 130) buildStairway();
            if (t == 140) buildVillage();
            if (t == 150) locateStairway();
            if (t == 156) locateVillage();
            if (t == 160) sceneChecks();
            if (t == 330) bubbleResult();
        } catch (Throwable e) {
            check("sin errores en el paso " + t, false, e.toString());
            SnowsMod.LOGGER.error("[SELFTEST] v4 paso {}", t, e);
        }
        if (t >= 332) {
            for (var p : forced) p.getFirst().setChunkForced(p.getSecond().x, p.getSecond().z, false);
            ow.setWeatherParameters(12000, 0, false, false);
            ow.setRainLevel(0.0F);
            ow.setThunderLevel(0.0F);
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
        FakePlayer p = FakePlayerFactory.get(l, new GameProfile(UUID.fromString("00000000-0000-0000-0000-0000000005" + String.format("%02d", n)), name));
        for (String k : new String[]{"SnowsThirst", BodyTemp.TAG, Scenes.TAG, GodlemQuests.TAG, "SnowsJetGrant"}) p.getPersistentData().remove(k);
        p.removeAllEffects();
        p.getInventory().clearContent();
        for (EquipmentSlot s : EquipmentSlot.values()) p.setItemSlot(s, ItemStack.EMPTY);
        p.setShiftKeyDown(false);
        return p;
    }

    private static void prepare() {
        force(ow, B.getX() - 8, B.getZ() - 8, B.getX() + 72, B.getZ() + 56);
        // plataforma de piedra en el aire para los circuitos
        for (int x = -6; x <= 70; x++)
            for (int z = -6; z <= 54; z++) {
                ow.setBlock(B.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                for (int y = 0; y <= 4; y++) ow.setBlock(B.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
            }
        if (sky != null) {
            force(sky, -48, -48, 48, 48);
            force(sky, 4980, 4980, 5040, 5020);
            force(sky, 5970, 5970, 6030, 6030);
        }
        force(ow, 17300 - 20, 3000 - 20, 17300 + 20, 3000 + 20);
        ow.setWeatherParameters(12000, 0, false, false);
        ow.setRainLevel(0.0F);
        ow.setThunderLevel(0.0F);
        ow.setDayTime(6000);
    }

    // ------------------------------------------------------------------ registros, textos y nombre

    private static void registryChecks() {
        check("hay 24 bloques de redstone nuevos", RedstoneContent.BLOCKS.size() == 24, RedstoneContent.BLOCKS.size() + " bloques");
        check("el mod se llama SnowMCPlus", ModList.get().getModContainerById(SnowsMod.MODID).map(c -> c.getModInfo().getDisplayName()).orElse("").equals("SnowMCPlus"),
                ModList.get().getModContainerById(SnowsMod.MODID).map(c -> c.getModInfo().getDisplayName()).orElse("?"));
        check("existe la dimension del cielo", sky != null, "");
        var structs = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        check("existen la Sky Stairway y las aldeas de nubes", structs.containsKey(new ResourceLocation(SnowsMod.MODID, "sky_stairway"))
                && structs.containsKey(new ResourceLocation(SnowsMod.MODID, "sky_village")), "");
        check("hay 25 estructuras de codigo", StructureBuilds.KINDS.size() == 25, StructureBuilds.KINDS.size() + "");
        check("el dano por frio y por calor existe", server.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).containsKey(BodyTemp.HYPOTHERMIA)
                && server.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).containsKey(BodyTemp.HEATSTROKE), "");
        var rm = server.getRecipeManager();
        List<String> missing = new ArrayList<>();
        for (String b : RedstoneContent.BLOCKS.keySet())
            if (rm.byKey(new ResourceLocation(SnowsMod.MODID, b)).isEmpty()) missing.add(b);
        check("todos los bloques de redstone tienen receta", missing.isEmpty(), "sin receta: " + missing);
        check("la guia explica lo nuevo", SnowGuide.pageCount() >= 27, SnowGuide.pageCount() + " paginas");
        check("hay 12 escenas (o mas)", SceneId.values().length >= 12, SceneId.values().length + "");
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
            List<String> keys = new ArrayList<>(List.of("item.snowsmc.jetpack", "item.snowsmc.jetpack.desc", "item.snowsmc.robot.jetpack",
                    "snowsmc.temp.warn.cold1", "death.attack.snowsmc.hypothermia", "death.attack.snowsmc.heatstroke", "entity.snowsmc.angelano",
                    "entity.snowsmc.iron_godlem", "block.snowsmc.sky_gate", "snowsmc.sky.village_hint", "snowsmc.dialogue.option.trade",
                    "snowsmc.dialogue.option.bye", "snowsmc.dialogue.wandering_trader.greet.0", "snowsmc.dialogue.wandering_trader.trade",
                    "snowsmc.dialogue.wandering_trader.bye", "snowsmc.dialogue.angelano.greet.0", "snowsmc.dialogue.godlem.greet.0",
                    "itemGroup.snowsmc.redstone", "itemGroup.snowsmc.sky", "item.snowsmc.hot_chocolate"));
            for (String b : RedstoneContent.BLOCKS.keySet()) keys.add("block.snowsmc." + b);
            for (String p : List.of("armorer", "butcher", "cartographer", "cleric", "farmer", "fisherman", "fletcher", "leatherworker", "librarian", "mason",
                    "shepherd", "toolsmith", "weaponsmith", "none", "nitwit", "mineralogist", "jeweler", "zookeeper", "herbalist"))
                for (int i = 0; i < 3; i++) keys.add("snowsmc.dialogue.villager." + p + ".greet." + i);
            for (int i = 0; i < GodlemQuests.QUESTS.size(); i++) {
                keys.add("snowsmc.dialogue.godlem.quest." + i);
                keys.add("snowsmc.dialogue.godlem.thanks." + i);
            }
            List<String> miss = keys.stream().filter(k -> !j.has(k)).toList();
            check("textos de la v4 en " + lang, miss.isEmpty(), "faltan " + miss);
            boolean renamed = j.entrySet().stream().noneMatch(e -> e.getValue().getAsString().contains("Snow's MC+"));
            check("ya no queda 'Snow's MC+' en " + lang, renamed, "");
            if (lang.equals("es_es")) {
                String w = j.has("snowsmc.dialogue.wandering_trader.greet.0") ? j.get("snowsmc.dialogue.wandering_trader.greet.0").getAsString() : "";
                check("el vendedor ambulante dice su frase", w.startsWith("¡Hola! Soy el vendedor ambulante") && w.contains("con mis dos llamas. ¿Qué se te ofrece?"), w);
                String tr = j.has("snowsmc.dialogue.wandering_trader.trade") ? j.get("snowsmc.dialogue.wandering_trader.trade").getAsString() : "";
                check("el vendedor ambulante al comerciar", tr.startsWith("¡Oh, vaya! Con que quieres un trueque"), tr);
                check("y al despedirse: ¡Nos vemos!", j.has("snowsmc.dialogue.wandering_trader.bye")
                        && j.get("snowsmc.dialogue.wandering_trader.bye").getAsString().equals("¡Nos vemos!"), "");
            }
        }
    }

    // ------------------------------------------------------------------ temperatura

    private static void temperatureChecks() {
        check("desierto caluroso, nieve fria, llanura templada", BodyTemp.biomeTemp(2.0F) > 10 && BodyTemp.biomeTemp(0.0F) < -5
                && Math.abs(BodyTemp.biomeTemp(0.8F)) < 2, BodyTemp.biomeTemp(2.0F) + " / " + BodyTemp.biomeTemp(0.0F) + " / " + BodyTemp.biomeTemp(0.8F));
        FakePlayer p = fake(ow, "[Temp]", 1);
        p.moveTo(B.getX() + 60.5, B.getY(), B.getZ() + 50.5, 0F, 0F);
        float clear = BodyTemp.ambient(p);
        ow.setWeatherParameters(0, 6000, true, false);
        ow.setRainLevel(1.0F);
        float rain = BodyTemp.ambient(p);
        check("si esta nublado (lloviendo) hace mas frio", rain <= clear - 4.0F, "despejado " + clear + " -> lluvia " + rain);
        ow.setWeatherParameters(12000, 0, false, false);
        ow.setRainLevel(0.0F);
        ow.setDayTime(18000);
        ow.updateSkyBrightness();
        float night = BodyTemp.ambient(p);
        ow.setDayTime(6000);
        ow.updateSkyBrightness();
        check("de noche hace mas frio", night < clear - 3.0F, "dia " + clear + " -> noche " + night);
        BlockPos lava = B.offset(61, 0, 50);
        ow.setBlock(lava, Blocks.LAVA.defaultBlockState(), 2);
        float hot = BodyTemp.ambient(p);
        ow.setBlock(lava, Blocks.AIR.defaultBlockState(), 2);
        check("cerca de la lava hace calor", hot > clear + 2.0F, clear + " -> " + hot);
        check("la ropa de cuero abriga", BodyTemp.clothing(p, -12.0F) == -12.0F && leather(p) && BodyTemp.clothing(p, -12.0F) >= 0.0F, "");
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) p.setItemSlot(s, ItemStack.EMPTY);
        FakePlayer n = fake(server.getLevel(Level.NETHER), "[TempN]", 2);
        n.moveTo(0.5, 70, 0.5, 0, 0);
        FakePlayer e = fake(server.getLevel(Level.END), "[TempE]", 3);
        e.moveTo(100.5, 70, 0.5, 0, 0);
        check("el Nether quema y el End es frio", BodyTemp.ambient(n) > 8.0F && BodyTemp.ambient(e) < 0.0F, BodyTemp.ambient(n) + " / " + BodyTemp.ambient(e));
        if (sky != null) {
            FakePlayer s = fake(sky, "[TempS]", 4);
            s.moveTo(0.5, 130, 0.5, 0, 0);
            float st = BodyTemp.ambient(s);
            check("en el cielo se esta a gusto", Math.abs(st) < 4.0F, "" + st);
        }
        // el cuerpo va poco a poco hacia la temperatura del sitio
        BodyTemp.setBody(n, 0.0F);
        for (int i = 0; i < 12; i++) {
            n.tickCount = 3;
            BodyTemp.update(n);
        }
        float bn = BodyTemp.body(n);
        check("en el Nether el cuerpo se va calentando poco a poco", bn > 3.0F && bn < BodyTemp.ambient(n), "cuerpo=" + bn);
        // efectos
        BodyTemp.effects(p, -15.0F);
        check("con mucho frio vas mas lento", p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "");
        int before = BodyTemp.damageTicks;
        for (int i = 0; i < 3; i++) BodyTemp.effects(p, -19.5F);
        check("congelado: hace dano", BodyTemp.damageTicks == before + 1, (BodyTemp.damageTicks - before) + " golpes");
        p.removeAllEffects();
        BodyTemp.effects(p, 14.0F);
        check("con mucho calor te debilitas", p.hasEffect(MobEffects.WEAKNESS), "");
        BodyTemp.setBody(p, 16.0F);
        check("con calor la sed baja mas rapido", BodyTemp.thirstFactor(p) > 1.4F, "x" + BodyTemp.thirstFactor(p));
        BodyTemp.setBody(p, 0.0F);
        check("a gusto la sed baja normal", BodyTemp.thirstFactor(p) == 1.0F, "");
        BodyTemp.setBody(p, -17.0F);
        p.tickCount = 4;
        p.setTicksFrozen(0);
        BodyTemp.update(p);
        check("con mucho frio se ve la escarcha", p.getTicksFrozen() > 40, "congelado=" + p.getTicksFrozen());
        BodyTemp.setBody(p, -10.0F);
        BodyTemp.onConsumed(p, new ItemStack(ThirstContent.HOT_CHOCOLATE.get()));
        float warm = BodyTemp.body(p);
        BodyTemp.setBody(p, 8.0F);
        BodyTemp.onConsumed(p, new ItemStack(ThirstContent.PURIFIED_WATER.get()));
        float cool = BodyTemp.body(p);
        check("el chocolate caliente calienta y el agua refresca", warm == -4.0F && cool == 5.5F, warm + " / " + cool);
        FakePlayer q = fake(ow, "[Temp2]", 5);
        BodyTemp.setBody(p, -9.0F);
        com.xpeak.snowsmc.thirst.Thirst.copyOnClone(p, q, true);
        boolean reset = BodyTemp.body(q) == 0.0F;
        com.xpeak.snowsmc.thirst.Thirst.copyOnClone(p, q, false);
        check("al morir la temperatura vuelve a la normal (y al volver del End se conserva)", reset && BodyTemp.body(q) == -9.0F, "");
    }

    private static boolean leather(FakePlayer p) {
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        return true;
    }

    // ------------------------------------------------------------------ jetpack

    private static void jetpackChecks() {
        ItemStack torso = new ItemStack(ModItems.ROBOT_TORSO_RED.get());
        ItemStack jet = new ItemStack(JetpackContent.JETPACK.get());
        check("el jetpack solo no sirve: no se puede poner", !(jet.getItem() instanceof net.minecraft.world.item.Equipable)
                && JetpackRecipe.result(List.of(jet)).isEmpty(), "");
        ItemStack fused = JetpackRecipe.result(List.of(torso, jet));
        check("torso robot + jetpack = torso con jetpack lleno", Jetpack.hasJetpack(fused) && Jetpack.fuel(fused) == Jetpack.MAX_FUEL, fused.getTag() + "");
        check("no se pone dos veces", JetpackRecipe.result(List.of(fused, new ItemStack(JetpackContent.JETPACK.get()))).isEmpty(), "");
        Jetpack.setFuel(fused, 100);
        ItemStack refill = JetpackRecipe.result(List.of(fused, new ItemStack(JetpackContent.JETPACK_FUEL.get()), new ItemStack(JetpackContent.JETPACK_FUEL.get())));
        check("el combustible lo recarga", Jetpack.fuel(refill) == 100 + 2 * Jetpack.FUEL_PER_ITEM, Jetpack.fuel(refill) + "");
        check("dura bastante: 5 minutos de vuelo con el deposito lleno", Jetpack.MAX_FUEL >= 20 * 60 * 5, Jetpack.MAX_FUEL / 20 + " s");
        // con la mesa de crafteo de verdad
        FakePlayer p = fake(ow, "[Jet]", 10);
        TransientCraftingContainer grid = new TransientCraftingContainer(p.inventoryMenu, 3, 3);
        grid.setItem(0, new ItemStack(ModItems.ROBOT_TORSO_BLUE.get()));
        grid.setItem(4, new ItemStack(JetpackContent.JETPACK.get()));
        var r = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, ow);
        ItemStack out = r.map(x -> x.assemble(grid, server.registryAccess())).orElse(ItemStack.EMPTY);
        check("se fusiona en la mesa de crafteo", Jetpack.hasJetpack(out) && out.is(ModItems.ROBOT_TORSO_BLUE.get()), out.toString());
        check("el jetpack se fabrica en la mesa de ingenieria", EngineeringRecipes.PARTS.stream().anyMatch(x -> x.result().get() == JetpackContent.JETPACK.get())
                && EngineeringRecipes.PARTS.stream().anyMatch(x -> x.result().get() == JetpackContent.JETPACK_FUEL.get()), EngineeringRecipes.PARTS.size() + " piezas");
        // volar gasta combustible y quita la caida
        p.setItemSlot(EquipmentSlot.CHEST, out);
        p.fallDistance = 10.0F;
        boolean flew = true;
        for (int i = 0; i < 25; i++) flew &= Jetpack.thrustTick(p);
        Jetpack.flush(p);
        int left = Jetpack.fuel(p.getItemBySlot(EquipmentSlot.CHEST));
        check("volar gasta combustible", flew && left == Jetpack.MAX_FUEL - 25, "queda " + left);
        check("volando no hay dano por caida", p.fallDistance == 0.0F, "caida=" + p.fallDistance);
        Jetpack.setFuel(p.getItemBySlot(EquipmentSlot.CHEST), 0);
        check("sin combustible no vuela", !Jetpack.thrustTick(p), "");
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.ROBOT_TORSO_BLUE.get()));
        check("un torso sin jetpack no vuela", !Jetpack.thrustTick(p), "");
        p.getAbilities().mayfly = false;
    }

    // ------------------------------------------------------------------ dialogos

    private static void dialogueChecks() {
        BlockPos at = B.offset(66, 0, 2);
        Villager v = EntityType.VILLAGER.create(ow);
        v.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        v.setVillagerData(v.getVillagerData().setProfession(VillagerProfession.FARMER).setLevel(2));
        v.setNoAi(true);
        ow.addFreshEntity(v);
        FakePlayer p = fake(ow, "[Dialogo]", 11);
        p.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 2.5, 180, 0);
        check("hablar con un aldeano abre un dialogo", Dialogues.intercepts(p, v, ItemStack.EMPTY) && Dialogues.npcKey(v).equals("villager.farmer"), Dialogues.npcKey(v));
        p.setShiftKeyDown(true);
        check("agachado se va directo a los tratos", !Dialogues.intercepts(p, v, ItemStack.EMPTY), "");
        p.setShiftKeyDown(false);
        check("con una etiqueta de nombre se le pone nombre (sin dialogo)", !Dialogues.intercepts(p, v, new ItemStack(Items.NAME_TAG)), "");
        Villager baby = EntityType.VILLAGER.create(ow);
        baby.setBaby(true);
        check("los aldeanos bebe no tienen dialogo", !Dialogues.isNpc(baby), "");
        WanderingTrader w = EntityType.WANDERING_TRADER.create(ow);
        check("el vendedor ambulante tambien habla", Dialogues.isNpc(w) && Dialogues.npcKey(w).equals("wandering_trader") && Dialogues.canTrade(w), "");
        int before = Dialogues.opened;
        Dialogues.open(p, v);
        check("se abre el dialogo del aldeano", Dialogues.opened == before + 1 && Dialogues.lastNpc.equals("villager.farmer"), Dialogues.lastNpc);
        Dialogues.choose(p, v.getId(), 0);
        check("al elegir Comerciar se abren sus tratos", v.getTradingPlayer() == p, String.valueOf(v.getTradingPlayer()));
        v.setTradingPlayer(null);
        Dialogues.choose(p, v.getId(), 1);
        check("con Nada, gracias no se comercia", v.getTradingPlayer() == null, "");
        Villager jobless = EntityType.VILLAGER.create(ow);
        check("un aldeano sin trabajo no tiene tratos (solo saluda)", !Dialogues.canTrade(jobless), "");
        v.discard();
    }

    // ------------------------------------------------------------------ redstone

    private static final List<Object[]> GATE_CASES = new ArrayList<>();
    private static BlockPos timer, timerPaused, delay, pulse, conveyor, conveyorOff, fan, breaker, placer;
    private static ItemEntity convItem, convItemOff, fanItem;
    private static double convX0, fanY0;
    private static int timerEdges, pausedEdges;
    private static boolean timerWas;

    private static BlockState gate(String id, Direction facing) {
        return RedstoneContent.block(id).defaultBlockState().setValue(CircuitBlock.FACING, facing);
    }

    private static void set(BlockPos p, BlockState s) {
        ow.setBlock(p, s, 3);
    }

    private static void set(BlockPos p, Block b) {
        ow.setBlock(p, b.defaultBlockState(), 3);
    }

    private static void placed(BlockPos p) {
        BlockState s = ow.getBlockState(p);
        s.getBlock().setPlacedBy(ow, p, s, null, ItemStack.EMPTY);
    }

    private static void redstone(int t) {
        if (t == 10) buildGates();
        if (t == 20) gateResults();
        if (t == 22) buildCircuits();
        if (t >= 23 && t < 83) sampleTimers();
        if (t == 30) delayEarly();
        if (t == 50) delayLate();
        if (t == 24) pulseStart();
        if (t == 30) pulseEnd();
        if (t == 40) memories();
        if (t == 44) displayAndWireless();
        if (t == 48) sensors();
        if (t == 52) machinesStart();
        if (t == 64) machinesTriggered();
        if (t == 84) timerResults();
        if (t == 100) movementResults();
    }

    private static void buildGates() {
        int i = 0;
        for (LogicGateBlock.Kind k : LogicGateBlock.Kind.values()) {
            for (int c = 0; c < 4; c++) {
                boolean a = (c & 1) != 0, b = (c & 2) != 0;
                BlockPos p = B.offset(i * 4, 0, c * 4);
                set(p, gate(k.id + "_gate", Direction.NORTH));
                if (k == LogicGateBlock.Kind.NOT) {
                    if (a) set(p.north(), Blocks.REDSTONE_BLOCK);
                } else {
                    // mirando hacia la salida (sur): la izquierda es el este y la derecha el oeste
                    if (a) set(p.east(), Blocks.REDSTONE_BLOCK);
                    if (b) set(p.west(), Blocks.REDSTONE_BLOCK);
                }
                placed(p);
                GATE_CASES.add(new Object[]{k, a, b, p});
                if (k == LogicGateBlock.Kind.NOT && c >= 1) break;
            }
            i++;
        }
        // una lampara en la salida de una AND con las dos entradas
        set(B.offset(0, 0, 12).south(), Blocks.REDSTONE_LAMP);
    }

    private static void gateResults() {
        List<String> bad = new ArrayList<>();
        for (Object[] c : GATE_CASES) {
            LogicGateBlock.Kind k = (LogicGateBlock.Kind) c[0];
            boolean a = (boolean) c[1], b = (boolean) c[2];
            BlockPos p = (BlockPos) c[3];
            boolean want = k.eval(a, a, b);
            boolean got = ow.getBlockState(p).getValue(CircuitBlock.POWERED);
            if (want != got) bad.add(k.id + "(" + (a ? 1 : 0) + (k == LogicGateBlock.Kind.NOT ? "" : "," + (b ? 1 : 0)) + ")=" + got);
        }
        check("puertas logicas AND/OR/XOR/NAND/NOR/XNOR/NOT: tabla de verdad", bad.isEmpty() && GATE_CASES.size() == 26, GATE_CASES.size() + " casos, mal: " + bad);
        check("la salida de la puerta enciende una lampara", ow.getBlockState(B.offset(0, 0, 12).south()).getValue(RedstoneLampBlock.LIT), "");
    }

    private static void buildCircuits() {
        timer = B.offset(0, 0, 20);
        set(timer, gate("timer", Direction.NORTH).setValue(TimerBlock.PERIOD, 0));
        timerPaused = B.offset(4, 0, 20);
        set(timerPaused.north(), Blocks.REDSTONE_BLOCK);
        set(timerPaused, gate("timer", Direction.NORTH).setValue(TimerBlock.PERIOD, 0));
        delay = B.offset(8, 0, 20);
        set(delay, gate("long_delay", Direction.NORTH));
        set(delay.north(), Blocks.REDSTONE_BLOCK);
    }

    private static void sampleTimers() {
        boolean on = ow.getBlockState(timer).getValue(CircuitBlock.POWERED);
        if (on && !timerWas) timerEdges++;
        timerWas = on;
        if (ow.getBlockState(timerPaused).getValue(CircuitBlock.POWERED)) pausedEdges++;
    }

    private static void timerResults() {
        check("el temporizador da pulsos solo", timerEdges >= 4, timerEdges + " pulsos en 3 s");
        check("con senal por detras el temporizador se para", pausedEdges == 0, pausedEdges + "");
    }

    private static boolean delayWasOn;

    private static void delayEarly() {
        delayWasOn = ow.getBlockState(delay).getValue(CircuitBlock.POWERED);
    }

    private static void delayLate() {
        check("el retardador largo espera 1 s antes de encenderse", !delayWasOn && ow.getBlockState(delay).getValue(CircuitBlock.POWERED), "a los 8 ticks="
                + delayWasOn);
    }

    private static boolean pulseOn;

    private static void pulseStart() {
        pulse = B.offset(12, 0, 20);
        set(pulse, gate("pulse_generator", Direction.NORTH));
        set(pulse.north(), Blocks.REDSTONE_BLOCK);
        pulseOn = ow.getBlockState(pulse).getValue(CircuitBlock.POWERED);
    }

    private static void pulseEnd() {
        check("el generador de pulsos da un pulso corto aunque la entrada siga encendida", pulseOn && !ow.getBlockState(pulse).getValue(CircuitBlock.POWERED), "");
    }

    private static boolean on(BlockPos p) {
        return ow.getBlockState(p).getValue(CircuitBlock.POWERED);
    }

    private static void memories() {
        // interruptor
        BlockPos tg = B.offset(16, 0, 20);
        set(tg, gate("toggle", Direction.NORTH));
        set(tg.north(), Blocks.REDSTONE_BLOCK);
        boolean a = on(tg);
        set(tg.north(), Blocks.AIR);
        boolean b = on(tg);
        set(tg.north(), Blocks.REDSTONE_BLOCK);
        boolean c = on(tg);
        check("el interruptor cambia con cada pulso", a && b && !c, a + " " + b + " " + c);
        // memoria RS
        BlockPos rs = B.offset(20, 0, 20);
        set(rs, gate("rs_latch", Direction.NORTH));
        set(rs.east(), Blocks.REDSTONE_BLOCK);
        boolean s1 = on(rs);
        set(rs.east(), Blocks.AIR);
        boolean s2 = on(rs);
        set(rs.west(), Blocks.REDSTONE_BLOCK);
        boolean r1 = on(rs);
        set(rs.west(), Blocks.AIR);
        check("la memoria RS recuerda (S enciende, R apaga)", s1 && s2 && !r1 && !on(rs), s1 + " " + s2 + " " + r1);
        // contador
        BlockPos ct = B.offset(24, 0, 20);
        set(ct, gate("counter", Direction.NORTH));
        for (int i = 0; i < 3; i++) {
            set(ct.north(), Blocks.REDSTONE_BLOCK);
            set(ct.north(), Blocks.AIR);
        }
        BlockState cs = ow.getBlockState(ct);
        int sig = cs.getSignal(ow, ct, Direction.NORTH);
        check("el contador cuenta pulsos y saca la cuenta como senal", cs.getValue(CounterBlock.COUNT) == 3 && sig == 3, "cuenta=" + cs.getValue(CounterBlock.COUNT)
                + " senal=" + sig);
        set(ct.west(), Blocks.REDSTONE_BLOCK);
        check("un pulso por la derecha pone el contador a cero", ow.getBlockState(ct).getValue(CounterBlock.COUNT) == 0, "");
        set(ct.west(), Blocks.AIR);
        BlockState lim = ow.getBlockState(ct).setValue(CounterBlock.LIMIT, 4);
        set(ct, lim);
        for (int i = 0; i < 5; i++) {
            set(ct.north(), Blocks.REDSTONE_BLOCK);
            set(ct.north(), Blocks.AIR);
        }
        check("al llegar al limite vuelve a empezar", ow.getBlockState(ct).getValue(CounterBlock.COUNT) == 1, "cuenta=" + ow.getBlockState(ct).getValue(CounterBlock.COUNT));
        // aleatorio
        BlockPos rn = B.offset(28, 0, 20);
        set(rn, gate("randomizer", Direction.NORTH));
        int ons = 0;
        for (int i = 0; i < 30; i++) {
            set(rn.north(), Blocks.REDSTONE_BLOCK);
            if (on(rn)) ons++;
            set(rn.north(), Blocks.AIR);
        }
        check("el aleatorio a veces enciende y a veces no", ons > 3 && ons < 27, ons + " de 30");
        set(rn, ow.getBlockState(rn).setValue(RandomizerBlock.ANALOG, true));
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 20; i++) {
            set(rn.north(), Blocks.REDSTONE_BLOCK);
            seen.add(ow.getBlockState(rn).getValue(RandomizerBlock.STRENGTH));
            set(rn.north(), Blocks.AIR);
        }
        check("el aleatorio en modo fuerza saca fuerzas distintas de 1 a 15", seen.size() >= 4 && !seen.contains(0), seen.toString());
    }

    private static void displayAndWireless() {
        BlockPos d = B.offset(32, 0, 20);
        set(d, RedstoneContent.block("signal_display"));
        set(d.east(), Blocks.REDSTONE_BLOCK);
        int lv = ow.getBlockState(d).getValue(SignalDisplayBlock.LEVEL);
        set(d.east(), Blocks.AIR);
        check("la pantalla ensena la fuerza de la senal", lv == 15 && ow.getBlockState(d).getValue(SignalDisplayBlock.LEVEL) == 0, "" + lv);
        BlockPos tx = B.offset(36, 0, 20), rx = B.offset(60, 0, 44), rx2 = B.offset(64, 0, 44);
        set(tx, RedstoneContent.block("wireless_transmitter").defaultBlockState().setValue(WirelessBlock.CHANNEL, 3));
        set(rx, RedstoneContent.block("wireless_receiver").defaultBlockState().setValue(WirelessBlock.CHANNEL, 3));
        set(rx2, RedstoneContent.block("wireless_receiver").defaultBlockState().setValue(WirelessBlock.CHANNEL, 4));
        set(tx.east(), Blocks.REDSTONE_BLOCK);
        int p1 = ow.getBlockState(rx).getValue(WirelessBlock.POWER), p2 = ow.getBlockState(rx2).getValue(WirelessBlock.POWER);
        int out = ow.getBlockState(rx).getSignal(ow, rx, Direction.UP);
        set(tx.east(), Blocks.AIR);
        int p3 = ow.getBlockState(rx).getValue(WirelessBlock.POWER);
        check("redstone inalambrica: el receptor del mismo canal se enciende (a 30 bloques)", p1 == 15 && out == 15, "potencia=" + p1 + " salida=" + out);
        check("redstone inalambrica: otro canal no", p2 == 0, "" + p2);
        check("redstone inalambrica: al quitar la senal se apaga", p3 == 0, "" + p3);
    }

    private static void sensors() {
        BlockPos s = B.offset(40, 0, 20);
        set(s, RedstoneContent.block("mob_detector"));
        SensorBlock sb = (SensorBlock) RedstoneContent.block("mob_detector");
        List<net.minecraft.world.entity.Entity> mobs = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Cow c = EntityType.COW.create(ow);
            c.moveTo(s.getX() + 1.5 + i, s.getY(), s.getZ() + 2.5, 0, 0);
            c.setNoAi(true);
            ow.addFreshEntity(c);
            mobs.add(c);
        }
        int all = sb.measure(ow, s, ow.getBlockState(s));
        BlockState hostile = ow.getBlockState(s).setValue(SensorBlock.HOSTILE, true);
        int h0 = sb.measure(ow, s, hostile);
        var z = EntityType.ZOMBIE.create(ow);
        z.moveTo(s.getX() + 0.5, s.getY(), s.getZ() - 2.5, 0, 0);
        z.setNoAi(true);
        ow.addFreshEntity(z);
        mobs.add(z);
        int h1 = sb.measure(ow, s, hostile);
        check("el detector de criaturas las cuenta (y puede contar solo monstruos)", all == 3 && h0 == 0 && h1 == 1, all + " / " + h0 + " / " + h1);
        mobs.forEach(net.minecraft.world.entity.Entity::discard);
        BlockPos ws = B.offset(44, 0, 20);
        set(ws, RedstoneContent.block("weather_sensor"));
        SensorBlock wb = (SensorBlock) RedstoneContent.block("weather_sensor");
        int clear = wb.measure(ow, ws, ow.getBlockState(ws));
        ow.setWeatherParameters(0, 6000, true, false);
        ow.setRainLevel(1.0F);
        int rain = wb.measure(ow, ws, ow.getBlockState(ws));
        ow.setWeatherParameters(0, 6000, true, true);
        ow.setThunderLevel(1.0F);
        int storm = wb.measure(ow, ws, ow.getBlockState(ws));
        ow.setWeatherParameters(12000, 0, false, false);
        ow.setRainLevel(0.0F);
        ow.setThunderLevel(0.0F);
        check("el sensor del tiempo: 0 despejado, 8 lluvia, 15 tormenta", clear == 0 && rain == 8 && storm == 15, clear + " / " + rain + " / " + storm);
    }

    private static void machinesStart() {
        breaker = B.offset(48, 0, 20);
        set(breaker, RedstoneContent.block("block_breaker").defaultBlockState().setValue(BreakerBlock.FACING, Direction.NORTH));
        set(breaker.north(), Blocks.STONE);
        boolean broke = BreakerBlock.breakInFront(ow, breaker, Direction.NORTH);
        boolean drop = !ow.getEntitiesOfClass(ItemEntity.class, new AABB(breaker.north()).inflate(1.5), e -> e.getItem().is(Items.COBBLESTONE)).isEmpty();
        check("el rompebloques rompe y suelta lo que da", broke && ow.getBlockState(breaker.north()).isAir() && drop, "");
        set(breaker.north(), Blocks.BEDROCK);
        check("la roca madre no se rompe", !BreakerBlock.breakInFront(ow, breaker, Direction.NORTH), "");
        set(breaker.north(), Blocks.OAK_LOG);
        set(breaker.east(), Blocks.REDSTONE_BLOCK); // con redstone
        placer = B.offset(52, 0, 20);
        set(placer, RedstoneContent.block("block_placer").defaultBlockState().setValue(PlacerBlock.FACING, Direction.NORTH));
        if (ow.getBlockEntity(placer) instanceof PlacerBlockEntity be) be.setItem(0, new ItemStack(Items.OAK_PLANKS, 4));
        boolean put = PlacerBlock.placeFrom(ow, placer);
        int left = ow.getBlockEntity(placer) instanceof PlacerBlockEntity be ? be.getItem(0).getCount() : -1;
        check("el colocabloques pone el bloque que tiene dentro", put && ow.getBlockState(placer.north()).is(Blocks.OAK_PLANKS) && left == 3, "quedan " + left);
        set(placer.north(), Blocks.AIR);
        set(placer.east(), Blocks.REDSTONE_BLOCK);
        // cinta transportadora (hacia el este) con un objeto encima, y otra parada con redstone
        conveyor = B.offset(0, 0, 32);
        conveyorOff = B.offset(0, 0, 36);
        for (int i = 0; i < 9; i++) {
            set(conveyor.east(i), RedstoneContent.block("conveyor_belt").defaultBlockState().setValue(ConveyorBlock.FACING, Direction.EAST));
            set(conveyorOff.east(i), RedstoneContent.block("conveyor_belt").defaultBlockState().setValue(ConveyorBlock.FACING, Direction.EAST));
        }
        set(conveyorOff.south(), Blocks.REDSTONE_BLOCK);
        set(conveyorOff.north(), Blocks.REDSTONE_BLOCK);
        for (int i = 0; i < 9; i++) {
            BlockPos q = conveyorOff.east(i);
            BlockState st = ow.getBlockState(q);
            if (!st.getValue(ConveyorBlock.POWERED)) ow.setBlock(q, st.setValue(ConveyorBlock.POWERED, true), 2);
        }
        convItem = new ItemEntity(ow, conveyor.getX() + 0.5, conveyor.getY() + 0.3, conveyor.getZ() + 0.5, new ItemStack(Items.IRON_INGOT));
        convItem.setDeltaMovement(Vec3.ZERO);
        convItem.setPickUpDelay(32767);
        ow.addFreshEntity(convItem);
        convX0 = convItem.getX();
        convItemOff = new ItemEntity(ow, conveyorOff.getX() + 0.5, conveyorOff.getY() + 0.3, conveyorOff.getZ() + 0.5, new ItemStack(Items.GOLD_INGOT));
        convItemOff.setDeltaMovement(Vec3.ZERO);
        convItemOff.setPickUpDelay(32767);
        ow.addFreshEntity(convItemOff);
        // ventilador hacia arriba con redstone
        fan = B.offset(56, 0, 32);
        set(fan, RedstoneContent.block("fan").defaultBlockState().setValue(FanBlock.FACING, Direction.UP));
        set(fan.east(), Blocks.REDSTONE_BLOCK);
        fanItem = new ItemEntity(ow, fan.getX() + 0.5, fan.getY() + 1.05, fan.getZ() + 0.5, new ItemStack(Items.FEATHER));
        fanItem.setDeltaMovement(Vec3.ZERO);
        fanItem.setPickUpDelay(32767);
        ow.addFreshEntity(fanItem);
        fanY0 = fanItem.getY();
    }

    private static void machinesTriggered() {
        check("con redstone el rompebloques rompe solo", ow.getBlockState(breaker.north()).isAir(), ow.getBlockState(breaker.north()).toString());
        check("con redstone el colocabloques coloca solo", ow.getBlockState(placer.north()).is(Blocks.OAK_PLANKS), ow.getBlockState(placer.north()).toString());
        check("el ventilador se enciende con redstone", ow.getBlockState(fan).getValue(FanBlock.POWERED), "");
    }

    private static void movementResults() {
        double moved = convItem.getX() - convX0;
        double movedOff = Math.abs(convItemOff.getX() - (conveyorOff.getX() + 0.5));
        check("la cinta transportadora lleva los objetos", moved > 2.0, String.format("%.2f bloques", moved));
        check("con redstone la cinta se para", movedOff < 0.5, String.format("%.2f bloques", movedOff));
        double up = fanItem.getY() - fanY0;
        check("el ventilador empuja hacia arriba", up > 1.0 || FanBlockEntity.pushes > 10, String.format("subio %.2f (empujones %d)", up, FanBlockEntity.pushes));
        convItem.discard();
        convItemOff.discard();
        fanItem.discard();
    }

    // ------------------------------------------------------------------ el cielo

    private static Pig rider;
    private static SkyBubble bubble;
    private static BlockPos platform;

    private static void skyChecks() {
        if (sky == null) return;
        check("en el cielo no llueve (bioma sin precipitacion)", !sky.getBiome(new BlockPos(0, 120, 0)).value().hasPrecipitation(), "");
        int islands = 0, total = 0;
        for (int x = -44; x <= 44; x += 4)
            for (int z = -44; z <= 44; z += 4) {
                total++;
                int top = sky.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                if (top > 100 && SkyContent.isCloud(sky.getBlockState(new BlockPos(x, top - 1, z)))) islands++;
            }
        check("el cielo tiene islas de nubes (con huecos entre ellas)", islands > total / 20 && islands < total * 9 / 10, islands + " de " + total + " columnas");
        platform = SkyRealm.arrival(sky, 5000, 5000);
        boolean gold = sky.getBlockState(platform.below()).is(Blocks.GOLD_BLOCK);
        BlockPos gate = new BlockPos(platform.getX() + 21, SkyRealm.FLOOR - 9, platform.getZ());
        boolean ret = sky.getBlockState(gate).is(SkyContent.RETURN_GATE.get()) && sky.getBlockState(gate.above(3)).is(SkyContent.RETURN_GATE.get());
        boolean stairs = sky.getBlockState(platform.offset(10, -4, 0)).is(Blocks.QUARTZ_STAIRS);
        check("la plataforma de llegada tiene escaleras de bajada y la Puerta de Bajada", gold && ret && stairs, "oro=" + gold + " puerta=" + ret + " escaleras=" + stairs);
        check("al volver a subir se usa la misma plataforma", SkyRealm.arrival(sky, 5040, 5010).equals(platform), "");
        // la burbuja: alguien que cae se lleva a la nube mas cercana
        BlockPos under = new BlockPos(platform.getX(), 90, platform.getZ());
        BlockPos cloud = SkyRealm.nearestCloud(sky, under);
        check("se encuentra la nube mas cercana", cloud != null && cloud.getY() > SkyRealm.FALL_Y, String.valueOf(cloud));
        bubble = SkyContent.BUBBLE.get().create(sky);
        bubble.moveTo(under.getX() + 0.5, 90, under.getZ() + 0.5, 0, 0);
        bubble.setTarget(Vec3.atBottomCenterOf(platform).add(0, 0.2, 0));
        sky.addFreshEntity(bubble);
        rider = EntityType.PIG.create(sky);
        rider.setNoAi(true);
        rider.moveTo(under.getX() + 0.5, 90, under.getZ() + 0.5, 0, 0);
        sky.addFreshEntity(rider);
        rider.startRiding(bubble, true);
        rider.stopRiding();
        check("mientras la burbuja te lleva no te puedes bajar", rider.getVehicle() == bubble, String.valueOf(rider.getVehicle()));
    }

    private static void bubbleResult() {
        if (sky == null || rider == null) return;
        double d = rider.position().distanceTo(Vec3.atBottomCenterOf(platform));
        check("la burbuja lleva al que cae hasta la nube", d < 3.0 && rider.getVehicle() == null && !bubble.isAlive(), String.format("a %.1f bloques", d));
        rider.discard();
    }

    private static void npcChecks() {
        if (sky == null) return;
        Angelano a = SkyContent.ANGELANO.get().create(sky);
        a.moveTo(platform.getX() + 2.5, platform.getY(), platform.getZ() + 2.5, 0, 0);
        sky.addFreshEntity(a);
        var offers = a.getOffers();
        boolean diamond = offers.stream().anyMatch(o -> o.getResult().is(Items.DIAMOND) && o.getCostA().is(Items.EMERALD) && o.getCostA().getCount() == 1);
        check("los angelanos tienen tratos muy buenos (un diamante por una esmeralda)", offers.size() >= 6 && diamond, offers.size() + " tratos");
        FakePlayer p = fake(sky, "[Cielo]", 12);
        p.moveTo(platform.getX() + 0.5, platform.getY(), platform.getZ() + 0.5, 0, 0);
        float hp = a.getHealth();
        boolean hurt = a.hurt(sky.damageSources().playerAttack(p), 10.0F);
        check("a los angelanos no se les puede pegar", !hurt && a.getHealth() == hp && !a.isAttackable(), "");
        check("los angelanos hablan antes de comerciar", Dialogues.isNpc(a) && Dialogues.npcKey(a).equals("angelano") && Dialogues.canTrade(a), "");
        IronGodlem g = SkyContent.GODLEM.get().create(sky);
        g.moveTo(platform.getX() - 2.5, platform.getY(), platform.getZ() - 2.5, 0, 0);
        sky.addFreshEntity(g);
        boolean ghurt = g.hurt(sky.damageSources().playerAttack(p), 50.0F);
        check("al Iron Godlem tampoco", !ghurt && !g.isAttackable(), "");
        p.getInventory().add(new ItemStack(Items.WHEAT, 20));
        boolean ok = GodlemQuests.deliver(p, g);
        int feathers = GodlemQuests.count(p, SkyContent.ANGEL_FEATHER.get());
        check("el Godlem cambia cosas de abajo por objetos del cielo", ok && feathers >= 6 && GodlemQuests.count(p, Items.WHEAT) == 4 && GodlemQuests.done(p) == 1,
                "plumas=" + feathers + " trigo=" + GodlemQuests.count(p, Items.WHEAT));
        check("y te pide el siguiente encargo", GodlemQuests.current(p).item().get() == Items.APPLE && !GodlemQuests.deliver(p, g), "");
        check("el Godlem celebra al recibir el regalo", g.giftTicks() > 0, "");
        a.discard();
        g.discard();
    }

    private static void itemChecks() {
        var food = SkyContent.CELESTIAL_APPLE.get().getFoodProperties();
        check("la manzana celestial cura, protege y hace caer despacio", food != null && food.getEffects().size() == 3, "");
        var mods = SkyContent.HALO.get().getAttributeModifiers(EquipmentSlot.HEAD, new ItemStack(SkyContent.HALO.get())).get(Attributes.MAX_HEALTH);
        check("la aureola da 2 corazones", mods.stream().anyMatch(m -> m.getAmount() == 4.0), mods.toString());
        Cow c = EntityType.COW.create(ow);
        c.setItemSlot(EquipmentSlot.FEET, new ItemStack(SkyContent.CLOUD_BOOTS.get()));
        LivingFallEvent ev = new LivingFallEvent(c, 20.0F, 1.0F);
        MinecraftForge.EVENT_BUS.post(ev);
        check("con las botas de nube no hay dano por caida", ev.getDistance() == 0.0F || ev.getDamageMultiplier() == 0.0F, "");
        check("el chocolate caliente se hace con agua purificada, cacao y azucar",
                server.getRecipeManager().byKey(new ResourceLocation(SnowsMod.MODID, "hot_chocolate")).isPresent(), "");
    }

    // ------------------------------------------------------------------ estructuras

    private static void buildStairway() {
        int x = 17300, z = 3000;
        int y = ow.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + 1;
        BlockPos o = new BlockPos(x, y, z);
        BoundingBox box = StructureBuilds.box("sky_stairway", o);
        Builder b = new Builder(ow, box, o, 0, RandomSource.create(9));
        StructureBuilds.build("sky_stairway", b);
        int top = 306 - y;
        boolean gate = ow.getBlockState(b.pos(0, top + 1, 0)).is(SkyContent.SKY_GATE.get()) && ow.getBlockState(b.pos(1, top + 4, 0)).is(SkyContent.SKY_GATE.get());
        int clouds = 0, stairs = 0;
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), y, box.minZ(), box.maxX(), 312, box.maxZ())) {
            BlockState st = ow.getBlockState(p);
            if (SkyContent.isCloud(st)) clouds++;
            else if (st.is(Blocks.QUARTZ_STAIRS)) stairs++;
        }
        boolean steps = ow.getBlockState(b.pos(3, 1, -2)).is(Blocks.QUARTZ_STAIRS) && stairs > 300;
        check("Sky Stairway: llega hasta el techo del mundo con la Puerta del Cielo arriba", gate && box.maxY() == 319 && b.originY() + top + 4 >= 310,
                "suelo en y=" + y + ", puerta en y=" + (306 + 1) + " caja hasta " + box.maxY());
        check("Sky Stairway: escalones de cuarzo, barandillas y nubes alrededor", steps && clouds > 200 && b.placed > 8000, stairs + " escalones, " + clouds
                + " nubes, " + b.placed + " bloques");
        stairwayTop = new BlockPos(x, 307, z);
    }

    public static BlockPos stairwayTop;

    private static void buildVillage() {
        if (sky == null) return;
        BlockPos o = new BlockPos(6000, 121, 6000);
        BoundingBox box = StructureBuilds.box("sky_village", o);
        Builder b = new Builder(sky, box, o, 0, RandomSource.create(4));
        StructureBuilds.build("sky_village", b);
        AABB area = new AABB(o).inflate(30);
        int ang = sky.getEntitiesOfClass(Angelano.class, area).size();
        int god = sky.getEntitiesOfClass(IronGodlem.class, area).size();
        check("aldea de nubes: angelanos y el Iron Godlem", ang >= 5 && god == 1, ang + " angelanos, " + god + " godlem");
        check("aldea de nubes: sobre una nube con casas y fuente", SkyContent.isCloud(sky.getBlockState(o.offset(20, -2, 3)))
                && sky.getBlockState(o.offset(0, 0, 0)).is(Blocks.QUARTZ_PILLAR) && b.placed > 4000, b.placed + " bloques");
    }

    private static BlockPos naturalStair;

    private static void locateStairway() {
        var reg = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure s = reg.get(Scenes.SKY_STAIRWAY);
        long t0 = System.currentTimeMillis();
        Pair<BlockPos, Holder<Structure>> p = ow.getChunkSource().getGenerator().findNearestMapStructure(ow, HolderSet.direct(reg.wrapAsHolder(s)),
                new BlockPos(0, 64, 0), 100, false);
        check("se encuentra una Sky Stairway en el mundo", p != null, p == null ? "no" : p.getFirst().toShortString() + " (" + (System.currentTimeMillis() - t0) + " ms)");
        if (p == null) return;
        naturalStair = p.getFirst();
        StructureStart st = ow.getChunk(naturalStair.getX() >> 4, naturalStair.getZ() >> 4).getStartForStructure(s);
        if (st == null || !st.isValid()) {
            check("la Sky Stairway se genera de verdad", false, "sin inicio");
            return;
        }
        BoundingBox box = st.getBoundingBox();
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) ow.getChunk(cx, cz);
        int gates = 0;
        for (BlockPos q : BlockPos.betweenClosed(box.minX(), 300, box.minZ(), box.maxX(), 316, box.maxZ()))
            if (ow.getBlockState(q).is(SkyContent.SKY_GATE.get())) gates++;
        check("la Sky Stairway se genera de verdad (con su Puerta del Cielo)", gates == 12, gates + " bloques de puerta, caja y=" + box.minY() + ".." + box.maxY());
        BlockPos inside = box.getCenter().atY(Math.min(box.maxY() - 2, 200));
        check("dentro de la Sky Stairway toca su escena", Scenes.structureAt(ow, inside) == SceneId.SKY_STAIRWAY, inside.toShortString());
    }

    private static void locateVillage() {
        if (sky == null) return;
        BlockPos v = sky.findNearestMapStructure(SkyRealm.VILLAGES, new BlockPos(0, 121, 0), 40, false);
        check("en el cielo se encuentran aldeas de nubes", v != null, v == null ? "no" : v.toShortString());
    }

    private static void sceneChecks() {
        FakePlayer p = fake(ow, "[Escenas4]", 13);
        boolean was = Scenes.testEnabled, was4 = Scenes.v4Enabled;
        Scenes.testEnabled = true;
        Scenes.v4Enabled = true;
        Scenes.reset(p);
        Scenes.onArrive(p, SkyRealm.LEVEL);
        check("al llegar al cielo la primera vez, toca su escena", Scenes.pending(p) == SceneId.SKY_REALM, String.valueOf(Scenes.pending(p)));
        Scenes.reset(p);
        BlockPos ore = B.offset(66, 0, 40);
        ow.setBlock(ore, Blocks.DIAMOND_ORE.defaultBlockState(), 2);
        Scenes.brokeBlock(p, Blocks.DIAMOND_ORE.defaultBlockState(), ore);
        check("al picar los primeros diamantes, su escena", Scenes.pending(p) == SceneId.DIAMONDS, String.valueOf(Scenes.pending(p)));
        Scenes.reset(p);
        ow.setBlock(ore, Blocks.AIR.defaultBlockState(), 2);
        Scenes.testEnabled = was;
        Scenes.v4Enabled = was4;
    }

    private SnowsV4Test() {}
}
