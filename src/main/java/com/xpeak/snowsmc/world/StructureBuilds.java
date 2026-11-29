package com.xpeak.snowsmc.world;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.animal.ModAnimals;
import com.xpeak.snowsmc.gear.Gem;
import com.xpeak.snowsmc.registry.SnowContent;
import com.xpeak.snowsmc.village.ModVillagers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Las construcciones de todas las estructuras de Snow's MC+. */
public final class StructureBuilds {
    public enum Placement { SURFACE, UNDERGROUND, NETHER, END_FLOATING, DEEP, SKY, OCEAN_FLOOR, AQUA }

    public record Info(Placement placement, int radius, int up, int down) {}

    private static final Map<String, Info> INFO = new LinkedHashMap<>();

    static {
        INFO.put("swamp_village", new Info(Placement.SURFACE, 22, 12, 14));
        INFO.put("gem_mine", new Info(Placement.UNDERGROUND, 21, 6, 3));
        INFO.put("safari_camp", new Info(Placement.SURFACE, 16, 10, 1));
        INFO.put("crow_tower", new Info(Placement.SURFACE, 6, 22, 1));
        INFO.put("monkey_temple", new Info(Placement.SURFACE, 11, 12, 1));
        INFO.put("onyx_forge", new Info(Placement.NETHER, 10, 10, 10));
        INFO.put("ash_altar", new Info(Placement.NETHER, 8, 9, 10));
        INFO.put("void_temple", new Info(Placement.SURFACE, 11, 14, 12));
        INFO.put("star_ruins", new Info(Placement.SURFACE, 10, 12, 8));
        INFO.put("crystal_observatory", new Info(Placement.SURFACE, 9, 16, 8));
        INFO.put("obsidian_needle", new Info(Placement.SURFACE, 6, 34, 8));
        // v2: santuarios de las Gemas del Umbral (Nether), guaridas de jefes y la Ciudadela del Umbral (End)
        INFO.put("ember_citadel", new Info(Placement.NETHER, 15, 12, 14));
        INFO.put("blood_sanctum", new Info(Placement.NETHER, 14, 13, 14));
        INFO.put("ash_ruins", new Info(Placement.NETHER, 16, 13, 14));
        INFO.put("soul_cathedral", new Info(Placement.NETHER, 14, 18, 14));
        INFO.put("bone_ossuary", new Info(Placement.NETHER, 13, 12, 14));
        INFO.put("spore_hive", new Info(Placement.NETHER, 14, 14, 14));
        INFO.put("frost_fortress", new Info(Placement.SURFACE, 17, 15, 10));
        INFO.put("volcano_caldera", new Info(Placement.SURFACE, 17, 13, 10));
        INFO.put("ancient_grove", new Info(Placement.SURFACE, 16, 16, 2));
        INFO.put("salt_pyramid", new Info(Placement.SURFACE, 16, 16, 2));
        INFO.put("threshold_citadel", new Info(Placement.END_FLOATING, 23, 15, 13));
        // v3: la Camara de Pruebas (en 1.20.1 no existen las de Mojang)
        INFO.put("trial_chamber", new Info(Placement.DEEP, 22, 12, 3));
        // v4: la Sky Stairway (hasta el techo del mundo) y las aldeas de nubes de la dimension del cielo
        INFO.put("sky_stairway", new Info(Placement.SURFACE, 16, 270, 14));
        INFO.put("sky_village", new Info(Placement.SKY, 28, 12, 10));
        // v5: la Boveda del Guardian (cuevas profundas), el Santuario Hundido (fondo del mar) y las zonas de Aquaria
        INFO.put("keeper_vault", new Info(Placement.DEEP, 26, 13, 3));
        INFO.put("sunken_shrine", new Info(Placement.OCEAN_FLOOR, 7, 8, 9));
        INFO.put("aquaria_zone", new Info(Placement.AQUA, 46, 40, 10));
    }

    public static final List<String> KINDS = List.copyOf(INFO.keySet());

    public static Info info(String kind) {
        Info i = INFO.get(kind);
        if (i == null) throw new IllegalArgumentException("Estructura desconocida: " + kind);
        return i;
    }

    public static BoundingBox box(String kind, BlockPos o) {
        Info i = info(kind);
        int maxY = Math.min(o.getY() + i.up, 319); // la escalera llega hasta el techo del mundo
        return new BoundingBox(o.getX() - i.radius, o.getY() - i.down, o.getZ() - i.radius, o.getX() + i.radius, maxY, o.getZ() + i.radius);
    }

    public static ResourceLocation loot(String kind) {
        return new ResourceLocation(SnowsMod.MODID, "chests/" + kind);
    }

