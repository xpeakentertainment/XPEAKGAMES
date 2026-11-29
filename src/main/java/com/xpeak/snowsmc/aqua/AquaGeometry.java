package com.xpeak.snowsmc.aqua;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;

import java.util.ArrayList;
import java.util.List;

/**
 * Forma de Aquaria (la dimension acuatica): una red de "zonas" (grandes cuevas inundadas con forma de cupula) unidas por
 * tuneles de agua. Hay una zona por celda de 10x10 chunks, justo donde cae la estructura "aquaria_zone" (misma colocacion:
 * random_spread de separacion 10/4), asi que cada zona tiene su aldea burbuja, palacio, templo, guarida o jardin.
 * Cada zona se une por tunel con la de su este y la de su sur: todo queda conectado.
 */
public final class AquaGeometry {
    public static final int SPACING = 10, SEPARATION = 4, SALT = 72510913;
    /** Altura del suelo de las zonas (el bloque de debajo es el suelo de arena). */
    public static final int FLOOR = 48;
    /** Radio medio de las cuevas de las zonas y su altura maxima. */
    public static final double CAVE_R = 40.0, CAVE_H = 30.0;
    public static final double TUNNEL_R = 3.5;
    public static final int TUNNEL_SEGS = 12;
    /** Cada cuantos bloques de tunel hay una bolsa de aire en el techo. */
    public static final double POCKET_EVERY = 22.0;

