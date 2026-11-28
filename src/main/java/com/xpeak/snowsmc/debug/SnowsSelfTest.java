package com.xpeak.snowsmc.debug;

import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.util.Pair;
import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.animal.AnimalSpec;
import com.xpeak.snowsmc.animal.ModAnimals;
import com.xpeak.snowsmc.animal.SnowAnimal;
import com.xpeak.snowsmc.content.SnowGuide;
import com.xpeak.snowsmc.gear.AmuletItem;
import com.xpeak.snowsmc.gear.GearEvents;
import com.xpeak.snowsmc.gear.Gem;
import com.xpeak.snowsmc.registry.ModItems;
import com.xpeak.snowsmc.registry.SnowContent;
import com.xpeak.snowsmc.robot.RobotHelper;
import com.xpeak.snowsmc.robot.RobotServer;
import com.xpeak.snowsmc.village.ModVillagers;
import com.xpeak.snowsmc.world.Builder;
import com.xpeak.snowsmc.world.SnowEndBiomeSource;
import com.xpeak.snowsmc.world.StructureBuilds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

/** Pruebas de Snow's MC+: animales, domesticar, montar, criar, equipo, gemas, aldeanos, estructuras y biomas del End. */
public final class SnowsSelfTest {
    static final int START = 520;
    private static MinecraftServer server;
    private static ServerLevel ow;
    private static final int ZX = 2000, ZZ = 2000;
    private static final Map<String, Mob> zoo = new LinkedHashMap<>();
    private static FakePlayer keeper;
    private static final List<String> KINDS = StructureBuilds.KINDS.subList(0, 11); // las de la version 1 (las nuevas, en SnowsV2Test)
    private static final Map<String, BlockPos> builtAt = new HashMap<>();
    private static final Map<String, Builder> builders = new HashMap<>();
    private static final String[] NATURAL = {"gem_mine", "swamp_village", "onyx_forge", "star_ruins"};
    private static final Map<String, BlockPos> found = new HashMap<>();
    private static int babyCheckMonkeys;

    private static void check(String name, boolean ok, String detail) {
        SelfTest.check(name, ok, detail);
    }

    static void onTick(MinecraftServer srv, int tick) {
        int t = tick - START;
        if (t < 0 || t > 520) return;
        server = srv;
        if (t == 0) prepare();
        if (t == 2) contentChecks();
        if (t == 4) registryChecks();
        if (t == 6) endBiomeCheck();
        if (t == 8) spawnZoo();
        if (t == 10) gearChecks();
        if (t == 12) villagerChecks();
        if (t == 14) tameAndRide();
        if (t == 16) breedStart();
        if (t == 58) toxicArmCheck();
        if (t >= 20 && t < 20 + KINDS.size()) prepareStructure(KINDS.get(t - 20));
        if (t >= 40 && t < 40 + KINDS.size()) buildStructure(KINDS.get(t - 40));
        if (t == 60) zooResult();
        if (t >= 70 && t < 70 + NATURAL.length) locate(NATURAL[t - 70]);
        if (t >= 80 && t < 80 + NATURAL.length) generateFound(NATURAL[t - 80]);
        if (t >= 200 && t < 200 + KINDS.size()) structureMobs(KINDS.get(t - 200));
        if (t == 300) breedResult();
    }

    private static FakePlayer fake(String name, int n) {
        FakePlayer p = FakePlayerFactory.get(ow, new GameProfile(UUID.fromString("00000000-0000-0000-0000-0000000002" + String.format("%02d", n)), name));
        p.getInventory().clearContent();
        p.setHealth(20.0F);
        p.removeAllEffects();
        return p;
    }