    public static void build(String kind, Builder b) {
        switch (kind) {
            case "swamp_village" -> swampVillage(b);
            case "gem_mine" -> gemMine(b);
            case "safari_camp" -> safariCamp(b);
            case "crow_tower" -> crowTower(b);
            case "monkey_temple" -> monkeyTemple(b);
            case "onyx_forge" -> onyxForge(b);
            case "ash_altar" -> ashAltar(b);
            case "void_temple" -> voidTemple(b);
            case "star_ruins" -> starRuins(b);
            case "crystal_observatory" -> crystalObservatory(b);
            case "obsidian_needle" -> obsidianNeedle(b);
            case "ember_citadel" -> StructureBuilds2.emberCitadel(b);
            case "blood_sanctum" -> StructureBuilds2.bloodSanctum(b);
            case "ash_ruins" -> StructureBuilds2.ashRuins(b);
            case "soul_cathedral" -> StructureBuilds2.soulCathedral(b);
            case "bone_ossuary" -> StructureBuilds2.boneOssuary(b);
            case "spore_hive" -> StructureBuilds2.sporeHive(b);
            case "frost_fortress" -> StructureBuilds2.frostFortress(b);
            case "volcano_caldera" -> StructureBuilds2.volcanoCaldera(b);
            case "ancient_grove" -> StructureBuilds2.ancientGrove(b);
            case "salt_pyramid" -> StructureBuilds2.saltPyramid(b);
            case "threshold_citadel" -> StructureBuilds2.thresholdCitadel(b);
            case "trial_chamber" -> StructureBuilds3.trialChamber(b);
            case "sky_stairway" -> StructureBuilds4.skyStairway(b);
            case "sky_village" -> StructureBuilds4.skyVillage(b);
            case "keeper_vault" -> StructureBuilds5.keeperVault(b);
            case "sunken_shrine" -> StructureBuilds5.sunkenShrine(b);
            case "aquaria_zone" -> StructureBuilds5.aquariaZone(b);
            default -> { }
        }
    }

    // ------------------------------------------------------------------ utilidades

    private static BlockState s(Block b) {
        return b.defaultBlockState();
    }

    private static BlockState pick(Builder b, Block... options) {
        return options[b.rnd.nextInt(options.length)].defaultBlockState();
    }

    private static BlockState log(Block b, Direction.Axis axis) {
        BlockState st = b.defaultBlockState();
        return st.hasProperty(RotatedPillarBlock.AXIS) ? st.setValue(RotatedPillarBlock.AXIS, axis) : st;
    }