    /** Chunk donde cae la zona de la celda (igual que RandomSpreadStructurePlacement lineal). */
    public static ChunkPos zoneChunk(long seed, int cellX, int cellZ) {
        WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0L));
        r.setLargeFeatureWithSalt(seed, cellX, cellZ, SALT);
        int k = SPACING - SEPARATION;
        int ox = r.nextInt(k), oz = r.nextInt(k);
        return new ChunkPos(cellX * SPACING + ox, cellZ * SPACING + oz);
    }

    /** Centro de la zona de la celda (en el suelo). */
    public static BlockPos zoneCenter(long seed, int cellX, int cellZ) {
        ChunkPos c = zoneChunk(seed, cellX, cellZ);
        return new BlockPos(c.getMiddleBlockX(), FLOOR, c.getMiddleBlockZ());
    }

    public static int cellOf(int block) {
        return Math.floorDiv(Math.floorDiv(block, 16), SPACING);
    }

    /** La zona mas cercana a una posicion (mirando las 9 celdas de alrededor). */
    public static BlockPos nearestZone(long seed, int x, int z) {
        int cx = cellOf(x), cz = cellOf(z);
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                BlockPos c = zoneCenter(seed, cx + i, cz + j);
                double d = sq(c.getX() - x) + sq(c.getZ() - z);
                if (d < bd) {
                    bd = d;
                    best = c;
                }
            }
        return best;
    }

    static double sq(double v) {
        return v * v;
    }

    static double hash(long seed, long x, long z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ (h >>> 33)) * 0xff51afd7ed558ccdL;
        h = (h ^ (h >>> 33)) * 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    // ------------------------------------------------------------------ cuevas de las zonas

    /** Radio de la cueva de una zona en una direccion (con ondulaciones para que no sea un circulo perfecto). */
    public static double caveRadius(BlockPos c, double angle) {
        double ph = hash(91, c.getX(), c.getZ()) * Math.PI * 2;
        return CAVE_R + 4.0 * Math.sin(3 * angle + ph) + 2.0 * Math.sin(5 * angle - ph);
    }

    /** Techo de la cueva sobre (x, z) o Integer.MIN_VALUE si esa columna esta fuera de la cueva. */
    public static int caveTop(BlockPos c, int x, int z) {
        double dx = x + 0.5 - (c.getX() + 0.5), dz = z + 0.5 - (c.getZ() + 0.5);
        double r = Math.sqrt(dx * dx + dz * dz);
        double R = caveRadius(c, Math.atan2(dz, dx));
        if (r >= R) return Integer.MIN_VALUE;
        double k = r / R;
        return FLOOR + 4 + (int) (CAVE_H * Math.sqrt(Math.max(0.0, 1.0 - k * k)));
    }

    // ------------------------------------------------------------------ tuneles

    /** Un tunel: una linea quebrada entre dos zonas (puntos x, y, z). */
    public record Tunnel(BlockPos from, BlockPos to, double[][] pts, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        /** Distancia al cuadrado de un punto al eje del tunel. */
        public double dist2(double x, double y, double z) {
            double best = Double.MAX_VALUE;
            for (int i = 0; i + 1 < pts.length; i++) {
                double[] a = pts[i], b = pts[i + 1];
                double vx = b[0] - a[0], vy = b[1] - a[1], vz = b[2] - a[2];
                double wx = x - a[0], wy = y - a[1], wz = z - a[2];
                double len = vx * vx + vy * vy + vz * vz;
                double t = len == 0 ? 0 : Math.max(0, Math.min(1, (wx * vx + wy * vy + wz * vz) / len));
                double ex = wx - vx * t, ey = wy - vy * t, ez = wz - vz * t;
                best = Math.min(best, ex * ex + ey * ey + ez * ez);
            }
            return best;
        }

        public boolean touches(int x0, int z0, int x1, int z1) {
            return maxX >= x0 && minX <= x1 && maxZ >= z0 && minZ <= z1;
        }

        /** Puntos (cada POCKET_EVERY bloques) donde hay bolsa de aire, fuera de las cuevas de las zonas. */
        public List<BlockPos> pockets() {
            List<BlockPos> out = new ArrayList<>();
            double acc = POCKET_EVERY * 0.5;
            for (int i = 0; i + 1 < pts.length; i++) {
                double[] a = pts[i], b = pts[i + 1];
                double len = Math.sqrt(sq(b[0] - a[0]) + sq(b[1] - a[1]) + sq(b[2] - a[2]));
                double t = acc;
                while (t < len) {
                    double f = t / len;
                    BlockPos p = new BlockPos((int) Math.floor(a[0] + (b[0] - a[0]) * f), (int) Math.floor(a[1] + (b[1] - a[1]) * f),
                            (int) Math.floor(a[2] + (b[2] - a[2]) * f));
                    if (caveTop(from, p.getX(), p.getZ()) == Integer.MIN_VALUE && caveTop(to, p.getX(), p.getZ()) == Integer.MIN_VALUE
                            && sq(p.getX() - from.getX()) + sq(p.getZ() - from.getZ()) > sq(CAVE_R + 8)
                            && sq(p.getX() - to.getX()) + sq(p.getZ() - to.getZ()) > sq(CAVE_R + 8))
                        out.add(p);
                    t += POCKET_EVERY;
                }
                acc = t - len;
            }
            return out;
        }
    }

    /** Tunel entre dos zonas: serpentea un poco a los lados y sube algo por el medio. */
    public static Tunnel tunnel(BlockPos a, BlockPos b) {
        double ax = a.getX() + 0.5, az = a.getZ() + 0.5, bx = b.getX() + 0.5, bz = b.getZ() + 0.5;
        double dx = bx - ax, dz = bz - az, len = Math.sqrt(dx * dx + dz * dz);
        double px = len == 0 ? 0 : -dz / len, pz = len == 0 ? 0 : dx / len;
        double wig = (hash(7, a.getX() + b.getX(), a.getZ() + b.getZ()) - 0.5) * 24.0;
        double rise = 3.0 + hash(13, a.getX() - b.getX(), a.getZ() - b.getZ()) * 6.0;
        double[][] pts = new double[TUNNEL_SEGS + 1][];
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        for (int i = 0; i <= TUNNEL_SEGS; i++) {
            double t = i / (double) TUNNEL_SEGS;
            double side = Math.sin(Math.PI * t * 2.0) * wig;
            double x = ax + dx * t + px * side, z = az + dz * t + pz * side;
            double y = FLOOR + 8 + Math.sin(Math.PI * t) * rise;
            pts[i] = new double[]{x, y, z};
            x0 = Math.min(x0, (int) Math.floor(x - TUNNEL_R - 2));
            x1 = Math.max(x1, (int) Math.ceil(x + TUNNEL_R + 2));
            y0 = Math.min(y0, (int) Math.floor(y - TUNNEL_R - 2));
            y1 = Math.max(y1, (int) Math.ceil(y + TUNNEL_R + 4));
            z0 = Math.min(z0, (int) Math.floor(z - TUNNEL_R - 2));
            z1 = Math.max(z1, (int) Math.ceil(z + TUNNEL_R + 2));
        }
        return new Tunnel(a, b, pts, x0, y0, z0, x1, y1, z1);
    }

    /** Los tuneles que salen de las celdas de alrededor de una celda (hacia el este y hacia el sur). */
    public static List<Tunnel> tunnelsNear(long seed, int cellX, int cellZ, int range) {
        List<Tunnel> out = new ArrayList<>();
        for (int i = -range; i <= range; i++)
            for (int j = -range; j <= range; j++) {
                BlockPos c = zoneCenter(seed, cellX + i, cellZ + j);
                out.add(tunnel(c, zoneCenter(seed, cellX + i + 1, cellZ + j)));
                out.add(tunnel(c, zoneCenter(seed, cellX + i, cellZ + j + 1)));
            }
        return out;
    }

    /** Las 4 zonas vecinas unidas por tunel (este, oeste, sur, norte). */
    public static List<BlockPos> linkedNeighbours(long seed, int cellX, int cellZ) {
        return List.of(zoneCenter(seed, cellX + 1, cellZ), zoneCenter(seed, cellX - 1, cellZ), zoneCenter(seed, cellX, cellZ + 1),
                zoneCenter(seed, cellX, cellZ - 1));
    }

    /** Tipo de zona (no depende de la semilla: asi las pruebas y la estructura coinciden). */
    public static String zoneKind(BlockPos c) {
        double h = hash(4242, c.getX(), c.getZ());
        if (h < 0.40) return "village";
        if (h < 0.55) return "palace";
        if (h < 0.70) return "temple";
        if (h < 0.80) return "kraken_lair";
        return "reef_garden";
    }

    private AquaGeometry() {}
}