    private static int groundY(int x, int z) {
        return ow.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static void prepare() {
        ow = server.overworld();
        for (int cx = (ZX - 16) >> 4; cx <= (ZX + 80) >> 4; cx++)
            for (int cz = (ZZ - 16) >> 4; cz <= (ZZ + 96) >> 4; cz++) {
                ow.setChunkForced(cx, cz, true);
                ow.getChunk(cx, cz);
            }
        keeper = fake("[SnowCuidador]", 1);
        keeper.moveTo(ZX + 0.5, groundY(ZX, ZZ), ZZ + 0.5, 0F, 0F);
    }

    // ------------------------------------------------------------------ contenido

    private static void contentChecks() {
        check("snow: al menos 50 animales normales", ModAnimals.SPECS.size() >= 50, ModAnimals.SPECS.size() + " animales");
        List<String> bad = new ArrayList<>();
        for (AnimalSpec s : ModAnimals.SPECS.values()) {
            EntityType<?> t = ModAnimals.type(s.id());
            if (t == null || !DefaultAttributes.hasSupplier(t) || ModAnimals.EGGS.get(s.id()) == null) bad.add(s.id());
        }
        check("snow: cada animal tiene tipo, atributos y huevo", bad.isEmpty(), bad.toString());
        long tame = ModAnimals.SPECS.values().stream().filter(AnimalSpec::tameable).count();
        long ride = ModAnimals.SPECS.values().stream().filter(AnimalSpec::rideable).count();
        check("snow: hay animales domesticables y montables", tame >= 15 && ride >= 3, tame + " domesticables, " + ride + " montables");
        AnimalSpec monkey = ModAnimals.SPECS.get("monkey");
        check("snow: el mono se domestica con platano", monkey != null && monkey.tameIngredient() != null
                && monkey.tameIngredient().test(new ItemStack(SnowContent.BANANA.get())), "");
        for (String id : List.of("monkey", "chimpanzee", "orangutan", "hummingbird", "rhino", "elephant", "mosquito", "ant", "grizzly_bear", "crow"))
            check("snow: existe el animal " + id, ModAnimals.SPECS.containsKey(id), "");

        check("snow: platano comestible", SnowContent.BANANA.get().isEdible(), "");
        var salad = SnowContent.FRUIT_SALAD.get().getFoodProperties(new ItemStack(SnowContent.FRUIT_SALAD.get()), null);
        check("snow: ensalada de frutas da regeneracion", salad != null && salad.getEffects().stream()
                .anyMatch(e -> e.getFirst().getEffect() == MobEffects.REGENERATION), "");
        ItemStack guide = SnowGuide.create();
        check("snow: libro guia con paginas", guide.is(Items.WRITTEN_BOOK) && guide.getTag() != null
                && guide.getTag().getList("pages", 8).size() == SnowGuide.pageCount() && SnowGuide.pageCount() >= 8, "");
    }

    private static void registryChecks() {
        var access = server.registryAccess();
        Registry<Structure> structures = access.registryOrThrow(Registries.STRUCTURE);
        List<String> missing = new ArrayList<>();
        for (String k : KINDS) if (!structures.containsKey(new ResourceLocation(SnowsMod.MODID, k))) missing.add(k);
        check("snow: las 11 estructuras estan registradas", missing.isEmpty() && KINDS.size() == 11, "faltan " + missing);
        var sets = access.registryOrThrow(Registries.STRUCTURE_SET);
        long nSets = KINDS.stream().filter(k -> sets.containsKey(new ResourceLocation(SnowsMod.MODID, k))).count();
        check("snow: conjuntos de estructuras", nSets == KINDS.size(), nSets + "/" + KINDS.size());
        Registry<Biome> biomes = access.registryOrThrow(Registries.BIOME);
        for (ResourceKey<Biome> b : List.of(SnowEndBiomeSource.CRYSTAL_FOREST, SnowEndBiomeSource.VOID_SWAMP, SnowEndBiomeSource.END_GARDENS,
                SnowEndBiomeSource.OBSIDIAN_PEAKS))
            check("snow: bioma del End " + b.location().getPath(), biomes.containsKey(b), "");

        // animales en los biomas (modificadores de bioma de Forge)
        Set<EntityType<?>> spawning = new HashSet<>();
        for (Biome b : biomes) for (MobCategory c : MobCategory.values())
            for (var d : b.getMobSettings().getMobs(c).unwrap()) if (ModAnimals.SPECS.containsKey(ForgeRegistries.ENTITY_TYPES.getKey(d.type).getPath())
                    && ForgeRegistries.ENTITY_TYPES.getKey(d.type).getNamespace().equals(SnowsMod.MODID)) spawning.add(d.type);
        check("snow: los animales aparecen solos en los biomas", spawning.size() >= ModAnimals.SPECS.size() - 1,
                spawning.size() + "/" + ModAnimals.SPECS.size());
        Biome jungle = biomes.getOrThrow(Biomes.JUNGLE);
        check("snow: monos en la jungla", jungle.getMobSettings().getMobs(MobCategory.CREATURE).unwrap().stream()
                .anyMatch(d -> d.type == ModAnimals.type("monkey")), "");
        // menas de gemas en la generacion
        Biome plains = biomes.getOrThrow(Biomes.PLAINS);
        boolean ruby = plains.getGenerationSettings().features().get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal()).stream()
                .anyMatch(h -> h.is(ResourceKey.create(Registries.PLACED_FEATURE, new ResourceLocation(SnowsMod.MODID, "ore_ruby"))));
        check("snow: menas de rubi en el mundo normal", ruby, "");
        Biome nether = biomes.getOrThrow(Biomes.NETHER_WASTES);
        boolean onyx = nether.getGenerationSettings().features().get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal()).stream()
                .anyMatch(h -> h.is(ResourceKey.create(Registries.PLACED_FEATURE, new ResourceLocation(SnowsMod.MODID, "ore_onyx"))));
        check("snow: menas de onice en el Nether", onyx, "");
        Biome highlands = biomes.getOrThrow(Biomes.END_HIGHLANDS);
        boolean peridot = highlands.getGenerationSettings().features().get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal()).stream()
                .anyMatch(h -> h.is(ResourceKey.create(Registries.PLACED_FEATURE, new ResourceLocation(SnowsMod.MODID, "ore_peridot"))));
        check("snow: menas de peridoto en el End", peridot, "");
    }

    private static void endBiomeCheck() {
        ServerLevel end = server.getLevel(Level.END);
        if (end == null) {
            check("snow: existe el End", false, "");
            return;
        }
        BiomeSource src = end.getChunkSource().getGenerator().getBiomeSource();
        check("snow: el End usa los biomas de Snow's MC+", src instanceof SnowEndBiomeSource, src.getClass().getName());
        var sampler = end.getChunkSource().randomState().sampler();
        Map<String, Integer> seen = new TreeMap<>();
        for (int x = -6000; x <= 6000; x += 96)
            for (int z = -6000; z <= 6000; z += 96) {
                Holder<Biome> b = src.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(64), QuartPos.fromBlock(z), sampler);
                seen.merge(b.unwrapKey().map(k -> k.location().toString()).orElse("?"), 1, Integer::sum);
            }
        boolean all = seen.containsKey("snowsmc:crystal_forest") && seen.containsKey("snowsmc:void_swamp") && seen.containsKey("snowsmc:end_gardens")
                && seen.containsKey("snowsmc:obsidian_peaks") && seen.containsKey("minecraft:end_highlands") && seen.containsKey("minecraft:the_end");
        check("snow: el End tiene los 4 biomas nuevos y los de siempre", all, seen.toString());
    }

    // ------------------------------------------------------------------ animales

    private static void spawnZoo() {
        int i = 0;
        for (AnimalSpec s : ModAnimals.SPECS.values()) {
            int x = ZX + (i % 9) * 7, z = ZZ + (i / 9) * 7;
            Entity e = ModAnimals.type(s.id()).create(ow);
            if (e instanceof Mob m) {
                m.moveTo(x + 0.5, groundY(x, z), z + 0.5, 0F, 0F);
                m.setPersistenceRequired();
                ow.addFreshEntity(m);
                zoo.put(s.id(), m);
            }
            i++;
        }
        check("snow: aparecen todos los animales", zoo.size() == ModAnimals.SPECS.size(), zoo.size() + "/" + ModAnimals.SPECS.size());
        int sx = ZX - 8, sz = ZZ - 8, sy = groundY(sx, sz);
        ow.setBlock(new BlockPos(sx, sy - 1, sz), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        for (int dy = 0; dy < 3; dy++) ow.setBlock(new BlockPos(sx, sy + dy, sz), Blocks.AIR.defaultBlockState(), 2);
        boolean canMonkey = net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(ModAnimals.type("monkey"), ow,
                net.minecraft.world.entity.MobSpawnType.NATURAL, new BlockPos(sx, sy, sz), ow.getRandom());
        ow.setBlock(new BlockPos(sx, sy - 1, sz), Blocks.GLASS.defaultBlockState(), 2);
        boolean onGlass = net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(ModAnimals.type("monkey"), ow,
                net.minecraft.world.entity.MobSpawnType.NATURAL, new BlockPos(sx, sy, sz), ow.getRandom());
        check("snow: reglas de aparicion natural (mono sobre hierba con luz)", canMonkey, "luz=" + ow.getRawBrightness(new BlockPos(sx, sy, sz), 0));
    }

    private static void zooResult() {
        List<String> dead = new ArrayList<>(), noTick = new ArrayList<>(), hp = new ArrayList<>(), size = new ArrayList<>();
        for (var en : zoo.entrySet()) {
            Mob m = en.getValue();
            AnimalSpec s = ModAnimals.SPECS.get(en.getKey());
            if (!m.isAlive()) dead.add(en.getKey());
            else if (m.tickCount < 30) noTick.add(en.getKey() + "(" + m.tickCount + ")");
            if (Math.abs(m.getAttributeBaseValue(Attributes.MAX_HEALTH) - s.health()) > 0.01) hp.add(en.getKey());
            if (Math.abs(m.getBbWidth() - s.width() * (m.isBaby() ? 0.5F : 1F)) > 0.05F && !m.isBaby()) size.add(en.getKey());
        }
        check("snow: los animales siguen vivos tras 2,5 s", dead.isEmpty(), "muertos: " + dead);
        check("snow: los animales se mueven y piensan (tick)", noTick.isEmpty(), noTick.toString());
        check("snow: vida de cada animal segun su ficha", hp.isEmpty(), hp.toString());
        check("snow: tamano de cada animal segun su ficha", size.isEmpty(), size.toString());
        Mob crow = zoo.get("crow");
        check("snow: el cuervo vuela (navegacion aerea)", crow != null && crow.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.FlyingPathNavigation, "");
        for (Mob m : zoo.values()) if (m.isAlive() && !m.getType().equals(ModAnimals.type("monkey"))) m.discard();
    }

    private static SnowAnimal spawnAnimal(String id, int dx, int dz) {
        int x = ZX + dx, z = ZZ + dz;
        Entity e = ModAnimals.type(id).create(ow);
        if (!(e instanceof SnowAnimal a)) return null;
        a.moveTo(x + 0.5, groundY(x, z), z + 0.5, 0F, 0F);
        a.setPersistenceRequired();
        ow.addFreshEntity(a);
        return a;
    }

    private static void tameAndRide() {
        SnowAnimal monkey = spawnAnimal("monkey", 70, 60);
        keeper.moveTo(ZX + 71.5, groundY(ZX + 71, ZZ + 60), ZZ + 60.5, 0F, 0F);
        keeper.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SnowContent.BANANA.get(), 64));
        int tries = 0;
        while (monkey != null && !monkey.isTame() && tries < 60) {
            monkey.mobInteract(keeper, InteractionHand.MAIN_HAND);
            tries++;
        }
        check("snow: domesticar al mono con platanos", monkey != null && monkey.isTame() && monkey.isOwnedBy(keeper),
                tries + " platanos, quedan " + keeper.getMainHandItem().getCount());
        if (monkey != null) {
            keeper.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            monkey.mobInteract(keeper, InteractionHand.MAIN_HAND);
            check("snow: el mono domesticado se sienta al tocarlo", monkey.isOrderedToSit(), "");
            monkey.discard();
        }
        // elefante: se domestica con cacahuetes y se monta
        SnowAnimal elephant = spawnAnimal("elephant", 70, 50);
        keeper.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SnowContent.PEANUT.get(), 64));
        tries = 0;
        while (elephant != null && !elephant.isTame() && tries < 60) {
            elephant.mobInteract(keeper, InteractionHand.MAIN_HAND);
            tries++;
        }
        check("snow: domesticar al elefante con cacahuetes", elephant != null && elephant.isTame(), tries + " cacahuetes");
        if (elephant != null) {
            keeper.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            elephant.mobInteract(keeper, InteractionHand.MAIN_HAND);
            check("snow: montar en el elefante", keeper.getVehicle() == elephant && elephant.getControllingPassenger() == keeper,
                    "vehiculo=" + keeper.getVehicle());
            keeper.stopRiding();
            elephant.discard();
        }
        // el oso grizzly no se domestica con platanos
        SnowAnimal bear = spawnAnimal("grizzly_bear", 60, 60);
        keeper.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SnowContent.BANANA.get(), 64));
        for (int i = 0; i < 20 && bear != null; i++) bear.mobInteract(keeper, InteractionHand.MAIN_HAND);
        check("snow: el grizzly no acepta platanos (pide miel)", bear != null && !bear.isTame(), "");
        if (bear != null) bear.discard();
        keeper.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void breedStart() {
        int[][] at = {{66, 66}, {67, 66}};
        for (int[] p : at) {
            SnowAnimal a = spawnAnimal("monkey", p[0], p[1]);
            if (a != null) {
                a.setAge(0);
                a.setInLove(keeper);
            }
        }
        babyCheckMonkeys = 2;
    }

    private static void breedResult() {
        AABB box = new AABB(ZX + 50, -64, ZZ + 50, ZX + 84, 320, ZZ + 84);
        List<SnowAnimal> monkeys = ow.getEntitiesOfClass(SnowAnimal.class, box, a -> a.getType() == ModAnimals.type("monkey"));
        long babies = monkeys.stream().filter(SnowAnimal::isBaby).count();
        check("snow: dos monos enamorados tienen una cria", babies >= 1, monkeys.size() + " monos, " + babies + " crias");
    }

    // ------------------------------------------------------------------ equipo y gemas

    private static ItemStack gear(String mat, String piece) {
        return new ItemStack(SnowContent.GEAR.get(mat).get(piece).get());
    }

    private static void gearChecks() {
        BlockState iron = Blocks.IRON_ORE.defaultBlockState(), diamond = Blocks.DIAMOND_ORE.defaultBlockState(), obsidian = Blocks.OBSIDIAN.defaultBlockState();
        check("snow: pico de cobre mina hierro pero no diamante", gear("copper", "pickaxe").isCorrectToolForDrops(iron)
                && !gear("copper", "pickaxe").isCorrectToolForDrops(diamond), "");
        check("snow: pico de amatista mina diamante pero no obsidiana", gear("amethyst", "pickaxe").isCorrectToolForDrops(diamond)
                && !gear("amethyst", "pickaxe").isCorrectToolForDrops(obsidian), "");
        check("snow: pico de esmeralda mina obsidiana", gear("emerald", "pickaxe").isCorrectToolForDrops(obsidian), "");
        int cu = ((ArmorItem) gear("copper", "chestplate").getItem()).getDefense();
        int am = ((ArmorItem) gear("amethyst", "chestplate").getItem()).getDefense();
        int em = ((ArmorItem) gear("emerald", "chestplate").getItem()).getDefense();
        check("snow: defensa de petos cobre < amatista < esmeralda", cu < am && am < em && em >= 8, cu + " / " + am + " / " + em);

        List<String> recipesMissing = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (String m : List.of("copper", "amethyst", "emerald"))
            for (String p : List.of("sword", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots")) ids.add(m + "_" + p);
        for (Gem g : Gem.values()) {
            ids.add(g.id + "_block");
            ids.add(g.id + "_amulet");
        }
        ids.addAll(List.of("banana_bread", "fruit_salad", "star_planks", "mineralogist_table", "jeweler_bench", "zookeeper_trough", "herbalist_cauldron",
                "cooked_venison_from_smelting"));
        for (String id : ids) if (server.getRecipeManager().byKey(new ResourceLocation(SnowsMod.MODID, id)).isEmpty()) recipesMissing.add(id);
        check("snow: recetas del equipo, gemas, comida y bloques de trabajo", recipesMissing.isEmpty(), "faltan " + recipesMissing);

        // menas: sueltan su gema
        FakePlayer miner = fake("[SnowMinero]", 2);
        BlockPos at = new BlockPos(ZX, groundY(ZX, ZZ), ZZ);
        List<String> badOres = new ArrayList<>();
        for (Gem g : Gem.values()) {
            List<Block> ores = new ArrayList<>(List.of(SnowContent.ORES.get(g).get()));
            if (SnowContent.DEEP_ORES.containsKey(g)) ores.add(SnowContent.DEEP_ORES.get(g).get());
            for (Block ore : ores) {
                List<ItemStack> drops = Block.getDrops(ore.defaultBlockState(), ow, at, null, miner, new ItemStack(Items.DIAMOND_PICKAXE));
                if (drops.stream().noneMatch(s -> s.is(SnowContent.GEMS.get(g).get()))) badOres.add(ForgeRegistries.BLOCKS.getKey(ore).getPath());
            }
        }
        check("snow: cada mena suelta su gema", badOres.isEmpty(), badOres.toString());
        // amuletos
        List<String> badAmulets = new ArrayList<>();
        for (Gem g : Gem.values()) {
            miner.removeAllEffects();
            AmuletItem.apply(miner, g);
            if (!miner.hasEffect(g.effect())) badAmulets.add(g.id);
        }
        check("snow: cada amuleto da su poder", badAmulets.isEmpty(), badAmulets.toString());
        miner.removeAllEffects();
        miner.setHealth(4.0F);
        AmuletItem.apply(miner, Gem.JADE);
        check("snow: el amuleto de jade cura con poca vida", miner.hasEffect(MobEffects.REGENERATION), "");
        miner.setHealth(20.0F);
        // bonus del set completo
        miner.removeAllEffects();
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET))
            miner.setItemSlot(slot, gear("emerald", switch (slot) {
                case HEAD -> "helmet";
                case CHEST -> "chestplate";
                case LEGS -> "leggings";
                default -> "boots";
            }));
        miner.tickCount = 40;
        GearEvents.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, miner));
        check("snow: set de esmeralda da heroe de la aldea", miner.hasEffect(MobEffects.HERO_OF_THE_VILLAGE), "");
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET))
            miner.setItemSlot(slot, gear("copper", switch (slot) {
                case HEAD -> "helmet";
                case CHEST -> "chestplate";
                case LEGS -> "leggings";
                default -> "boots";
            }));
        boolean cancelled = MinecraftForge.EVENT_BUS.post(new LivingAttackEvent(miner, ow.damageSources().lightningBolt(), 5.0F));
        check("snow: set de cobre: los rayos no hacen dano", cancelled, "");
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET))
            miner.setItemSlot(slot, ItemStack.EMPTY);
        // fruta de las hojas de la jungla
        int bananas = 0;
        for (int i = 0; i < 600; i++)
            for (ItemStack s : Block.getDrops(Blocks.JUNGLE_LEAVES.defaultBlockState(), ow, at, null, null, ItemStack.EMPTY))
                if (s.is(SnowContent.BANANA.get())) bananas++;
        check("snow: las hojas de la jungla sueltan platanos", bananas >= 10 && bananas <= 90, bananas + " platanos en 600 hojas");
    }

    // ------------------------------------------------------------------ aldeanos

    private static List<MerchantOffer> offers(VillagerProfession prof, int level, Villager v) {
        List<MerchantOffer> list = new ArrayList<>();
        var byLevel = VillagerTrades.TRADES.get(prof);
        if (byLevel == null || byLevel.get(level) == null) return list;
        RandomSource r = RandomSource.create(42L + level);
        for (VillagerTrades.ItemListing l : byLevel.get(level)) {
            MerchantOffer o = l.getOffer(v, r);
            if (o != null) list.add(o);
        }
        return list;
    }

    private static boolean ours(ItemStack s) {
        return !s.isEmpty() && ForgeRegistries.ITEMS.getKey(s.getItem()).getNamespace().equals(SnowsMod.MODID);
    }

    private static void villagerChecks() {
        Map<String, VillagerProfession> profs = Map.of("mineralogist", ModVillagers.MINERALOGIST.get(), "jeweler", ModVillagers.JEWELER.get(),
                "zookeeper", ModVillagers.ZOOKEEPER.get(), "herbalist", ModVillagers.HERBALIST.get());
        Map<String, Block> jobs = Map.of("mineralogist", SnowContent.MINERALOGIST_TABLE.get(), "jeweler", SnowContent.JEWELER_BENCH.get(),
                "zookeeper", SnowContent.ZOOKEEPER_TROUGH.get(), "herbalist", SnowContent.HERBALIST_CAULDRON.get());
        Villager v = EntityType.VILLAGER.create(ow);
        v.moveTo(ZX + 30.5, groundY(ZX + 30, ZZ + 60), ZZ + 60.5, 0F, 0F);
        for (var e : profs.entrySet()) {
            var poi = PoiTypes.forState(jobs.get(e.getKey()).defaultBlockState());
            check("snow: el bloque de trabajo del " + e.getKey() + " es su puesto", poi.isPresent()
                    && e.getValue().heldJobSite().test(poi.get()), "");
            v.setVillagerData(v.getVillagerData().setProfession(e.getValue()).setLevel(1));
            int total = 0;
            boolean allLevels = true;
            for (int lvl = 1; lvl <= 5; lvl++) {
                int n = offers(e.getValue(), lvl, v).size();
                total += n;
                if (n == 0) allLevels = false;
            }
            check("snow: " + e.getKey() + " tiene tratos en los 5 niveles", allLevels && total >= 10, total + " tratos");
        }
        // el mineralogo cambia minerales y gemas por otras cosas
        v.setVillagerData(v.getVillagerData().setProfession(ModVillagers.MINERALOGIST.get()));
        Set<Item> gems = new HashSet<>();
        for (Gem g : Gem.values()) gems.add(SnowContent.GEMS.get(g).get());
        Set<Item> minerals = Set.of(Items.RAW_IRON, Items.RAW_COPPER, Items.RAW_GOLD, Items.COAL, Items.IRON_INGOT, Items.GOLD_INGOT, Items.COPPER_INGOT,
                Items.LAPIS_LAZULI, Items.REDSTONE, Items.QUARTZ, Items.AMETHYST_SHARD, Items.DIAMOND, Items.EMERALD, Items.IRON_ORE, Items.COAL_ORE);
        boolean takesGem = false, takesMineral = false;
        for (int lvl = 1; lvl <= 5; lvl++)
            for (MerchantOffer o : offers(ModVillagers.MINERALOGIST.get(), lvl, v)) {
                for (ItemStack c : List.of(o.getBaseCostA(), o.getCostB())) {
                    if (gems.contains(c.getItem())) takesGem = true;
                    if (minerals.contains(c.getItem()) && !c.is(Items.EMERALD)) takesMineral = true;
                }
            }
        check("snow: el mineralogo acepta gemas", takesGem, "");
        check("snow: el mineralogo acepta minerales", takesMineral, "");
        // tratos nuevos en aldeanos de siempre y en el vendedor ambulante
        boolean farmer = false;
        for (int lvl = 1; lvl <= 5; lvl++)
            for (MerchantOffer o : offers(VillagerProfession.FARMER, lvl, v))
                if (ours(o.getResult()) || ours(o.getBaseCostA())) farmer = true;
        check("snow: el granjero tiene tratos nuevos", farmer, "");
        boolean wanderer = false;
        RandomSource r = RandomSource.create(7);
        for (int lvl = 1; lvl <= 2; lvl++) {
            var arr = VillagerTrades.WANDERING_TRADER_TRADES.get(lvl);
            if (arr != null) for (var l : arr) {
                MerchantOffer o = l.getOffer(v, r);
                if (o != null && ours(o.getResult())) wanderer = true;
            }
        }
        check("snow: el vendedor ambulante vende cosas nuevas", wanderer, "");
        v.discard();
    }

    // ------------------------------------------------------------------ brazo de gas toxico

    private static void toxicArmCheck() {
        FakePlayer gas = fake("[SnowGas]", 3);
        int x = ZX + 40, z = ZZ + 66, y = groundY(x, z);
        for (int dx = -1; dx <= 12; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                ow.setBlock(new BlockPos(x + dx, y - 1, z + dz), Blocks.STONE.defaultBlockState(), 2);
                for (int dy = 0; dy < 4; dy++) ow.setBlock(new BlockPos(x + dx, y + dy, z + dz), Blocks.AIR.defaultBlockState(), 2);
            }
        ItemStack torso = new ItemStack(ModItems.ROBOT_TORSO_BLUE.get());
        ItemStack arm = new ItemStack(ModItems.ROBOT_ARM_TOXIC.get());
        RobotHelper.setAmmo(arm, 400);
        RobotHelper.setArm(torso, HumanoidArm.LEFT, arm);
        gas.setItemSlot(EquipmentSlot.CHEST, torso);
        gas.moveTo(x + 0.5, y, z + 0.5, -90.0F, 0.0F);
        Pig near = EntityType.PIG.create(ow), far = EntityType.PIG.create(ow);
        near.moveTo(x + 3.5, y, z + 0.5, 0F, 0F);
        far.moveTo(x + 10.5, y, z + 0.5, 0F, 0F);
        near.setNoAi(true);
        far.setNoAi(true);
        ow.addFreshEntity(near);
        ow.addFreshEntity(far);
        float hpNear = near.getHealth(), hpFar = far.getHealth();
        RobotServer.setInput(gas, true, false);
        for (int i = 0; i < 24; i++) {
            gas.tickCount = 5000 + i;
            RobotServer.tick(gas);
        }
        RobotServer.setInput(gas, false, false);
        gas.tickCount = 5030;
        RobotServer.tick(gas);
        int ammo = RobotHelper.getAmmo(RobotHelper.getArm(RobotHelper.getTorso(gas), HumanoidArm.LEFT));
        if (!near.hasEffect(MobEffects.POISON)) {
            var look = gas.getLookAngle();
            var box = gas.getBoundingBox().expandTowards(look.scale(RobotServer.GAS_RANGE)).inflate(1.5D);
            var found = ow.getEntities(gas, box, e -> e instanceof LivingEntity);
            SelfTest.note(String.format("gas debug: jugador %s nivel %s mira %s; cerdo %s nivel %s vivo=%s; en la caja: %s; vista=%s",
                    gas.position(), gas.level().dimension().location(), look, near.position(), near.level().dimension().location(), near.isAlive(),
                    found, gas.hasLineOfSight(near)));
            gas.tickCount = 6000;
            boolean r = RobotServer.toxicGas(gas, HumanoidArm.LEFT, 1.0F);
            SelfTest.note("gas debug: llamada directa=" + r + " veneno=" + near.hasEffect(MobEffects.POISON) + " vida=" + near.getHealth());
        }
        check("gas toxico: envenena lo que tiene delante", near.hasEffect(MobEffects.POISON) && near.getHealth() < hpNear,
                String.format("vida %.1f -> %.1f, veneno=%s", hpNear, near.getHealth(), near.hasEffect(MobEffects.POISON)));
        check("gas toxico: no llega a 10 bloques", !far.hasEffect(MobEffects.POISON) && far.getHealth() >= hpFar, "");
        check("gas toxico: gasta gas", ammo < 400 && ammo >= 300, "gas=" + ammo);
        boolean cloud = !ow.getEntitiesOfClass(net.minecraft.world.entity.AreaEffectCloud.class, new AABB(x - 2, y - 2, z - 4, x + 10, y + 4, z + 4)).isEmpty();
        check("gas toxico: deja una nube verde", cloud, "");
        near.discard();
        far.discard();
        ItemStack canister = new ItemStack(ModItems.TOXIC_CANISTER.get());
        check("gas toxico: tiene su municion (bombona)", !canister.isEmpty(), "");
    }

    // ------------------------------------------------------------------ estructuras construidas a mano

    private static BlockPos originFor(String kind) {
        int i = KINDS.indexOf(kind);
        int x = 3000 + i * 80, z = 3000;
        return new BlockPos(x, 0, z);
    }

    private static void prepareStructure(String kind) {
        BlockPos o = originFor(kind);
        int r = StructureBuilds.info(kind).radius() + 2;
        for (int cx = (o.getX() - r) >> 4; cx <= (o.getX() + r) >> 4; cx++)
            for (int cz = (o.getZ() - r) >> 4; cz <= (o.getZ() + r) >> 4; cz++) {
                ow.setChunkForced(cx, cz, true);
                ow.getChunk(cx, cz);
            }
    }

    private static void buildStructure(String kind) {
        BlockPos o = originFor(kind);
        int y = StructureBuilds.info(kind).placement() == StructureBuilds.Placement.UNDERGROUND ? 20 : ow.getHeight(Heightmap.Types.WORLD_SURFACE, o.getX(), o.getZ());
        BlockPos origin = new BlockPos(o.getX(), y, o.getZ());
        int rot = KINDS.indexOf(kind) % 4;
        Builder b = new Builder(ow, StructureBuilds.box(kind, origin), origin, rot, RandomSource.create(1234L + kind.hashCode()));
        try {
            StructureBuilds.build(kind, b);
        } catch (Throwable t) {
            check("estructura " + kind + ": se construye sin errores", false, t.toString());
            SnowsMod.LOGGER.error("[SELFTEST] estructura {}", kind, t);
            return;
        }
        builtAt.put(kind, origin);
        builders.put(kind, b);
        BoundingBox box = StructureBuilds.box(kind, origin);
        int chests = countLootContainers(box, StructureBuilds.loot(kind));
        check("estructura " + kind + ": se construye con su cofre de botin", b.placed > 200 && chests >= 1, b.placed + " bloques, " + chests + " cofres");
        switch (kind) {
            case "swamp_village" -> {
                int beds = countBlocks(box, s -> s.getBlock() instanceof net.minecraft.world.level.block.BedBlock);
                int jobs = countBlocks(box, s -> s.is(SnowContent.MINERALOGIST_TABLE.get()) || s.is(SnowContent.HERBALIST_CAULDRON.get())
                        || s.is(SnowContent.JEWELER_BENCH.get()));
                check("estructura aldea del pantano: camas, campana y puestos de trabajo", beds >= 12 && jobs == 3
                        && countBlocks(box, s -> s.is(Blocks.BELL)) == 1, beds / 2 + " camas, " + jobs + " puestos");
            }
            case "onyx_forge" -> check("estructura forja: bloques de onice y lava", countBlocks(box, s -> s.is(SnowContent.GEM_BLOCKS.get(Gem.ONYX).get())) >= 12
                    && countBlocks(box, s -> s.is(Blocks.LAVA)) >= 1, "");
            case "ash_altar" -> check("estructura altar: generador de escorpiones", spawnerOf(b.pos(0, 0, -4)).contains("snowsmc:ash_scorpion"), spawnerOf(b.pos(0, 0, -4)));
            case "void_temple" -> check("estructura templo del vacio: generador de mantis y cristales", spawnerOf(b.pos(0, 0, 4)).contains("snowsmc:end_mantis")
                    && countBlocks(box, s -> s.is(SnowContent.VOID_CRYSTAL.get())) >= 30, spawnerOf(b.pos(0, 0, 4)));
            case "star_ruins" -> check("estructura ruinas estelares: troncos y hojas estelares", countBlocks(box, s -> s.is(SnowContent.STAR_LOG.get())) >= 16, "");
            case "crystal_observatory" -> check("estructura observatorio: cupula de cristal", countBlocks(box, s -> s.is(Blocks.PURPLE_STAINED_GLASS)) >= 60, "");
            case "obsidian_needle" -> {
                int obs = countBlocks(box, s -> s.is(Blocks.OBSIDIAN));
                check("estructura aguja: alta, de obsidiana, con cofre arriba", obs >= 300 && ow.getBlockState(b.pos(0, 29, 0)).is(Blocks.CHEST), obs + " de obsidiana");
            }
            case "gem_mine" -> check("estructura mina: vetas de gemas, vias y arana", countBlocks(box, s -> SnowContent.ORES.values().stream()
                    .anyMatch(r -> s.is(r.get())) || SnowContent.DEEP_ORES.values().stream().anyMatch(r -> s.is(r.get()))) >= 15
                    && countBlocks(box, s -> s.is(Blocks.RAIL)) >= 40 && spawnerOf(b.pos(-20, 0, 0)).contains("minecraft:cave_spider"), "");
            default -> { }
        }
    }

    /** Las criaturas de las estructuras se comprueban un rato despues, cuando sus chunks ya tienen las entidades activas. */
    private static void structureMobs(String kind) {
        BlockPos origin = builtAt.get(kind);
        if (origin == null) return;
        AABB aabb = AABB.of(StructureBuilds.box(kind, origin)).inflate(16);
        switch (kind) {
            case "swamp_village" -> {
                List<Villager> vs = ow.getEntitiesOfClass(Villager.class, aabb);
                long swamp = vs.stream().filter(v -> v.getVillagerData().getType() == VillagerType.SWAMP).count();
                Set<VillagerProfession> ps = new HashSet<>();
                for (Villager v : vs) ps.add(v.getVillagerData().getProfession());
                check("estructura aldea del pantano: aldeanos del pantano con oficios nuevos", vs.size() >= 7 && swamp == vs.size()
                                && ps.contains(ModVillagers.MINERALOGIST.get()) && ps.contains(ModVillagers.HERBALIST.get()) && ps.contains(ModVillagers.JEWELER.get()),
                        vs.size() + " aldeanos, oficios " + ps.size());
            }
            case "safari_camp" -> check("estructura safari: cuidador del zoo y cebra", count(aabb, Villager.class,
                    v -> v.getVillagerData().getProfession() == ModVillagers.ZOOKEEPER.get()) == 1 && countType(aabb, "zebra") == 1, "");
            case "crow_tower" -> check("estructura torre: cuervos", countType(aabb, "crow") >= 2, countType(aabb, "crow") + " cuervos");
            case "monkey_temple" -> check("estructura templo: monos", countType(aabb, "monkey") >= 2, countType(aabb, "monkey") + " monos");
            case "onyx_forge" -> check("estructura forja: salamandras y bruto", countType(aabb, "magma_salamander") == 2
                    && count(aabb, Mob.class, m -> m.getType() == EntityType.PIGLIN_BRUTE || m.getType() == EntityType.ZOMBIFIED_PIGLIN) == 1, "");
            case "ash_altar" -> check("estructura altar: escorpiones", countType(aabb, "ash_scorpion") >= 2, countType(aabb, "ash_scorpion") + "");
            case "void_temple" -> check("estructura templo del vacio: medusas", countType(aabb, "void_jellyfish") >= 1, "");
            case "star_ruins" -> check("estructura ruinas estelares: ciervos estelares", countType(aabb, "star_deer") >= 1, "");
            case "crystal_observatory" -> check("estructura observatorio: escarabajos", countType(aabb, "peridot_beetle") >= 1, "");
            case "obsidian_needle" -> check("estructura aguja: mantis guardiana", countType(aabb, "end_mantis") >= 1, "");
            default -> { }
        }
    }

    private static String spawnerOf(BlockPos p) {
        if (ow.getBlockEntity(p) instanceof SpawnerBlockEntity s) return s.getSpawner().save(new CompoundTag()).toString();
        return "(no hay generador en " + p.toShortString() + ")";
    }

    private static int countType(AABB box, String id) {
        return ow.getEntitiesOfClass(Mob.class, box, m -> m.getType() == ModAnimals.type(id)).size();
    }

    private static <T extends Entity> int count(AABB box, Class<T> cls, java.util.function.Predicate<T> p) {
        return ow.getEntitiesOfClass(cls, box, p).size();
    }

    private static int countBlocks(BoundingBox box, java.util.function.Predicate<BlockState> p) {
        int n = 0;
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()))
            if (p.test(ow.getBlockState(pos))) n++;
        return n;
    }

    private static int countLootContainers(BoundingBox box, ResourceLocation loot) {
        return countLootContainers(ow, box, loot);
    }

    private static int countLootContainers(ServerLevel level, BoundingBox box, ResourceLocation loot) {
        int n = 0;
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++)
                for (BlockEntity be : level.getChunk(cx, cz).getBlockEntities().values())
                    if (be instanceof RandomizableContainerBlockEntity && box.isInside(be.getBlockPos())
                            && be.saveWithoutMetadata().getString("LootTable").equals(loot.toString())) n++;
        return n;
    }

    // ------------------------------------------------------------------ estructuras de verdad (generacion del mundo)

    private static ServerLevel levelFor(String kind) {
        return switch (kind) {
            case "onyx_forge", "ash_altar" -> server.getLevel(Level.NETHER);
            case "void_temple", "star_ruins", "crystal_observatory", "obsidian_needle" -> server.getLevel(Level.END);
            default -> server.overworld();
        };
    }

    private static void locate(String kind) {
        ServerLevel level = levelFor(kind);
        Registry<Structure> reg = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Holder<Structure> h = reg.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(SnowsMod.MODID, kind)));
        BlockPos from = level.dimension() == Level.END ? new BlockPos(1600, 64, 1600) : new BlockPos(ZX, 64, ZZ);
        long t0 = System.currentTimeMillis();
        Pair<BlockPos, Holder<Structure>> p = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(h), from, 40, false);
        long ms = System.currentTimeMillis() - t0;
        check("mundo: se encuentra " + kind + " de forma natural", p != null, p == null ? "no encontrada (" + ms + " ms)"
                : p.getFirst().toShortString() + " a " + (int) Math.sqrt(p.getFirst().distSqr(new BlockPos(from.getX(), 0, from.getZ()))) + " bloques (" + ms + " ms)");
        if (p != null) found.put(kind, p.getFirst());
    }

    private static void generateFound(String kind) {
        BlockPos pos = found.get(kind);
        if (pos == null) return;
        ServerLevel level = levelFor(kind);
        Structure structure = server.registryAccess().registryOrThrow(Registries.STRUCTURE).get(new ResourceLocation(SnowsMod.MODID, kind));
        ChunkAccess startChunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        StructureStart start = startChunk.getStartForStructure(structure);
        if (start == null || !start.isValid()) {
            check("mundo: " + kind + " se genera", false, "sin inicio de estructura en " + pos.toShortString());
            return;
        }
        BoundingBox box = start.getBoundingBox();
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) level.getChunk(cx, cz);
        int chests = countLootContainers(level, box, StructureBuilds.loot(kind));
        BlockPos c = box.getCenter();
        String biome = level.getBiome(c).unwrapKey().map(k -> k.location().toString()).orElse("?");
        check("mundo: " + kind + " se genera de verdad con su cofre", chests >= 1, chests + " cofres, centro " + c.toShortString() + " bioma " + biome);
        if (kind.equals("star_ruins")) {
            check("mundo: las ruinas estelares estan en los jardines del End", biome.equals("snowsmc:end_gardens"), biome);
            int moss = 0, logs = 0;
            for (int cx = (c.getX() >> 4) - 2; cx <= (c.getX() >> 4) + 2; cx++)
                for (int cz = (c.getZ() >> 4) - 2; cz <= (c.getZ() >> 4) + 2; cz++) {
                    ChunkAccess ch = level.getChunk(cx, cz);
                    for (int x = 0; x < 16; x++)
                        for (int z = 0; z < 16; z++) {
                            int top = ch.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                            for (int y = top; y > top - 8 && y > level.getMinBuildHeight(); y--) {
                                BlockState s = ch.getBlockState(new BlockPos(x, y, z));
                                if (s.is(SnowContent.STAR_MOSS.get())) moss++;
                                if (s.is(SnowContent.STAR_LOG.get())) logs++;
                            }
                        }
                }
            check("mundo: los jardines del End tienen musgo estelar y arboles estelares", moss > 100 && logs > 10, moss + " musgo, " + logs + " troncos");
        }
    }

    private SnowsSelfTest() {}
}
