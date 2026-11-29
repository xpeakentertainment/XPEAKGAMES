package com.xpeak.snowsmc.world;

import com.xpeak.snowsmc.story.Codex;
import com.xpeak.snowsmc.story.StoryContent;
import com.xpeak.snowsmc.story.ThresholdGem;
import com.xpeak.snowsmc.story.ThresholdPortal;
import com.xpeak.snowsmc.story.ThresholdSocketBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Estructuras de la version 2: santuarios de las Gemas del Umbral (Nether), guaridas de jefes y la Ciudadela del Umbral (End). */
final class StructureBuilds2 {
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

    /** Suelo redondo o cuadrado con hueco de aire encima (las arenas del Nether se excavan en la roca). */
    private static void arena(Builder b, int r, int h, boolean round, BlockState floor, BlockState wall, int supports) {
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (round && d > r + 0.4) continue;
                b.fill(x, 0, z, x, h, z, Blocks.AIR);
                b.set(x, -1, z, floor);
                boolean edge = round ? d > r - 0.9 : (Math.abs(x) == r || Math.abs(z) == r);
                if (edge) b.fill(x, 0, z, x, 1 + b.rnd.nextInt(Math.max(1, h / 2)), z, wall);
            }
        for (int x = -r; x <= r; x += Math.max(4, r / 2))
            for (int z = -r; z <= r; z += Math.max(4, r / 2)) b.pillarDown(x, -2, z, wall, supports);
    }

    private static void loot(Builder b, int x, int y, int z, Direction f, String kind) {
        b.chest(x, y, z, f, StructureBuilds.loot(kind));
    }

    // ------------------------------------------------------------------ Nether: santuarios de las gemas

    static void emberCitadel(Builder b) {
        BlockState floor = s(Blocks.POLISHED_BLACKSTONE_BRICKS), wall = s(Blocks.NETHER_BRICKS);
        arena(b, 14, 11, false, floor, wall, 12);
        for (int i = -13; i <= 13; i++) {
            b.set(i, -1, 7, s(Blocks.MAGMA_BLOCK));
            b.set(i, -1, -7, s(Blocks.MAGMA_BLOCK));
        }
        for (int i = -10; i <= 10; i += 5) {
            b.set(i, -1, 7, s(Blocks.LAVA));
            b.set(i, -1, -7, s(Blocks.LAVA));
        }
        for (int x = -14; x <= 14; x += 28)
            for (int z = -14; z <= 14; z += 28) {
                b.fill(x - 1, 0, z - 1, x + 1, 9, z + 1, s(Blocks.RED_NETHER_BRICKS));
                b.set(x, 10, z, s(Blocks.NETHERRACK));
                b.set(x, 11, z, s(Blocks.FIRE));
            }
        b.air(-1, 0, -14, 1, 3, -14);
        b.fill(-3, 0, 9, 3, 0, 12, s(Blocks.GILDED_BLACKSTONE));
        b.fill(-2, 1, 11, 2, 4, 11, s(Blocks.RED_NETHER_BRICKS));
        b.set(0, 1, 10, s(Blocks.GOLD_BLOCK));
        loot(b, 0, 2, 10, Direction.NORTH, "ember_citadel");
        b.set(-3, 1, 10, s(Blocks.SOUL_LANTERN));
        b.set(3, 1, 10, s(Blocks.SOUL_LANTERN));
        b.boss("ember_lord", 0, 0, 0);
        b.animal("ember_walker", 8, 0, -10);
    }

    static void bloodSanctum(Builder b) {
        BlockState floor = s(StoryContent.BLOOD_STONE.get()), wall = s(Blocks.RED_NETHER_BRICKS);
        arena(b, 13, 12, true, floor, wall, 12);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            int x = (int) Math.round(Math.cos(a) * 9), z = (int) Math.round(Math.sin(a) * 9);
            b.fill(x, 0, z, x, 7, z, s(Blocks.CRIMSON_HYPHAE));
            b.set(x, 8, z, s(StoryContent.BLOOD_STONE.get()));
            b.set(x, 9, z, s(StoryContent.BLOOD_CRYSTAL.get()));
        }
        b.fill(-3, 0, 8, 3, 0, 11, s(Blocks.NETHER_WART_BLOCK));
        b.fill(-1, 1, 10, 1, 3, 10, s(Blocks.RED_NETHER_BRICKS));
        b.set(0, 4, 10, s(StoryContent.BLOOD_CRYSTAL.get()));
        loot(b, 0, 1, 9, Direction.NORTH, "blood_sanctum");
        for (int i = 0; i < 20; i++) {
            int x = b.rnd.nextInt(21) - 10, z = b.rnd.nextInt(21) - 10;
            b.setIfAir(x, 0, z, s(StoryContent.BLOOD_CRYSTAL.get()));
        }
        b.boss("blood_queen", 0, 0, 0);
    }

    static void ashRuins(Builder b) {
        BlockState floor = s(StoryContent.ASH_BLOCK.get()), wall = s(Blocks.BASALT);
        arena(b, 15, 12, true, floor, s(Blocks.POLISHED_BASALT), 12);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            int x = (int) Math.round(Math.cos(a) * 12), z = (int) Math.round(Math.sin(a) * 12);
            int h = 3 + b.rnd.nextInt(7);
            b.fill(x, 0, z, x, h, z, log(Blocks.POLISHED_BASALT, Direction.Axis.Y));
            if (h > 6) b.set(x, h + 1, z, s(Blocks.SOUL_LANTERN));
        }
        for (int i = 0; i < 40; i++) {
            int x = b.rnd.nextInt(27) - 13, z = b.rnd.nextInt(27) - 13;
            b.setIfSolid(x, -1, z, pick(b, Blocks.SMOOTH_BASALT, Blocks.BLACKSTONE, Blocks.MAGMA_BLOCK));
        }
        b.fill(-2, 0, -2, 2, 0, 2, s(Blocks.POLISHED_BLACKSTONE));
        loot(b, 0, 1, -12, Direction.SOUTH, "ash_ruins");
        b.boss("ash_colossus", 0, 1, 0);
        b.animal("ash_wraith", 6, 4, 6);
    }

    static void soulCathedral(Builder b) {
        BlockState floor = s(Blocks.SOUL_SOIL), wall = s(Blocks.POLISHED_BLACKSTONE_BRICKS);
        arena(b, 13, 16, false, floor, wall, 12);
        for (int z = -10; z <= 10; z += 4)
            for (int x = -7; x <= 7; x += 14) {
                b.fill(x, 0, z, x, 12, z, log(Blocks.POLISHED_BASALT, Direction.Axis.Y));
                b.set(x, 13, z, s(Blocks.SOUL_LANTERN).setValue(LanternBlock.HANGING, false));
                b.set(x, -1, z, s(Blocks.SOUL_SAND));
                b.set(x + (x > 0 ? -1 : 1), 0, z, s(Blocks.SOUL_CAMPFIRE));
            }
        for (int x = -6; x <= 6; x++) b.fill(x, 14 + (6 - Math.abs(x)) / 3, -12, x, 14 + (6 - Math.abs(x)) / 3, 12, s(Blocks.POLISHED_BLACKSTONE_BRICK_SLAB));
        b.fill(-2, 0, 10, 2, 2, 12, s(Blocks.CHISELED_POLISHED_BLACKSTONE));
        loot(b, 0, 3, 11, Direction.NORTH, "soul_cathedral");
        b.boss("soul_reaper", 0, 3, 0);
    }

    static void boneOssuary(Builder b) {
        BlockState floor = s(Blocks.BONE_BLOCK), wall = s(Blocks.BONE_BLOCK);
        arena(b, 12, 11, false, s(Blocks.SOUL_SOIL), wall, 12);
        for (int x = -12; x <= 12; x++)
            for (int z = -12; z <= 12; z++) if ((x + z) % 3 == 0) b.set(x, -1, z, floor);
        for (int i = -9; i <= 9; i += 6) {
            b.fill(i, 0, -9, i, 6, -9, wall);
            b.fill(i, 0, 9, i, 6, 9, wall);
            b.set(i, 7, -9, s(Blocks.SKELETON_SKULL));
            b.set(i, 7, 9, s(Blocks.WITHER_SKELETON_SKULL));
        }
        for (int i = 0; i < 25; i++) b.setIfAir(b.rnd.nextInt(23) - 11, 0, b.rnd.nextInt(23) - 11, s(Blocks.SKELETON_SKULL));
        b.fill(-2, 0, 9, 2, 2, 11, s(Blocks.BONE_BLOCK));
        loot(b, 0, 3, 10, Direction.NORTH, "bone_ossuary");
        b.spawner(0, 0, -11, EntityType.WITHER_SKELETON);
        b.boss("bone_king", 0, 0, 0);
    }

    static void sporeHive(Builder b) {
        BlockState cap = s(StoryContent.SPORE_CAP.get());
        arena(b, 13, 13, true, s(StoryContent.SPORE_MOSS.get()), cap, 12);
        for (int y = 6; y <= 13; y++) {
            double r = Math.sqrt(Math.max(0, 169 - (y - 1) * (y - 1) * 1.1));
            b.disc(0, y, 0, r, cap, true);
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            int x = (int) Math.round(Math.cos(a) * 7), z = (int) Math.round(Math.sin(a) * 7);
            b.fill(x, 0, z, x, 8, z, s(Blocks.MUSHROOM_STEM));
            b.set(x, 9, z, s(Blocks.SHROOMLIGHT));
        }
        for (int i = 0; i < 30; i++) b.setIfAir(b.rnd.nextInt(21) - 10, 0, b.rnd.nextInt(21) - 10, s(Blocks.WARPED_ROOTS));
        loot(b, 0, 0, 10, Direction.NORTH, "spore_hive");
        b.boss("spore_mother", 0, 0, 0);
        b.animal("glow_toad", 5, 0, -5);
        b.animal("glow_toad", -5, 0, 5);
    }

    // ------------------------------------------------------------------ guaridas de jefes del mundo normal

    static void frostFortress(Builder b) {
        BlockState packed = s(Blocks.PACKED_ICE), blue = s(Blocks.BLUE_ICE), snow = s(Blocks.SNOW_BLOCK);
        b.air(-16, 0, -16, 16, 14, 16);
        b.fill(-15, -1, -15, 15, -1, 15, snow);
        b.foundation(-15, -15, 15, 15, -2, packed, 8);
        b.walls(-14, 0, -14, 14, 6, 14, packed);
        for (int x = -14; x <= 14; x += 2) {
            b.set(x, 7, -14, blue);
            b.set(x, 7, 14, blue);
            b.set(-14, 7, x, blue);
            b.set(14, 7, x, blue);
        }
        for (int x = -14; x <= 14; x += 28)
            for (int z = -14; z <= 14; z += 28) {
                b.fill(x - 2, 0, z - 2, x + 2, 10, z + 2, blue);
                for (int h = 0; h < 4; h++) b.set(x, 11 + h, z, packed);
            }
        b.air(-2, 0, -14, 2, 4, -14);
        b.fill(-3, 0, 10, 3, 1, 12, blue);
        loot(b, 0, 2, 11, Direction.NORTH, "frost_fortress");
        for (int i = 0; i < 6; i++) b.set(b.rnd.nextInt(21) - 10, 0, b.rnd.nextInt(21) - 10, s(Blocks.ICE));
        b.boss("glacier_titan", 0, 0, 0);
        b.animal("frost_wraith", 6, 3, 6);
    }

    static void volcanoCaldera(Builder b) {
        b.air(-16, 0, -16, 16, 12, 16);
        for (int y = 0; y <= 8; y++) {
            double outer = 16 - y * 0.6, inner = 11.5 - y * 0.15;
            for (int x = -16; x <= 16; x++)
                for (int z = -16; z <= 16; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    if (d <= outer && d > inner) b.set(x, y, z, pick(b, Blocks.BASALT, Blocks.BLACKSTONE, Blocks.BLACKSTONE, Blocks.MAGMA_BLOCK));
                }
        }
        b.disc(0, -1, 0, 11.5, s(Blocks.BLACKSTONE), false);
        for (int x = -11; x <= 11; x++)
            for (int z = -11; z <= 11; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 9.6 && d <= 11.5) b.set(x, -1, z, s(Blocks.LAVA));
            }
        b.foundation(-16, -16, 16, 16, -2, s(Blocks.BASALT), 8);
        b.air(-1, 0, -16, 1, 3, -9);
        b.fill(-1, -1, -11, 1, -1, -9, s(Blocks.BASALT));
        loot(b, 0, 0, 7, Direction.NORTH, "volcano_caldera");
        b.boss("magma_wyrm", 0, 0, 0);
        b.animal("magma_crab", 5, 0, 3);
    }

    static void ancientGrove(Builder b) {
        b.air(-16, 0, -16, 16, 16, 16);
        b.disc(0, -1, 0, 13, s(Blocks.MOSSY_COBBLESTONE), false);
        b.disc(0, -1, 0, 10, s(Blocks.MOSS_BLOCK), false);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            int x = (int) Math.round(Math.cos(a) * 12), z = (int) Math.round(Math.sin(a) * 12);
            b.fill(x - 1, 0, z - 1, x + 1, 10, z + 1, log(Blocks.DARK_OAK_LOG, Direction.Axis.Y));
            BlockState leaves = Builder.persistent(i % 2 == 0 ? StoryContent.RED_MAPLE_LEAVES.get() : StoryContent.GOLDEN_MAPLE_LEAVES.get());
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++)
                    for (int dy = 10; dy <= 13; dy++)
                        if (dx * dx + dz * dz + (dy - 11) * (dy - 11) * 2 <= 12) b.setIfAir(x + dx, dy, z + dz, leaves);
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.3;
            b.fill((int) Math.round(Math.cos(a) * 6), 0, (int) Math.round(Math.sin(a) * 6), (int) Math.round(Math.cos(a) * 6), 2,
                    (int) Math.round(Math.sin(a) * 6), s(Blocks.MOSSY_STONE_BRICKS));
        }
        loot(b, 0, 0, 8, Direction.NORTH, "ancient_grove");
        b.boss("autumn_guardian", 0, 0, 0);
        b.animal("leaf_sprite", 4, 3, 4);
        b.animal("leaf_sprite", -4, 3, -4);
    }

    static void saltPyramid(Builder b) {
        BlockState salt = s(StoryContent.SALT_BLOCK.get()), sand = s(Blocks.SMOOTH_SANDSTONE);
        b.air(-16, 0, -16, 16, 16, 16);
        for (int y = 0; y <= 14; y++) {
            int r = 15 - y;
            b.fill(-r, y, -r, r, y, r, y % 3 == 2 ? sand : salt);
        }
        b.air(-9, 0, -9, 9, 5, 9);
        b.fill(-9, -1, -9, 9, -1, 9, s(Blocks.CHISELED_SANDSTONE));
        b.air(-1, 0, -15, 1, 3, -10);
        for (int x = -8; x <= 8; x += 8) {
            b.fill(x, 0, 8, x, 4, 8, s(Blocks.CUT_SANDSTONE));
            b.set(x, 5, 8, s(Blocks.LANTERN));
        }
        b.fill(-2, 0, 6, 2, 1, 8, s(Blocks.GOLD_BLOCK));
        loot(b, 0, 2, 7, Direction.NORTH, "salt_pyramid");
        for (int i = 0; i < 10; i++) b.setIfAir(b.rnd.nextInt(17) - 8, 0, b.rnd.nextInt(17) - 8, s(StoryContent.SALT_CRYSTAL.get()));
        b.boss("salt_pharaoh", 0, 0, 0);
        b.animal("salt_mummy", 6, 0, -6);
        b.animal("salt_mummy", -6, 0, -6);
    }

    // ------------------------------------------------------------------ End: Ciudadela del Umbral (con el portal)

    static void thresholdCitadel(Builder b) {
        BlockState bricks = s(Blocks.END_STONE_BRICKS), purpur = s(Blocks.PURPUR_BLOCK), obsidian = s(Blocks.OBSIDIAN);
        // isla propia
        for (int x = -22; x <= 22; x++)
            for (int z = -22; z <= 22; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 22) continue;
                int depth = (int) (2 + 10 * (1 - d / 22));
                for (int y = 1; y <= depth; y++) b.set(x, -y, z, y == 1 ? bricks : s(Blocks.END_STONE));
            }
        // gran salon
        b.air(-16, 0, -16, 16, 14, 16);
        b.walls(-16, 0, -16, 16, 9, 16, bricks);
        for (int x = -16; x <= 16; x += 4) {
            b.fill(x, 0, -16, x, 11, -16, s(Blocks.PURPUR_PILLAR));
            b.fill(x, 0, 16, x, 11, 16, s(Blocks.PURPUR_PILLAR));
            b.fill(-16, 0, x, -16, 11, x, s(Blocks.PURPUR_PILLAR));
            b.fill(16, 0, x, 16, 11, x, s(Blocks.PURPUR_PILLAR));
        }
        b.fill(-16, 10, -16, 16, 10, 16, purpur);
        b.fill(-12, 11, -12, 12, 11, 12, s(Blocks.PURPUR_SLAB).setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        for (int i = -12; i <= 12; i += 6) {
            b.set(i, 9, -15, s(Blocks.END_ROD));
            b.set(i, 9, 15, s(Blocks.END_ROD));
        }
        b.air(-2, 0, -16, 2, 4, -16);
        b.fill(-2, -1, -21, 2, -1, -17, bricks);
        // sala del portal: estrado elevado con el marco (6 huecos + ladrillos del Umbral)
        b.fill(-4, 0, -4, 4, 0, 4, obsidian);
        b.fill(-3, 1, -3, 3, 1, 3, s(Blocks.CRYING_OBSIDIAN));
        b.air(-1, 1, -1, 1, 1, 1);
        b.fill(-1, 0, -1, 1, 0, 1, s(Blocks.AIR));
        b.fill(-1, -1, -1, 1, -1, 1, obsidian);
        ThresholdGem[] gems = ThresholdGem.values();
        for (int i = 0; i < ThresholdPortal.SOCKETS.length; i++) {
            int[] p = ThresholdPortal.SOCKETS[i];
            b.set(p[0], 1, p[1], StoryContent.THRESHOLD_SOCKET.get().defaultBlockState().setValue(ThresholdSocketBlock.GEM, gems[i]));
        }
        for (int[] p : ThresholdPortal.PLAIN) b.set(p[0], 1, p[1], s(StoryContent.THRESHOLD_BRICKS.get()));
        // v5: la Cerradura del Umbral (se abre con la Llave Umbral)
        b.set(ThresholdPortal.LOCK[0], 1, ThresholdPortal.LOCK[1], com.xpeak.snowsmc.story.VaultContent.THRESHOLD_LOCK.get().defaultBlockState());
        b.fill(-1, 0, -5, 1, 0, -5, s(Blocks.PURPUR_STAIRS).setValue(StairBlock.FACING, Direction.SOUTH));
        // biblioteca con el Codice del Umbral
        b.fill(-15, 0, 10, -9, 4, 10, s(Blocks.BOOKSHELF));
        b.fill(9, 0, 10, 15, 4, 10, s(Blocks.BOOKSHELF));
        b.lecternBook(-12, 0, 8, Direction.SOUTH, Codex.create());
        b.lecternBook(12, 0, 8, Direction.SOUTH, Codex.create());
        loot(b, -14, 0, 12, Direction.EAST, "threshold_citadel");
        loot(b, 14, 0, 12, Direction.WEST, "threshold_citadel");
        b.spawner(0, 0, 13, com.xpeak.snowsmc.animal.ModAnimals.type("voidling"));
        for (int i = 0; i < 4; i++) b.set(-12 + i * 8, 0, -12, s(Blocks.SOUL_LANTERN));
    }

    private StructureBuilds2() {}
}
