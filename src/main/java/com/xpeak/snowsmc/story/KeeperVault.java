package com.xpeak.snowsmc.story;

import com.xpeak.snowsmc.boss.ModBosses;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Boveda del Guardian: 4 braseros encendidos rompen el sello de la camara central y despiertan al Guardian de la Llave. */
public final class KeeperVault {
    /** Hasta donde se buscan los braseros, el sello y el altar desde un brasero (la boveda mide unos 50x50). */
    public static final int REACH = 30, REACH_Y = 10;
    public static final int NEEDED = 4;
    /** Cuantas veces se ha roto un sello (para las pruebas). */
    public static int sealsBroken;

    public static void onBrazierLit(ServerLevel level, BlockPos brazier, @Nullable Player by) {
        int lit = 0;
        List<BlockPos> seals = new ArrayList<>(), altars = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(brazier.offset(-REACH, -REACH_Y, -REACH), brazier.offset(REACH, REACH_Y, REACH))) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof VaultBrazierBlock && s.getValue(VaultBrazierBlock.LIT)) lit++;
            else if (s.is(VaultContent.VAULT_SEAL.get())) seals.add(p.immutable());
            else if (s.getBlock() instanceof KeeperAltarBlock) altars.add(p.immutable());
        }
        if (lit < NEEDED) {
            tell(level, brazier, Component.translatable("snowsmc.vault.brazier_lit", lit, NEEDED).withStyle(ChatFormatting.GOLD));
            return;
        }
        if (seals.isEmpty() && altars.stream().allMatch(a -> level.getBlockState(a).getValue(KeeperAltarBlock.AWAKENED))) return;
        // se rompe el sello
        for (BlockPos s : seals) {
            level.setBlock(s, Blocks.AIR.defaultBlockState(), 3);
            level.sendParticles(ParticleTypes.SCULK_SOUL, s.getX() + 0.5D, s.getY() + 0.5D, s.getZ() + 0.5D, 4, 0.3D, 0.3D, 0.3D, 0.02D);
        }
        if (!seals.isEmpty()) {
            sealsBroken++;
            level.playSound(null, seals.get(0), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 2.0F, 0.5F);
            level.playSound(null, seals.get(0), SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 1.5F, 1.0F);
        }
        tell(level, brazier, Component.translatable("snowsmc.vault.seal_broken").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        for (BlockPos a : altars) awaken(level, a);
    }

    /** Despierta al Guardian de la Llave junto al altar (una sola vez). */
    public static void awaken(ServerLevel level, BlockPos altar) {
        BlockState st = level.getBlockState(altar);
        if (!(st.getBlock() instanceof KeeperAltarBlock) || st.getValue(KeeperAltarBlock.AWAKENED)) return;
        level.setBlock(altar, st.setValue(KeeperAltarBlock.AWAKENED, true), 3);
        // el lado del altar con mas sitio libre
        Direction best = Direction.NORTH;
        int bestAir = -1;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int air = 0;
            for (int k = 3; k <= 5; k++) for (int y = 0; y <= 5; y++) if (level.getBlockState(altar.relative(d, k).above(y)).isAir()) air++;
            if (air > bestAir) {
                bestAir = air;
                best = d;
            }
        }
        BlockPos at = altar.relative(best, 4);
        Entity e = ModBosses.type("key_keeper").create(level);
        if (e == null) return;
        e.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, best.getOpposite().toYRot(), 0.0F);
        if (e instanceof Mob m) m.setPersistenceRequired();
        level.addFreshEntity(e);
        level.sendParticles(ParticleTypes.SONIC_BOOM, at.getX() + 0.5D, at.getY() + 2.0D, at.getZ() + 0.5D, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.SCULK_SOUL, at.getX() + 0.5D, at.getY() + 1.0D, at.getZ() + 0.5D, 40, 1.0D, 1.5D, 1.0D, 0.05D);
    }

    private static void tell(ServerLevel level, BlockPos pos, Component msg) {
        for (ServerPlayer p : level.players())
            if (p.blockPosition().distSqr(pos) < 48 * 48) p.displayClientMessage(msg, true);
    }

    private KeeperVault() {}
}
