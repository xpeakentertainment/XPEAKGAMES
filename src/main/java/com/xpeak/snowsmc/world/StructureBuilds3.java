package com.xpeak.snowsmc.world;

import com.xpeak.snowsmc.animal.ModAnimals;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/** Estructuras de la version 3: la Camara de Pruebas (subterranea, de cobre y toba, con generadores y una sala del tesoro). */
final class StructureBuilds3 {
    private static BlockState s(Block b) {
        return b.defaultBlockState();
    }

    /** Sala de cobre: suelo a cuadros, paredes de toba con pilares de cobre y techo de baldosas de pizarra profunda. */
    private static void room(Builder b, int cx, int cz, int r, int h) {
        b.fill(cx - r - 1, -2, cz - r - 1, cx + r + 1, h + 1, cz + r + 1, s(Blocks.TUFF));
        b.air(cx - r, 0, cz - r, cx + r, h - 1, cz + r);
        for (int x = cx - r; x <= cx + r; x++)
            for (int z = cz - r; z <= cz + r; z++) {
                boolean check = ((x + z) & 1) == 0;
                b.set(x, -1, z, check ? s(Blocks.WAXED_CUT_COPPER) : s(Blocks.POLISHED_DEEPSLATE));
                b.set(x, h, z, ((x - cx) % 3 == 0 && (z - cz) % 3 == 0) ? s(Blocks.SEA_LANTERN) : s(Blocks.DEEPSLATE_TILES));
            }
        for (int x = cx - r; x <= cx + r; x += r)
            for (int z = cz - r; z <= cz + r; z += r) {
                if (x == cx && z == cz) continue;
                if (Math.abs(x - cx) == r && Math.abs(z - cz) == r) b.fill(x, 0, z, x, h - 1, z, s(Blocks.WAXED_OXIDIZED_CUT_COPPER));
            }
        // franja de cobre en las paredes
        for (int x = cx - r - 1; x <= cx + r + 1; x++) {
            b.set(x, 2, cz - r - 1, s(Blocks.WAXED_WEATHERED_CUT_COPPER));
            b.set(x, 2, cz + r + 1, s(Blocks.WAXED_WEATHERED_CUT_COPPER));
        }
        for (int z = cz - r - 1; z <= cz + r + 1; z++) {
            b.set(cx - r - 1, 2, z, s(Blocks.WAXED_WEATHERED_CUT_COPPER));
            b.set(cx + r + 1, 2, z, s(Blocks.WAXED_WEATHERED_CUT_COPPER));
        }
    }

    private static void corridor(Builder b, int x1, int z1, int x2, int z2) {
        int minX = Math.min(x1, x2), maxX = Math.max(x1, x2), minZ = Math.min(z1, z2), maxZ = Math.max(z1, z2);
        boolean alongX = maxX - minX > maxZ - minZ;
        int wx = alongX ? 0 : 1, wz = alongX ? 1 : 0;
        b.fill(minX - 2 * wx, -2, minZ - 2 * wz, maxX + 2 * wx, 5, maxZ + 2 * wz, s(Blocks.DEEPSLATE_BRICKS));
        b.air(minX - wx, 0, minZ - wz, maxX + wx, 3, maxZ + wz);
        for (int x = minX - wx; x <= maxX + wx; x++)
            for (int z = minZ - wz; z <= maxZ + wz; z++) {
                b.set(x, -1, z, (alongX ? x : z) % 4 == 0 ? s(Blocks.WAXED_EXPOSED_CUT_COPPER) : s(Blocks.POLISHED_DEEPSLATE));
                if ((alongX ? x : z) % 5 == 0) b.set(x, 4, z, s(Blocks.SEA_LANTERN));
            }
    }

    static void trialChamber(Builder b) {
        // atrio central, alto, con un estrado y lamparas colgando
        room(b, 0, 0, 9, 10);
        room(b, 17, 0, 4, 6);
        room(b, -17, 0, 4, 6);
        room(b, 0, 17, 4, 6);
        room(b, 0, -17, 4, 6);
        corridor(b, 10, 0, 12, 0);
        corridor(b, -10, 0, -12, 0);
        corridor(b, 0, 10, 0, 12);
        corridor(b, 0, -10, 0, -12);
        // estrado del atrio
        b.fill(-3, 0, -3, 3, 0, 3, s(Blocks.CHISELED_DEEPSLATE));
        b.fill(-2, 1, -2, 2, 1, 2, s(Blocks.WAXED_OXIDIZED_CUT_COPPER));
        for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            int dx = d.getStepX(), dz = d.getStepZ();
            for (int i = -1; i <= 1; i++) {
                int x = dx * 4 + (dz != 0 ? i : 0), z = dz * 4 + (dx != 0 ? i : 0);
                b.set(x, 0, z, s(Blocks.WAXED_CUT_COPPER_STAIRS).setValue(StairBlock.FACING, d.getOpposite()).setValue(StairBlock.HALF, Half.BOTTOM));
            }
        }
        b.spawner(0, 2, 0, EntityType.ZOMBIE);
        for (int[] c : new int[][]{{-6, -6}, {6, -6}, {-6, 6}, {6, 6}}) {
            b.fill(c[0], 7, c[1], c[0], 9, c[1], s(Blocks.CHAIN));
            b.set(c[0], 6, c[1], s(Blocks.LANTERN).setValue(LanternBlock.HANGING, true));
            b.set(c[0], 0, c[1], s(Blocks.DECORATED_POT));
        }
        // salas de pruebas: un generador en cada una
        b.spawner(17, 0, 0, EntityType.SKELETON);
        b.spawner(-17, 0, 0, EntityType.SPIDER);
        b.spawner(0, 0, -17, ModAnimals.type("sporeling"));
        for (int[] c : new int[][]{{17, 0}, {-17, 0}, {0, -17}}) {
            b.set(c[0] + 3, 0, c[1] + 3, s(Blocks.DECORATED_POT));
            b.set(c[0] - 3, 0, c[1] - 3, s(Blocks.DECORATED_POT));
            b.barrel(c[0] + 3, 0, c[1] - 3, StructureBuilds.loot("trial_chamber"));
        }
        // sala del tesoro
        b.fill(-2, 0, 19, 2, 0, 20, s(Blocks.WAXED_CUT_COPPER));
        b.chest(-1, 1, 20, Direction.NORTH, StructureBuilds.loot("trial_chamber"));
        b.chest(1, 1, 20, Direction.NORTH, StructureBuilds.loot("trial_chamber"));
        b.set(0, 1, 20, s(Blocks.GOLD_BLOCK));
        b.set(-3, 0, 14, s(Blocks.LANTERN));
        b.set(3, 0, 14, s(Blocks.LANTERN));
    }

    private StructureBuilds3() {}
}
