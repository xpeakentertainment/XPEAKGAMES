package com.xpeak.snowsmc.story;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Marco del portal del Umbral: 6 huecos (uno por gema) alrededor de un hueco de 3x3, como el portal del End. */
public final class ThresholdPortal {
    /** Posicion de cada hueco respecto al centro del portal (mismo orden que {@link ThresholdGem}). */
    public static final int[][] SOCKETS = {{-1, -2}, {1, -2}, {2, 0}, {1, 2}, {-1, 2}, {-2, 0}};
    /** Ladrillos lisos del marco (sin hueco). */
    public static final int[][] PLAIN = {{0, -2}, {0, 2}, {-2, -1}, {-2, 1}, {2, -1}, {2, 1}, {-2, -2}, {2, -2}, {-2, 2}, {2, 2}};

    /** Version 5: la Cerradura del Umbral ocupa el ladrillo del centro del lado por el que se sube (el de las escaleras). */
    public static final int[] LOCK = {0, -2};

    /** Cerradura del marco girado r cuartos de vuelta. */
    public static int[] lock(int r) {
        return rot(LOCK[0], LOCK[1], r);
    }

    /** Hueco i del marco girado r cuartos de vuelta (las estructuras se generan giradas). */
    public static int[] socket(int i, int r) {
        return rot(SOCKETS[i][0], SOCKETS[i][1], r);
    }

    private static int[] rot(int x, int z, int r) {
        return switch (r & 3) {
            case 1 -> new int[]{-z, x};
            case 2 -> new int[]{-x, -z};
            case 3 -> new int[]{z, -x};
            default -> new int[]{x, z};
        };
    }

    /**
     * Busca el centro de un marco que contenga este hueco y, si las 6 gemas estan puestas y la cerradura abierta, abre el portal.
     * Si solo faltaba la llave, avisa de que el portal esta sellado.
     */
    public static boolean tryOpen(Level level, BlockPos socket) {
        for (int r = 0; r < 4; r++)
            for (int i = 0; i < SOCKETS.length; i++) {
                int[] o = socket(i, r);
                BlockPos center = socket.offset(-o[0], 0, -o[1]);
                if (complete(level, center, r)) {
                    open(level, center);
                    return true;
                }
                if (gemsComplete(level, center, r)) {
                    sealed(level, center);
                    return false;
                }
            }
        return false;
    }

    /** Desde la cerradura: abre el portal si el marco tiene las 6 gemas. */
    public static boolean tryOpenFromLock(Level level, BlockPos lockPos) {
        for (int r = 0; r < 4; r++) {
            int[] o = lock(r);
            BlockPos center = lockPos.offset(-o[0], 0, -o[1]);
            if (complete(level, center, r)) {
                open(level, center);
                return true;
            }
        }
        return false;
    }

    /**
     * Marcos antiguos (de antes de la version 5, sin cerradura): si el bloque pulsado es parte de un marco con las 6 gemas,
     * devuelve donde va la cerradura (para ponerla abierta con la llave). Null si no hay marco completo.
     */
    @javax.annotation.Nullable
    public static BlockPos lockForOldFrame(Level level, BlockPos clicked) {
        List<int[]> offs = new ArrayList<>();
        java.util.Collections.addAll(offs, SOCKETS);
        java.util.Collections.addAll(offs, PLAIN);
        for (int r = 0; r < 4; r++)
            for (int[] o0 : offs) {
                int[] o = rot(o0[0], o0[1], r);
                BlockPos center = clicked.offset(-o[0], 0, -o[1]);
                if (gemsComplete(level, center, r)) {
                    int[] l = lock(r);
                    BlockPos lp = center.offset(l[0], 0, l[1]);
                    if (!(level.getBlockState(lp).getBlock() instanceof ThresholdLockBlock)) return lp;
                }
            }
        return null;
    }

    private static void sealed(Level level, BlockPos center) {
        level.playSound(null, center, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.0F, 0.5F);
        if (level instanceof ServerLevel sl)
            for (ServerPlayer p : sl.players())
                if (p.blockPosition().distSqr(center) < 32 * 32)
                    p.sendSystemMessage(Component.translatable("snowsmc.story.portal_sealed").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
    }

    public static boolean complete(Level level, BlockPos center) {
        for (int r = 0; r < 4; r++) if (complete(level, center, r)) return true;
        return false;
    }

    /** Las 6 gemas puestas y la cerradura abierta. */
    public static boolean complete(Level level, BlockPos center, int r) {
        if (!gemsComplete(level, center, r)) return false;
        int[] l = lock(r);
        BlockState ls = level.getBlockState(center.offset(l[0], 0, l[1]));
        return ls.getBlock() instanceof ThresholdLockBlock && ls.getValue(ThresholdLockBlock.UNLOCKED);
    }

    /** Las 6 gemas estan en sus huecos (falte o no la llave). */
    public static boolean gemsComplete(Level level, BlockPos center, int r) {
        ThresholdGem[] gems = ThresholdGem.values();
        for (int i = 0; i < SOCKETS.length; i++) {
            int[] o = socket(i, r);
            BlockState s = level.getBlockState(center.offset(o[0], 0, o[1]));
            if (!(s.getBlock() instanceof ThresholdSocketBlock) || s.getValue(ThresholdSocketBlock.GEM) != gems[i] || !s.getValue(ThresholdSocketBlock.FILLED))
                return false;
        }
        return true;
    }

    public static void open(Level level, BlockPos center) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                level.setBlock(center.offset(dx, 0, dz), StoryContent.THRESHOLD_PORTAL.get().defaultBlockState(), 3);
        level.playSound(null, center, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 0.6F);
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, center.getX() + 0.5D, center.getY() + 1, center.getZ() + 0.5D, 120, 1.5, 1, 1.5, 0.2);
            for (ServerPlayer p : sl.players())
                if (p.blockPosition().distSqr(center) < 64 * 64)
                    p.sendSystemMessage(Component.translatable("snowsmc.story.portal_open").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** Posiciones absolutas de los huecos de un marco con centro dado. */
    public static List<BlockPos> sockets(BlockPos center) {
        List<BlockPos> out = new ArrayList<>();
        for (int[] s : SOCKETS) out.add(center.offset(s[0], 0, s[1]));
        return out;
    }

    private ThresholdPortal() {}
}