    private static BlockState slab(Block b, SlabType t) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, t);
    }

    private static BlockState stair(Block b, Direction facing) {
        return b.defaultBlockState().setValue(StairBlock.FACING, facing);
    }

    private static BlockState hangingLantern(Block b) {
        return b.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    private static Direction dirOf(int dx, int dz) {
        if (dx > 0) return Direction.EAST;
        if (dx < 0) return Direction.WEST;
        return dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private static Block gemBlock(Gem g) {
        return SnowContent.GEM_BLOCKS.get(g).get();
    }

    // ------------------------------------------------------------------ superficie

    private record Hut(int x, int z, BlockState job, VillagerProfession prof, Block bed) {}

    /** Aldea del pantano: chozas de manglar sobre pilotes unidas por pasarelas, con campana en la plaza. */
    private static void swampVillage(Builder b) {
        BlockState plank = s(Blocks.MANGROVE_PLANKS);
        BlockState post = log(Blocks.MANGROVE_LOG, Direction.Axis.Y);
        Hut[] huts = {
                new Hut(-13, -12, s(SnowContent.HERBALIST_CAULDRON.get()), ModVillagers.HERBALIST.get(), Blocks.GREEN_BED),
                new Hut(13, -12, s(SnowContent.MINERALOGIST_TABLE.get()), ModVillagers.MINERALOGIST.get(), Blocks.BROWN_BED),
                new Hut(-14, 8, s(Blocks.BREWING_STAND), VillagerProfession.CLERIC, Blocks.PURPLE_BED),
                new Hut(14, 9, s(Blocks.BARREL).setValue(BarrelBlock.FACING, Direction.UP), VillagerProfession.FISHERMAN, Blocks.CYAN_BED),
                new Hut(0, -16, s(SnowContent.JEWELER_BENCH.get()), ModVillagers.JEWELER.get(), Blocks.YELLOW_BED),
                new Hut(0, 15, s(Blocks.COMPOSTER), VillagerProfession.FARMER, Blocks.LIME_BED),
        };
        for (Hut h : huts) {
            int dz = h.z > 0 ? -1 : 1; // la puerta mira hacia la plaza
            boardwalk(b, 0, 0, h.x, h.z + dz * 4, plank, post);
            hut(b, h, dz, plank, post);
        }
        // plaza
        b.air(-4, 1, -4, 4, 6, 4);
        b.fill(-4, 0, -4, 4, 0, 4, plank);
        for (int x = -4; x <= 4; x += 4)
            for (int z = -4; z <= 4; z += 4) b.pillarDown(x, -1, z, post, 16);
        b.set(0, 1, 0, s(Blocks.BELL).setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR).setValue(BellBlock.FACING, Direction.NORTH));
        for (int x = -4; x <= 4; x += 8)
            for (int z = -4; z <= 4; z += 8) {
                b.set(x, 1, z, s(Blocks.MANGROVE_FENCE));
                b.set(x, 2, z, s(Blocks.LANTERN));
            }
        b.set(2, 1, 2, s(Blocks.WATER_CAULDRON).setValue(LayeredCauldronBlock.LEVEL, 3));
        b.set(-2, 1, 2, s(Blocks.POTTED_RED_MUSHROOM));
        b.set(2, 1, -2, s(Blocks.POTTED_BLUE_ORCHID));

        b.villager(1, 1, -1, VillagerProfession.NONE, VillagerType.SWAMP);
        // nenufares sobre el agua cercana
        for (int i = 0; i < 70; i++) {
            int x = b.rnd.nextInt(41) - 20, z = b.rnd.nextInt(41) - 20;
            if (b.get(x, -1, z).is(Blocks.WATER) && b.get(x, 0, z).isAir()) b.set(x, 0, z, Blocks.LILY_PAD);
        }
    }

    private static void boardwalk(Builder b, int x1, int z1, int x2, int z2, BlockState plank, BlockState post) {
        int n = 0, sx = Integer.signum(x2 - x1), sz = Integer.signum(z2 - z1);
        int x = x1;
        while (true) {
            walkBlock(b, x, z1, plank, post, n++);
            if (x == x2) break;
            x += sx;
        }
        int z = z1;
        while (z != z2) {
            z += sz;
            walkBlock(b, x2, z, plank, post, n++);
        }
    }

    private static void walkBlock(Builder b, int x, int z, BlockState plank, BlockState post, int n) {
        b.air(x, 1, z, x, 3, z);
        b.set(x, 0, z, plank);
        if (n % 3 == 0) b.pillarDown(x, -1, z, post, 16);
    }

    private static void hut(Builder b, Hut h, int dz, BlockState plank, BlockState post) {
        int x = h.x, z = h.z;
        b.air(x - 4, 1, z - 4, x + 4, 8, z + 4);
        b.fill(x - 3, 0, z - 3, x + 3, 0, z + 3, plank);
        for (int cx = -3; cx <= 3; cx += 3)
            for (int cz = -3; cz <= 3; cz += 3) b.pillarDown(x + cx, -1, z + cz, post, 16);
        b.walls(x - 3, 1, z - 3, x + 3, 3, z + 3, s(Blocks.MUD_BRICKS));
        for (int cx = -3; cx <= 3; cx += 6)
            for (int cz = -3; cz <= 3; cz += 6) b.fill(x + cx, 1, z + cz, x + cx, 3, z + cz, post);
        // ventanas y puerta
        b.set(x - 3, 2, z, s(Blocks.AIR));
        b.set(x + 3, 2, z, s(Blocks.AIR));
        b.set(x, 2, z - dz * 3, s(Blocks.AIR));
        b.door(x, 1, z + dz * 3, Blocks.MANGROVE_DOOR, dz > 0 ? Direction.SOUTH : Direction.NORTH);
        // tejado escalonado
        for (int l = 0; l < 4; l++) {
            int r = 4 - l, y = 4 + l;
            b.fill(x - r, y, z - r, x + r, y, z + r, slab(Blocks.MANGROVE_SLAB, SlabType.BOTTOM));
            if (r > 1) b.fill(x - r + 1, y, z - r + 1, x + r - 1, y, z + r - 1, plank);
        }
        b.set(x, 7, z, plank);
        b.set(x, 8, z, s(Blocks.MOSS_CARPET));
        // interior
        b.bed(x + 1, 1, z - dz * 2, h.bed, Direction.EAST);
        b.set(x - 2, 1, z - dz * 2, h.job);
        b.chest(x - 2, 1, z, Direction.EAST, loot("swamp_village"));
        b.set(x, 3, z, hangingLantern(Blocks.LANTERN));
        b.set(x + 2, 1, z + dz, s(Blocks.POTTED_BROWN_MUSHROOM));
        b.villager(x, 1, z, h.prof, VillagerType.SWAMP);
    }

    /** Campamento de safari: tiendas, hoguera, corral con animales de la sabana, torre de vigia y el cuidador del zoo. */
    private static void safariCamp(Builder b) {
        b.air(-15, 0, -15, 15, 9, 15);
        for (int x = -13; x <= 13; x++)
            for (int z = -13; z <= 13; z++) if (b.rnd.nextInt(3) == 0) b.setIfSolid(x, -1, z, s(Blocks.COARSE_DIRT));
        b.set(0, -1, 0, s(Blocks.COBBLESTONE));
        b.set(0, 0, 0, s(Blocks.CAMPFIRE));
        b.set(-2, 0, 0, log(Blocks.STRIPPED_ACACIA_LOG, Direction.Axis.Z));
        b.set(2, 0, 0, log(Blocks.STRIPPED_ACACIA_LOG, Direction.Axis.Z));
        b.set(0, 0, -2, log(Blocks.STRIPPED_ACACIA_LOG, Direction.Axis.X));

        tent(b, -9, -6, Blocks.WHITE_WOOL, Blocks.WHITE_CARPET);
        b.bed(-9, 0, -7, Blocks.WHITE_BED, Direction.SOUTH);
        b.chest(-10, 0, -4, Direction.EAST, loot("safari_camp"));

        tent(b, 9, -6, Blocks.YELLOW_WOOL, Blocks.YELLOW_CARPET);
        b.bed(9, 0, -7, Blocks.YELLOW_BED, Direction.SOUTH);
        b.set(10, 0, -4, s(SnowContent.ZOOKEEPER_TROUGH.get()));
        b.villager(8, 0, -5, ModVillagers.ZOOKEEPER.get(), VillagerType.SAVANNA);

        tent(b, -9, 7, Blocks.BROWN_WOOL, Blocks.BROWN_CARPET);
        b.barrel(-10, 0, 7, loot("safari_camp"));
        b.set(-8, 0, 8, log(Blocks.HAY_BLOCK, Direction.Axis.Y));
        b.set(-8, 0, 6, log(Blocks.HAY_BLOCK, Direction.Axis.Y));

        // corral
        for (int x = 3; x <= 14; x++) {
            b.set(x, 0, 3, s(Blocks.ACACIA_FENCE));
            b.set(x, 0, 14, s(Blocks.ACACIA_FENCE));
        }
        for (int z = 3; z <= 14; z++) {
            b.set(3, 0, z, s(Blocks.ACACIA_FENCE));
            b.set(14, 0, z, s(Blocks.ACACIA_FENCE));
        }
        b.set(3, 0, 8, s(Blocks.ACACIA_FENCE_GATE).setValue(FenceGateBlock.FACING, Direction.EAST));
        b.set(13, 0, 13, log(Blocks.HAY_BLOCK, Direction.Axis.Y));
        b.set(12, 0, 13, log(Blocks.HAY_BLOCK, Direction.Axis.Y));
        b.set(5, 0, 12, s(Blocks.WATER_CAULDRON).setValue(LayeredCauldronBlock.LEVEL, 3));
        String[] big = {"giraffe", "elephant", "rhino", "ostrich", "lion"};
        b.animal("zebra", 8, 0, 6);
        b.animal(big[b.rnd.nextInt(big.length)], 9, 0, 10);
        b.animal("meerkat", 12, 0, 5);

        // torre de vigia
        for (int dx = 11; dx <= 13; dx += 2)
            for (int dz = -13; dz <= -11; dz += 2) b.fill(dx, 0, dz, dx, 5, dz, log(Blocks.ACACIA_LOG, Direction.Axis.Y));
        b.fill(12, 0, -12, 12, 5, -12, log(Blocks.ACACIA_LOG, Direction.Axis.Y));
        b.fill(10, 6, -14, 14, 6, -10, s(Blocks.ACACIA_PLANKS));
        b.walls(10, 7, -14, 14, 7, -10, s(Blocks.ACACIA_FENCE));
        for (int y = 0; y <= 6; y++) b.set(12, y, -11, s(Blocks.LADDER).setValue(LadderBlock.FACING, Direction.SOUTH));
        b.set(10, 8, -14, s(Blocks.LANTERN));
    }

    private static void tent(Builder b, int cx, int cz, Block wool, Block carpet) {
        for (int z = cz - 2; z <= cz + 2; z++) {
            for (int l = 0; l < 4; l++) {
                b.set(cx - 3 + l, l, z, s(wool));
                b.set(cx + 3 - l, l, z, s(wool));
            }
            b.fill(cx - 2, 0, z, cx + 2, 0, z, s(carpet));
        }
        b.set(cx - 4, 0, cz - 2, s(Blocks.ACACIA_FENCE));
        b.set(cx + 4, 0, cz + 2, s(Blocks.ACACIA_FENCE));
    }

    /** Torre de los cuervos: torre de piedra en ruinas con un cofre arriba y cuervos posados. */
    private static void crowTower(Builder b) {
        for (int y = -1; y <= 17; y++) {
            for (int x = -4; x <= 4; x++)
                for (int z = -4; z <= 4; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    BlockState st = pick(b, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS,
                            Blocks.MOSSY_STONE_BRICKS);
                    if (d <= 3.6 && d > 2.6) b.set(x, y, z, st);
                    else if (d <= 2.6) b.set(x, y, z, (y == -1) ? st : (y == 8 || y == 16) ? s(Blocks.SPRUCE_PLANKS) : s(Blocks.AIR));
                }
        }
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 3.6 && d > 2.6 && ((x + z) & 1) == 0) b.set(x, 18, z, s(Blocks.STONE_BRICKS));
            }
        b.air(0, 0, -3, 0, 1, -3);
        for (int y = 4; y <= 12; y += 8) {
            b.set(3, y, 0, s(Blocks.AIR));
            b.set(-3, y, 0, s(Blocks.AIR));
            b.set(0, y, 3, s(Blocks.AIR));
        }
        for (int y = 0; y <= 16; y++) b.set(0, y, 2, s(Blocks.LADDER).setValue(LadderBlock.FACING, Direction.NORTH));
        b.barrel(-2, 9, 0, loot("crow_tower"));
        b.set(2, 9, 0, s(Blocks.BONE_BLOCK));
        for (int i = 0; i < 6; i++) b.setIfAir(b.rnd.nextInt(5) - 2, 9 + b.rnd.nextInt(6), b.rnd.nextInt(3) - 2, s(Blocks.COBWEB));
        b.chest(-1, 17, 1, Direction.EAST, loot("crow_tower"));
        b.set(1, 17, 1, s(Blocks.HAY_BLOCK));
        b.animal("crow", 1, 17, -1);
        b.animal("crow", -1, 17, -1);
        b.animal("crow", 1, 18, 1);
    }

    /** Templo de los monos: piramide escalonada en la jungla, con camara secreta, santuario arriba y monos. */
    private static void monkeyTemple(Builder b) {
        int[][] tiers = {{8, 0, 1}, {6, 2, 3}, {4, 4, 5}};
        b.air(-10, 0, -10, 10, 11, 10);
        for (int[] t : tiers)
            for (int x = -t[0]; x <= t[0]; x++)
                for (int y = t[1]; y <= t[2]; y++)
                    for (int z = -t[0]; z <= t[0]; z++)
                        b.set(x, y, z, pick(b, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS));
        // camara interior y pasillo de entrada por el este
        b.air(-5, 0, -5, 5, 2, 5);
        b.air(6, 0, -1, 8, 1, 1);
        b.chest(-4, 0, 0, Direction.EAST, loot("monkey_temple"));
        b.barrel(-4, 0, 3, loot("monkey_temple"));
        b.set(-4, 0, -3, s(Blocks.MELON));
        b.set(3, 0, 4, s(Blocks.LANTERN));
        b.set(3, 0, -4, s(Blocks.LANTERN));
        b.set(0, 0, 0, s(Blocks.CHISELED_STONE_BRICKS));
        b.set(0, 1, 0, s(Blocks.GOLD_BLOCK));
        // escalera frontal hasta el santuario
        for (int i = 0; i < 6; i++) b.fill(-1, i, -9 + i, 1, i, -9 + i, stair(Blocks.MOSSY_STONE_BRICK_STAIRS, Direction.SOUTH));
        // santuario
        b.walls(-2, 6, -2, 2, 8, 2, s(Blocks.CHISELED_STONE_BRICKS));
        b.air(-1, 6, -1, 1, 8, 1);
        b.air(0, 6, -2, 0, 7, -2);
        b.fill(-3, 9, -3, 3, 9, 3, slab(Blocks.MOSSY_STONE_BRICK_SLAB, SlabType.BOTTOM));
        b.chest(0, 6, 1, Direction.NORTH, loot("monkey_temple"));
        b.set(-1, 6, 1, s(Blocks.LANTERN));
        b.set(1, 6, 1, s(Blocks.LANTERN));
        // enredaderas
        for (int i = 0; i < 50; i++) {
            int[] t = tiers[b.rnd.nextInt(tiers.length)];
            int x = b.rnd.nextInt(2 * t[0] + 1) - t[0];
            int y = t[1] + b.rnd.nextInt(2);
            boolean front = b.rnd.nextBoolean();
            int z = front ? -t[0] - 1 : t[0] + 1;
            BlockState vine = s(Blocks.VINE).setValue(front ? VineBlock.SOUTH : VineBlock.NORTH, true);
            b.setIfAir(x, y, z, vine);
        }
        b.animal("monkey", 5, 4, 5);
        b.animal("monkey", -5, 4, -5);
        b.animal("monkey", 7, 2, 4);
        b.animal("toucan", -6, 4, 5);
    }

    // ------------------------------------------------------------------ subterraneo

    /** Mina de gemas: camara central con la mesa del mineralogo y cuatro tuneles con vias y vetas de gemas. */
    private static void gemMine(Builder b) {
        Gem[] gems = {Gem.RUBY, Gem.SAPPHIRE, Gem.TOPAZ, Gem.JADE, Gem.OPAL};
        boolean deep = b.pos(0, 0, 0).getY() < 0;
        b.air(-5, 0, -5, 5, 4, 5);
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) b.set(x, -1, z, pick(b, Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.GRAVEL, Blocks.ANDESITE));
        for (int cx = -4; cx <= 4; cx += 8)
            for (int cz = -4; cz <= 4; cz += 8) b.fill(cx, 0, cz, cx, 3, cz, log(Blocks.OAK_LOG, Direction.Axis.Y));
        b.fill(-4, 4, -4, 4, 4, -4, log(Blocks.OAK_LOG, Direction.Axis.X));
        b.fill(-4, 4, 4, 4, 4, 4, log(Blocks.OAK_LOG, Direction.Axis.X));
        b.set(0, 0, 3, s(SnowContent.MINERALOGIST_TABLE.get()));
        b.chest(0, 0, -4, Direction.SOUTH, loot("gem_mine"));
        b.barrel(3, 0, -4, loot("gem_mine"));
        b.barrel(-3, 0, -4, loot("gem_mine"));
        b.set(2, 0, 2, s(Blocks.CRAFTING_TABLE));
        b.set(-2, 0, 2, s(Blocks.FURNACE));
        b.set(2, 3, 0, hangingLantern(Blocks.LANTERN));
        b.set(-2, 3, 0, hangingLantern(Blocks.LANTERN));
        // gemas incrustadas en las paredes de la camara
        for (int i = 0; i < 40; i++) {
            Gem g = gems[b.rnd.nextInt(gems.length)];
            int side = b.rnd.nextInt(4), t = b.rnd.nextInt(11) - 5, y = b.rnd.nextInt(5);
            int x = side == 0 ? -6 : side == 1 ? 6 : t, z = side == 2 ? -6 : side == 3 ? 6 : t;
            b.setIfSolid(x, y, z, ore(g, deep));
        }
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int d = 0; d < 4; d++) {
            int dx = dirs[d][0], dz = dirs[d][1];
            int px = Math.abs(dz), pz = Math.abs(dx);
            RailShape shape = dx != 0 ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH;
            for (int t = 6; t <= 20; t++) {
                int cx = dx * t, cz = dz * t;
                for (int w = -1; w <= 1; w++) {
                    b.air(cx + px * w, 0, cz + pz * w, cx + px * w, 2, cz + pz * w);
                    if (b.get(cx + px * w, -1, cz + pz * w).isAir()) b.set(cx + px * w, -1, cz + pz * w, s(Blocks.OAK_PLANKS));
                }
                if (t <= 18) b.set(cx, 0, cz, s(Blocks.RAIL).setValue(RailBlock.SHAPE, shape));
                if (t % 4 == 0) {
                    b.set(cx + px, 0, cz + pz, s(Blocks.OAK_FENCE));
                    b.set(cx + px, 1, cz + pz, s(Blocks.OAK_FENCE));
                    b.set(cx - px, 0, cz - pz, s(Blocks.OAK_FENCE));
                    b.set(cx - px, 1, cz - pz, s(Blocks.OAK_FENCE));
                    b.fill(cx - px, 2, cz - pz, cx + px, 2, cz + pz, s(Blocks.OAK_PLANKS));
                } else if (t % 4 == 2) {
                    b.set(cx + px, 1, cz + pz, s(Blocks.WALL_TORCH).setValue(WallTorchBlock.FACING, dirOf(-px, -pz)));
                }
                for (int y = 0; y <= 3; y++)
                    for (int w = -2; w <= 2; w += 4)
                        if (b.rnd.nextInt(9) == 0) b.setIfSolid(cx + px * w, y, cz + pz * w, ore(gems[b.rnd.nextInt(gems.length)], deep));
                if (b.rnd.nextInt(8) == 0) b.setIfSolid(cx, 3, cz, ore(gems[b.rnd.nextInt(gems.length)], deep));
            }
            int ex = dx * 20 + px, ez = dz * 20 + pz;
            if (d == 0 || d == 2) b.chest(ex, 0, ez, dirOf(-px, -pz), loot("gem_mine"));
            if (d == 1) {
                b.spawner(dx * 20, 0, dz * 20, EntityType.CAVE_SPIDER);
                for (int i = 0; i < 8; i++) b.setIfAir(dx * (16 + b.rnd.nextInt(5)), b.rnd.nextInt(3), dz * (16 + b.rnd.nextInt(5)) + (b.rnd.nextInt(3) - 1) * pz,
                        s(Blocks.COBWEB));
            }
            if (d == 3) b.set(ex, 0, ez, s(Blocks.AMETHYST_BLOCK));
        }
    }

    private static BlockState ore(Gem g, boolean deep) {
        if (deep && SnowContent.DEEP_ORES.containsKey(g)) return SnowContent.DEEP_ORES.get(g).get().defaultBlockState();
        return SnowContent.ORES.get(g).get().defaultBlockState();
    }

    // ------------------------------------------------------------------ Nether

    /** Forja de onice: plataforma de piedra negra con fragua de lava, yunque y guardian piglin. */
    private static void onyxForge(Builder b) {
        b.air(-7, 0, -7, 7, 8, 7);
        for (int x = -7; x <= 7; x++)
            for (int z = -7; z <= 7; z++)
                b.set(x, -1, z, pick(b, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.BLACKSTONE,
                        Blocks.POLISHED_BLACKSTONE_BRICKS));
        for (int x = -7; x <= 7; x += 7)
            for (int z = -7; z <= 7; z += 7) b.pillarDown(x, -2, z, log(Blocks.POLISHED_BASALT, Direction.Axis.Y), 10);
        // muros en ruinas con huecos de entrada
        for (int i = -7; i <= 7; i++) {
            if (Math.abs(i) <= 1) continue;
            int[][] edge = {{i, -7}, {i, 7}, {-7, i}, {7, i}};
            for (int[] e : edge) {
                int h = 1 + b.rnd.nextInt(4);
                b.fill(e[0], 0, e[1], e[0], h - 1, e[1], pick(b, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS));
            }
        }
        // fragua
        b.fill(-2, 0, 5, 2, 4, 5, s(Blocks.POLISHED_BLACKSTONE_BRICKS));
        b.fill(0, 5, 5, 0, 8, 5, s(Blocks.POLISHED_BLACKSTONE_BRICKS));
        b.fill(-1, 0, 2, 1, 0, 4, s(Blocks.BLACKSTONE));
        b.set(0, 0, 3, s(Blocks.LAVA));
        b.set(-2, 0, 3, s(Blocks.BLAST_FURNACE).setValue(BlastFurnaceBlock.FACING, Direction.NORTH));
        b.set(2, 0, 3, s(Blocks.BLAST_FURNACE).setValue(BlastFurnaceBlock.FACING, Direction.NORTH));
        b.set(2, 0, -1, s(Blocks.ANVIL));
        b.set(-2, 0, -1, s(Blocks.SMITHING_TABLE));
        b.chest(0, 0, -3, Direction.NORTH, loot("onyx_forge"));
        Block onyx = gemBlock(Gem.ONYX), citrine = gemBlock(Gem.CITRINE);
        for (int x = -5; x <= 5; x += 10)
            for (int z = -5; z <= 5; z += 10) {
                b.fill(x, 0, z, x, 2, z, s(onyx));
                b.set(x, 3, z, s(Blocks.SOUL_LANTERN));
            }
        b.set(0, 1, 4, s(citrine));
        b.set(-1, 1, 4, s(Blocks.GILDED_BLACKSTONE));
        b.set(1, 1, 4, s(Blocks.GILDED_BLACKSTONE));
        b.animal("magma_salamander", 3, 0, 1);
        b.animal("magma_salamander", -3, 0, 1);
        b.mob(EntityType.PIGLIN_BRUTE, 0, 0, -5, null);
    }

    /** Altar de ceniza: plataforma de basalto con pilares de hueso, fuego de almas y escorpiones. */
    private static void ashAltar(Builder b) {
        b.disc(0, -1, 0, 6, s(Blocks.BASALT), false);
        for (int y = 0; y <= 7; y++) b.disc(0, y, 0, 6, s(Blocks.AIR), false);
        b.disc(0, -1, 0, 6, s(Blocks.SMOOTH_BASALT), true);
        for (int x = -5; x <= 5; x += 5)
            for (int z = -5; z <= 5; z += 5) if (x != 0 || z != 0) b.pillarDown(x, -2, z, log(Blocks.BASALT, Direction.Axis.Y), 10);
        for (int x = -4; x <= 4; x += 8)
            for (int z = -4; z <= 4; z += 8) {
                b.fill(x, 0, z, x, 4, z, log(Blocks.BONE_BLOCK, Direction.Axis.Y));
                b.set(x, 5, z, s(Blocks.SOUL_LANTERN));
            }
        b.fill(-1, 0, -1, 1, 0, 1, s(Blocks.POLISHED_BLACKSTONE));
        b.chest(0, 1, 0, Direction.NORTH, loot("ash_altar"));
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 1.6 && d <= 2.8 && (x + z) % 2 == 0) {
                    b.set(x, -1, z, s(Blocks.SOUL_SOIL));
                    b.set(x, 0, z, s(Blocks.SOUL_FIRE));
                }
            }
        b.spawner(0, 0, -4, ModAnimals.type("ash_scorpion"));
        b.animal("ash_scorpion", 4, 0, 0);
        b.animal("ash_scorpion", -4, 0, 0);
    }

    // ------------------------------------------------------------------ End

    /** Templo del vacio (pantano del vacio): templo de purpura flotante con cristales del vacio y mantis. */
    private static void voidTemple(Builder b) {
        BlockState purpur = s(Blocks.PURPUR_BLOCK), crystal = s(SnowContent.VOID_CRYSTAL.get());
        b.air(-8, 0, -8, 8, 12, 8);
        for (int x = -8; x <= 8; x++)
            for (int z = -8; z <= 8; z++) b.set(x, -1, z, (Math.abs(x) == 8 || Math.abs(z) == 8) ? s(Blocks.OBSIDIAN) : purpur);
        b.fill(-5, -1, -5, 5, -1, 5, s(Blocks.END_STONE_BRICKS));
        for (int x = -8; x <= 8; x += 4)
            for (int z = -8; z <= 8; z += 4) b.pillarDown(x, -2, z, s(Blocks.OBSIDIAN), 12);
        for (int x = -7; x <= 7; x += 14)
            for (int z = -7; z <= 7; z += 14) {
                b.fill(x, 0, z, x, 7, z, s(Blocks.PURPUR_PILLAR));
                b.set(x, 8, z, s(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
            }
        b.walls(-6, 0, -6, 6, 5, 6, purpur);
        for (int i = -5; i <= 5; i += 2) {
            b.fill(i, 2, -6, i, 3, -6, crystal);
            b.fill(i, 2, 6, i, 3, 6, crystal);
            b.fill(-6, 2, i, -6, 3, i, crystal);
            b.fill(6, 2, i, 6, 3, i, crystal);
        }
        b.air(-1, 0, -6, 1, 2, -6);
        b.fill(-6, 6, -6, 6, 6, 6, purpur);
        b.fill(-4, 7, -4, 4, 7, 4, slab(Blocks.PURPUR_SLAB, SlabType.BOTTOM));
        b.set(0, 7, 0, crystal);
        b.set(0, 0, 0, s(Blocks.OBSIDIAN));
        b.chest(0, 1, 0, Direction.NORTH, loot("void_temple"));
        for (int x = -3; x <= 3; x += 6)
            for (int z = -3; z <= 3; z += 6) b.fill(x, 0, z, x, 2, z, crystal);
        b.set(0, 5, 0, hangingLantern(Blocks.SOUL_LANTERN));
        b.spawner(0, 0, 4, ModAnimals.type("end_mantis"));
        for (int i = 0; i < 30; i++) {
            int x = b.rnd.nextInt(21) - 10, z = b.rnd.nextInt(21) - 10;
            if (Math.abs(x) > 8 || Math.abs(z) > 8) b.setIfSolid(x, -1, z, s(SnowContent.VOID_MUD.get()));
        }
        b.animal("void_jellyfish", 10, 3, 0);
        b.animal("void_jellyfish", -10, 4, 2);
    }

    /** Ruinas estelares (jardines del End): circulo de pilares de madera estelar rotos y un pequeno santuario. */
    private static void starRuins(Builder b) {
        BlockState moss = s(SnowContent.STAR_MOSS.get()), planks = s(SnowContent.STAR_PLANKS.get());
        BlockState logY = log(SnowContent.STAR_LOG.get(), Direction.Axis.Y);
        b.air(-9, 0, -9, 9, 11, 9);
        for (int x = -8; x <= 8; x++)
            for (int z = -8; z <= 8; z++) {
                if (x * x + z * z > 64) continue;
                BlockState top = b.rnd.nextInt(3) == 0 ? planks : b.rnd.nextInt(2) == 0 ? moss : s(Blocks.END_STONE_BRICKS);
                if (b.get(x, -1, z).isAir()) {
                    b.set(x, -1, z, top);
                    b.pillarDown(x, -2, z, s(Blocks.END_STONE), 6);
                } else b.setIfSolid(x, -1, z, top);
            }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            int x = (int) Math.round(Math.cos(a) * 7), z = (int) Math.round(Math.sin(a) * 7);
            int h = 2 + b.rnd.nextInt(7);
            b.fill(x, 0, z, x, h - 1, z, logY);
            if (h >= 6) {
                b.fill(x - 1, h, z - 1, x + 1, h, z + 1, Builder.persistent(SnowContent.STAR_LEAVES.get()));
                b.set(x, h + 1, z, Builder.persistent(SnowContent.STAR_LEAVES.get()));
            }
        }
        b.fill(-3, 0, 5, 1, 0, 5, log(SnowContent.STAR_LOG.get(), Direction.Axis.X));
        b.fill(-1, 0, -1, 1, 0, 1, planks);
        b.chest(0, 1, 0, Direction.SOUTH, loot("star_ruins"));
        b.set(1, 1, 1, s(SnowContent.VOID_CRYSTAL.get()));
        b.set(-1, 1, -1, s(SnowContent.VOID_CRYSTAL.get()));
        for (int i = 0; i < 24; i++) {
            int x = b.rnd.nextInt(15) - 7, z = b.rnd.nextInt(15) - 7;
            if (b.get(x, -1, z).is(SnowContent.STAR_MOSS.get())) b.setIfAir(x, 0, z, s(SnowContent.STAR_FLOWER.get()));
        }
        b.animal("star_deer", 4, 0, -4);
        b.animal("star_deer", -4, 0, -3);
    }

    /** Observatorio de cristal (bosque de cristal): torre redonda con cupula de cristal morado y telescopio. */
    private static void crystalObservatory(Builder b) {
        b.air(-7, 0, -7, 7, 10, 7);
        b.disc(0, -1, 0, 6, s(Blocks.END_STONE_BRICKS), false);
        for (int x = -6; x <= 6; x += 6)
            for (int z = -6; z <= 6; z += 6) b.pillarDown(x, -2, z, s(Blocks.END_STONE_BRICKS), 8);
        for (int y = 0; y <= 3; y++) b.disc(0, y, 0, 6, s(Blocks.END_STONE_BRICKS), true);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            int x = (int) Math.round(Math.cos(a) * 6), z = (int) Math.round(Math.sin(a) * 6);
            if (i % 3 != 0) b.fill(x, 1, z, x, 2, z, s(Blocks.PURPLE_STAINED_GLASS));
        }
        b.air(0, 0, -6, 0, 1, -6);
        b.air(0, 0, -5, 0, 1, -5);
        for (int y = 4; y <= 9; y++) {
            double outer = Math.sqrt(Math.max(0, 36 - (y - 3) * (y - 3)));
            double inner = y == 9 ? -1 : Math.sqrt(Math.max(0, 36 - (y - 2) * (y - 2))) - 0.6;
            for (int x = -6; x <= 6; x++)
                for (int z = -6; z <= 6; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    if (d <= outer + 0.3 && d > inner) b.set(x, y, z, s(Blocks.PURPLE_STAINED_GLASS));
                }
        }
        // telescopio
        b.set(0, 0, 0, s(Blocks.END_STONE_BRICK_WALL));
        b.set(0, 1, 0, s(Blocks.PURPUR_PILLAR));
        b.set(0, 2, 1, s(Blocks.PURPUR_PILLAR));
        b.set(0, 3, 2, s(Blocks.AMETHYST_BLOCK));
        b.set(0, 4, 3, s(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
        b.set(3, 0, 2, s(SnowContent.JEWELER_BENCH.get()));
        b.chest(-3, 0, 2, Direction.EAST, loot("crystal_observatory"));
        b.set(-3, 0, -2, s(Blocks.LECTERN).setValue(LecternBlock.FACING, Direction.EAST));
        for (int i = 0; i < 10; i++) {
            int x = b.rnd.nextInt(9) - 4, z = b.rnd.nextInt(9) - 4;
            if (x * x + z * z >= 9) b.setIfAir(x, 0, z, s(Blocks.AMETHYST_CLUSTER).setValue(AmethystClusterBlock.FACING, Direction.UP));
        }
        b.set(4, 0, -3, s(SnowContent.VOID_CRYSTAL.get()));
        b.set(-4, 0, -3, s(SnowContent.VOID_CRYSTAL.get()));
        b.animal("peridot_beetle", 2, 0, -2);
        b.animal("peridot_beetle", -2, 0, 3);
    }

    /** Aguja de obsidiana (picos de obsidiana): aguja enorme con un cofre en la base y otro en la punta. */
    private static void obsidianNeedle(Builder b) {
        b.disc(0, -1, 0, 5, s(Blocks.OBSIDIAN), false);
        for (int x = -4; x <= 4; x += 4)
            for (int z = -4; z <= 4; z += 4) b.pillarDown(x, -2, z, s(Blocks.OBSIDIAN), 8);
        for (int y = 0; y <= 27; y++) {
            double r = 4.2 * (1.0 - y / 30.0) + 0.6;
            for (int x = -5; x <= 5; x++)
                for (int z = -5; z <= 5; z++)
                    if (Math.sqrt(x * x + z * z) <= r) b.set(x, y, z, b.rnd.nextInt(6) == 0 ? s(Blocks.CRYING_OBSIDIAN) : s(Blocks.OBSIDIAN));
        }
        b.air(-1, 0, -1, 1, 2, 1);
        b.air(0, 0, -4, 0, 1, -2);
        b.chest(0, 0, 1, Direction.NORTH, loot("obsidian_needle"));
        b.set(0, 2, 0, hangingLantern(Blocks.SOUL_LANTERN));
        b.fill(-2, 28, -2, 2, 28, 2, s(Blocks.OBSIDIAN));
        b.chest(0, 29, 0, Direction.NORTH, loot("obsidian_needle"));
        for (int x = -2; x <= 2; x += 4)
            for (int z = -2; z <= 2; z += 4) b.set(x, 29, z, s(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
        b.animal("end_mantis", 0, 0, -1);
    }

    private StructureBuilds() {}
}
