package com.xpeak.snowsmc.world;

import com.xpeak.snowsmc.sky.Angelano;
import com.xpeak.snowsmc.sky.IronGodlem;
import com.xpeak.snowsmc.sky.SkyContent;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Estructuras de la version 4: la Sky Stairway (una escalera enorme y decorada que sube hasta el techo del mundo y lleva al
 * cielo) y las aldeas de nubes del cielo (con angelanos y el Iron Godlem).
 */
final class StructureBuilds4 {
    /** Altura del suelo de lo alto de la escalera (la Puerta del Cielo esta encima). El techo del mundo esta en 319. */
    static final int STAIRWAY_TOP = 306;

    private static BlockState s(Block b) {
        return b.defaultBlockState();
    }

    private static BlockState stair(Block b, Direction f) {
        return b.defaultBlockState().setValue(StairBlock.FACING, f).setValue(StairBlock.HALF, Half.BOTTOM);
    }

    private static BlockState slab(Block b) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    }

    // ================================================================== Sky Stairway

    /** Barandilla: ladrillo de cuarzo con media losa encima. */
    private static void rail(Builder b, int x, int y, int z, int top) {
        if (y >= top) return;
        b.set(x, y, z, s(Blocks.QUARTZ_BRICKS));
        b.set(x, y + 1, z, slab(Blocks.SMOOTH_QUARTZ_SLAB));
    }

    /** Pilar de lana amarilla con farol (en las esquinas de cada rellano). */
    private static void post(Builder b, int x, int y, int z, int top) {
        if (y + 3 >= top) return;
        b.set(x, y, z, s(Blocks.QUARTZ_PILLAR));
        b.set(x, y + 1, z, s(Blocks.YELLOW_WOOL));
        b.set(x, y + 2, z, s(Blocks.CHISELED_QUARTZ_BLOCK));
        b.set(x, y + 3, z, s(Blocks.LANTERN));
    }

    /** Escalones y rellanos de la escalera (para dejar libre el paso de salida bajo la plataforma de arriba). */
    private static final ThreadLocal<java.util.Set<Long>> STEPS = ThreadLocal.withInitial(java.util.HashSet::new);

    private static long key(int x, int y, int z) {
        return ((long) (x + 64) << 40) | ((long) (y + 1024) << 20) | (z + 64);
    }

    private static void step(Builder b, int x, int y, int z, BlockState st) {
        b.set(x, y, z, st);
        STEPS.get().add(key(x, y, z));
    }

    /** Rellano de 2x2 en la esquina (sx, sz = signo de la esquina). */
    private static void landing(Builder b, int sx, int sz, int y, int top) {
        if (y > top) return;
        for (int a = 3; a <= 4; a++)
            for (int c = 3; c <= 4; c++) step(b, sx * a, y, sz * c, a == 3 && c == 3 ? s(Blocks.SEA_LANTERN) : s(Blocks.SMOOTH_QUARTZ));
        for (int k = 3; k <= 4; k++) {
            rail(b, sx * 5, y, sz * k, top);
            rail(b, sx * k, y, sz * 5, top);
        }
        post(b, sx * 5, y, sz * 5, top);
    }

    static void skyStairway(Builder b) {
        int top = Math.max(40, STAIRWAY_TOP - b.originY());
        STEPS.get().clear();
        BlockState quartz = s(Blocks.QUARTZ_BLOCK), smooth = s(Blocks.SMOOTH_QUARTZ), bricks = s(Blocks.QUARTZ_BRICKS);
        // ---- plaza de la entrada
        for (int x = -11; x <= 11; x++)
            for (int z = -11; z <= 11; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 11.3) continue;
                BlockState floor = d > 10.2 ? s(Blocks.YELLOW_WOOL) : d > 9.2 ? bricks : ((x + z) & 1) == 0 ? smooth : s(Blocks.CHISELED_QUARTZ_BLOCK);
                if (d > 6.5 && d < 7.5) floor = s(Blocks.YELLOW_WOOL);
                b.set(x, -1, z, floor);
                b.pillarDown(x, -2, z, s(Blocks.STONE_BRICKS), 14);
                for (int y = 0; y <= 6; y++) b.set(x, y, z, s(Blocks.AIR));
            }
        for (int[] o : new int[][]{{-9, -3}, {-9, 3}, {9, -3}, {9, 3}, {-3, 9}, {3, 9}, {-3, -9}, {3, -9}}) post(b, o[0], 0, o[1], top);
        for (int[] o : new int[][]{{-8, 0}, {8, 0}, {0, 8}, {0, -8}}) {
            b.set(o[0], 0, o[1], s(Blocks.FLOWERING_AZALEA));
        }
        // ---- columna central de cuarzo (5x5) con anillos de luz
        for (int y = -1; y < top; y++)
            for (int x = -2; x <= 2; x++)
                for (int z = -2; z <= 2; z++) {
                    boolean corner = Math.abs(x) == 2 && Math.abs(z) == 2;
                    BlockState st = corner ? s(Blocks.QUARTZ_PILLAR) : quartz;
                    if (!corner && (Math.abs(x) == 2 || Math.abs(z) == 2) && y % 10 == 5) st = s(Blocks.SEA_LANTERN);
                    if (corner && y % 20 == 10) st = s(Blocks.YELLOW_WOOL);
                    b.set(x, y, z, st);
                }
        // ---- arriba del todo: plataforma, Puerta del Cielo y un mar de nubes alrededor
        for (int x = -8; x <= 8; x++)
            for (int z = -8; z <= 8; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 8.4) continue;
                b.set(x, top, z, d > 7.4 ? s(Blocks.YELLOW_WOOL) : d > 6.4 ? bricks : ((x + z) & 1) == 0 ? smooth : quartz);
                b.set(x, top - 1, z, bricks);
                for (int y = top + 1; y <= top + 8; y++) b.set(x, y, z, s(Blocks.AIR));
            }
        for (int x = -2; x <= 2; x++)
            for (int k = 1; k <= 6; k++) {
                boolean frame = Math.abs(x) == 2 || k == 6;
                BlockState st = frame ? (k == 6 && x == 0 ? s(Blocks.CHISELED_QUARTZ_BLOCK) : s(Blocks.YELLOW_WOOL)) : k <= 4 ? s(SkyContent.SKY_GATE.get()) : bricks;
                b.set(x, top + k, 0, st);
            }
        for (int[] o : new int[][]{{-6, -3}, {6, -3}, {-6, 3}, {6, 3}}) {
            b.set(o[0], top + 1, o[1], s(Blocks.QUARTZ_PILLAR));
            b.set(o[0], top + 2, o[1], s(Blocks.QUARTZ_PILLAR));
            b.set(o[0], top + 3, o[1], s(Blocks.YELLOW_WOOL));
            b.set(o[0], top + 4, o[1], s(Blocks.LANTERN));
        }
        // ---- la escalera: 4 tramos de 5 escalones por vuelta, con rellanos en las esquinas (sube 20 bloques por vuelta)
        for (int base = 0; base <= top; base += 20) {
            landing(b, 1, -1, base, top);
            for (int i = 0; i < 5; i++) { // tramo este, hacia el sur
                int y = base + 1 + i, z = -2 + i;
                if (y > top) break;
                for (int x = 3; x <= 4; x++) step(b, x, y, z, stair(Blocks.QUARTZ_STAIRS, Direction.SOUTH));
                rail(b, 5, y, z, top);
            }
            landing(b, 1, 1, base + 5, top);
            for (int i = 0; i < 5; i++) { // tramo sur, hacia el oeste
                int y = base + 6 + i, x = 2 - i;
                if (y > top) break;
                for (int z = 3; z <= 4; z++) step(b, x, y, z, stair(Blocks.QUARTZ_STAIRS, Direction.WEST));
                rail(b, x, y, 5, top);
            }
            landing(b, -1, 1, base + 10, top);
            for (int i = 0; i < 5; i++) { // tramo oeste, hacia el norte
                int y = base + 11 + i, z = 2 - i;
                if (y > top) break;
                for (int x = -4; x <= -3; x++) step(b, x, y, z, stair(Blocks.QUARTZ_STAIRS, Direction.NORTH));
                rail(b, -5, y, z, top);
            }
            landing(b, -1, -1, base + 15, top);
            for (int i = 0; i < 5; i++) { // tramo norte, hacia el este
                int y = base + 16 + i, x = -2 + i;
                if (y > top) break;
                for (int z = -4; z <= -3; z++) step(b, x, y, z, stair(Blocks.QUARTZ_STAIRS, Direction.EAST));
                rail(b, x, y, -5, top);
            }
        }
        // ---- nubes: envuelven la parte de arriba (sin tapar la escalera)
        BlockState cloud = s(SkyContent.CLOUD.get());
        for (int i = 0; i < 30; i++) {
            double ang = b.rnd.nextDouble() * Math.PI * 2;
            double rad = 8.5 + b.rnd.nextDouble() * 5.5;
            int cx = (int) Math.round(Math.cos(ang) * rad), cz = (int) Math.round(Math.sin(ang) * rad);
            int cy = top - 6 - b.rnd.nextInt(Math.max(8, Math.min(45, top - 20)));
            int r = 3 + b.rnd.nextInt(3);
            puff(b, cx, cy, cz, r, cloud);
        }
        for (int x = -15; x <= 15; x++)
            for (int z = -15; z <= 15; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d < 9.0 || d > 15.4) continue;
                int t = (int) (Math.abs(Math.sin(x * 0.7) + Math.cos(z * 0.6)) * 1.5);
                for (int y = top - 3 - t; y <= top - 1; y++) setCloud(b, x, y, z, cloud);
            }
        // ---- salida: el ultimo tramo desemboca delante de la plataforma (sin techo encima de los ultimos escalones)
        for (long k : STEPS.get()) {
            int x = (int) (k >> 40) - 64, y = (int) ((k >> 20) & 0xFFFFF) - 1024, z = (int) (k & 0xFFFFF) - 64;
            if (y < top - 5) continue;
            for (int dy = 1; dy <= 3; dy++) {
                int yy = y + dy;
                if (yy > top || STEPS.get().contains(key(x, yy, z)) || !b.inside(x, yy, z)) continue;
                b.set(x, yy, z, s(Blocks.AIR));
            }
        }
        STEPS.get().clear();
    }

    private static void setCloud(Builder b, int x, int y, int z, BlockState cloud) {
        if (Math.max(Math.abs(x), Math.abs(z)) <= 6) return; // nunca dentro de la escalera
        if (b.inside(x, y, z) && b.get(x, y, z).isAir()) b.set(x, y, z, cloud);
    }

    private static void puff(Builder b, int cx, int cy, int cz, int r, BlockState cloud) {
        for (int x = -r - 1; x <= r + 1; x++)
            for (int y = -r / 2 - 1; y <= r / 2 + 1; y++)
                for (int z = -r - 1; z <= r + 1; z++)
                    if (x * x + y * y * 6 + z * z <= r * r + 1) setCloud(b, cx + x, cy + y, cz + z, cloud);
    }

    // ================================================================== aldea de nubes

    static final ResourceLocation SKY_LOOT = new ResourceLocation("snowsmc", "chests/sky_village");

    private static void house(Builder b, int cx, int cz, Direction door) {
        BlockState plank = s(Blocks.BIRCH_PLANKS), pillar = s(Blocks.QUARTZ_PILLAR), glass = s(Blocks.WHITE_STAINED_GLASS);
        BlockState cloud = s(SkyContent.CLOUD.get());
        int r = 3;
        b.fill(cx - r, -1, cz - r, cx + r, -1, cz + r, s(Blocks.SMOOTH_QUARTZ));
        for (int y = 0; y <= 3; y++)
            for (int x = cx - r; x <= cx + r; x++)
                for (int z = cz - r; z <= cz + r; z++) {
                    boolean edgeX = Math.abs(x - cx) == r, edgeZ = Math.abs(z - cz) == r;
                    if (!edgeX && !edgeZ) {
                        b.set(x, y, z, s(Blocks.AIR));
                        continue;
                    }
                    BlockState st = edgeX && edgeZ ? pillar : y == 3 ? s(Blocks.GOLD_BLOCK) : plank;
                    if (!(edgeX && edgeZ) && y == 1 && (Math.abs(x - cx) == 1 || Math.abs(z - cz) == 1)) st = glass;
                    b.set(x, y, z, st);
                }
        // tejado de nube en escalones
        for (int k = 0; k <= 3; k++)
            for (int x = cx - r - 1 + k; x <= cx + r + 1 - k; x++)
                for (int z = cz - r - 1 + k; z <= cz + r + 1 - k; z++) b.set(x, 4 + k, z, cloud);
        // puerta
        int dx = door.getStepX() * r, dz = door.getStepZ() * r;
        b.set(cx + dx, 0, cz + dz, s(Blocks.AIR));
        b.set(cx + dx, 1, cz + dz, s(Blocks.AIR));
        b.door(cx + dx, 0, cz + dz, Blocks.BIRCH_DOOR, door.getOpposite());
        // dentro: cama, mesa, cofre y luz
        Direction side = door.getClockWise();
        b.bed(cx - door.getStepX() * 2 + side.getStepX() * 2, 0, cz - door.getStepZ() * 2 + side.getStepZ() * 2, Blocks.WHITE_BED, door);
        b.set(cx - door.getStepX() * 2 - side.getStepX() * 2, 0, cz - door.getStepZ() * 2 - side.getStepZ() * 2, s(Blocks.CRAFTING_TABLE));
        b.chest(cx - side.getStepX() * 2, 0, cz - side.getStepZ() * 2, side, SKY_LOOT);
        b.set(cx, 3, cz, s(Blocks.LANTERN).setValue(LanternBlock.HANGING, true));
        b.set(cx, 4, cz, s(Blocks.GLOWSTONE));
    }

    private static void tree(Builder b, int x, int z) {
        int h = 4 + b.rnd.nextInt(2);
        for (int y = 0; y < h; y++) b.set(x, y, z, s(Blocks.BIRCH_LOG));
        BlockState leaves = Builder.persistent(Blocks.CHERRY_LEAVES);
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++)
                for (int dy = -1; dy <= 1; dy++) {
                    if (dx * dx + dz * dz + dy * dy * 2 > 6) continue;
                    if (b.inside(x + dx, h + dy, z + dz) && b.get(x + dx, h + dy, z + dz).isAir()) b.set(x + dx, h + dy, z + dz, leaves);
                }
    }

    static void skyVillage(Builder b) {
        BlockState cloud = s(SkyContent.CLOUD.get());
        // ---- la nube donde esta la aldea
        for (int x = -27; x <= 27; x++)
            for (int z = -27; z <= 27; z++) {
                double d = Math.sqrt(x * x + z * z) + Math.sin(x * 0.4) * 1.2 + Math.cos(z * 0.35) * 1.2;
                if (d > 26.0) continue;
                int depth = 2 + (int) ((26.0 - d) / 4.0);
                for (int y = -depth; y <= -1; y++) b.set(x, y, z, cloud);
                for (int y = 0; y <= 9; y++) if (!b.get(x, y, z).isAir() && !(b.get(x, y, z).getBlock() instanceof LeavesBlock)) b.set(x, y, z, s(Blocks.AIR));
            }
        // ---- caminos en cruz y plaza
        for (int i = -24; i <= 24; i++)
            for (int w = -1; w <= 1; w++) {
                b.set(i, -1, w, s(Blocks.SMOOTH_QUARTZ));
                b.set(w, -1, i, s(Blocks.SMOOTH_QUARTZ));
            }
        b.disc(0, -1, 0, 7.0, s(Blocks.SMOOTH_QUARTZ), false);
        b.disc(0, -1, 0, 7.0, s(Blocks.GOLD_BLOCK), true);
        b.disc(0, -1, 0, 4.0, s(Blocks.QUARTZ_BRICKS), true);
        // fuente
        b.disc(0, 0, 0, 2.6, slab(Blocks.SMOOTH_QUARTZ_SLAB), true);
        b.disc(0, -1, 0, 1.8, s(Blocks.WATER), false);
        b.set(0, 0, 0, s(Blocks.QUARTZ_PILLAR));
        b.set(0, 1, 0, s(Blocks.QUARTZ_PILLAR));
        b.set(0, 2, 0, s(Blocks.GOLD_BLOCK));
        b.set(0, 3, 0, s(Blocks.SEA_LANTERN));
        // farolas a lo largo de los caminos
        for (int i = 9; i <= 23; i += 7)
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int x = d.getStepX() * i + d.getStepZ() * 2, z = d.getStepZ() * i + d.getStepX() * 2;
                b.set(x, 0, z, s(Blocks.QUARTZ_PILLAR));
                b.set(x, 1, z, s(Blocks.QUARTZ_PILLAR));
                b.set(x, 2, z, s(Blocks.LANTERN));
            }
        // ---- casas en las diagonales
        house(b, 13, 13, Direction.NORTH);
        house(b, -13, 13, Direction.EAST);
        house(b, -13, -13, Direction.SOUTH);
        house(b, 13, -13, Direction.WEST);
        // ---- jardines con flores del cielo y cerezos
        for (int i = 0; i < 40; i++) {
            int x = b.rnd.nextInt(45) - 22, z = b.rnd.nextInt(45) - 22;
            if (Math.abs(x) <= 2 || Math.abs(z) <= 2 || x * x + z * z < 64) continue;
            if (b.inside(x, 0, z) && b.get(x, 0, z).isAir() && SkyContent.isCloud(b.get(x, -1, z))) b.set(x, 0, z, s(SkyContent.SKY_FLOWER.get()));
        }
        for (int[] t : new int[][]{{19, 4}, {-6, 19}, {-20, -5}, {5, -20}}) tree(b, t[0], t[1]);
        // ---- el pedestal del Iron Godlem (al norte de la plaza)
        b.fill(-2, -1, -11, 2, -1, -9, s(Blocks.GOLD_BLOCK));
        b.set(-3, 0, -10, s(Blocks.QUARTZ_PILLAR));
        b.set(3, 0, -10, s(Blocks.QUARTZ_PILLAR));
        b.set(-3, 1, -10, s(Blocks.LANTERN));
        b.set(3, 1, -10, s(Blocks.LANTERN));
        // ---- habitantes
        net.minecraft.core.BlockPos center = b.pos(0, 0, 0);
        b.mob(SkyContent.GODLEM.get(), 0, 0, -10, m -> ((IronGodlem) m).setHome(b.pos(0, 0, -10)));
        int[][] spots = {{4, 4}, {-4, 5}, {5, -4}, {-5, -3}, {10, 2}, {-2, 12}};
        for (int[] sp : spots) b.mob(SkyContent.ANGELANO.get(), sp[0], 0, sp[1], m -> ((Angelano) m).setHome(center));
    }

    private StructureBuilds4() {}
}
