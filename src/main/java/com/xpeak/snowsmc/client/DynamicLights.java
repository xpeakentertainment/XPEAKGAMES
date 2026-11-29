package com.xpeak.snowsmc.client;

import com.xpeak.snowsmc.SnowsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Luz dinamica: si llevas una antorcha (o un farol, piedra luminosa, cubo de lava...) en la mano, alumbras a tu alrededor.
 * Tambien alumbran los demas jugadores, los mobs que lleven luz y las antorchas tiradas en el suelo.
 * Se hace solo en tu juego (el servidor no cambia nada): se pone un bloque de luz invisible donde esta la fuente y se quita
 * al moverse. Nunca se toca un bloque que no sea aire.
 */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID, value = Dist.CLIENT)
public final class DynamicLights {
    private record Placed(BlockPos pos, int level, BlockState previous) {}

    private static final Map<Integer, Placed> PLACED = new HashMap<>();
    private static ClientLevel lastLevel;
    public static boolean enabled = true;
    public static int updates;

    /** Cuanta luz da lo que lleva en las manos (o lo que es, si es un objeto tirado). */
    public static int lightOf(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(Items.LAVA_BUCKET)) return 15;
        if (stack.is(Items.BLAZE_ROD) || stack.is(Items.FIRE_CHARGE)) return 10;
        if (stack.is(Items.GLOWSTONE_DUST) || stack.is(Items.GLOW_BERRIES) || stack.is(Items.GLOW_INK_SAC)) return 8;
        if (stack.getItem() instanceof BlockItem bi) {
            try {
                return bi.getBlock().defaultBlockState().getLightEmission();
            } catch (Exception e) {
                return 0;
            }
        }
        return 0;
    }

    public static int lightOf(Entity e) {
        if (e instanceof ItemEntity it) return Math.max(0, lightOf(it.getItem()) - 2);
        int l = 0;
        if (e instanceof LivingEntity le) l = Math.max(lightOf(le.getMainHandItem()), lightOf(le.getOffhandItem()));
        if (e.isOnFire() && !e.fireImmune()) l = Math.max(l, 12);
        return l;
    }

    private static boolean replaceable(BlockState s) {
        return s.isAir() || s.is(Blocks.LIGHT);
    }

    /** Donde poner la luz: a la altura del pecho; si ahi hay un bloque (losa, alfombra...), justo encima o debajo. */
    private static BlockPos spot(ClientLevel level, Entity e) {
        BlockPos p = BlockPos.containing(e.getX(), e.getY() + Math.max(0.5, e.getBbHeight() * 0.6), e.getZ());
        for (BlockPos q : new BlockPos[]{p, p.above(), p.below()}) if (replaceable(level.getBlockState(q))) return q;
        return null;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != lastLevel) {
            PLACED.clear(); // otro mundo u otra dimension: lo anterior ya no existe
            lastLevel = level;
        }
        if (level == null || mc.player == null || mc.player.tickCount % 2 != 0) return;
        Map<Integer, Integer> want = new HashMap<>();
        if (enabled) {
            List<Entity> sources = new ArrayList<>();
            sources.add(mc.player);
            AABB box = mc.player.getBoundingBox().inflate(40);
            for (Entity e : level.getEntities(mc.player, box, e -> e.isAlive() && (e instanceof Player || e instanceof LivingEntity || e instanceof ItemEntity)))
                if (lightOf(e) > 0) sources.add(e);
            sources.sort(Comparator.comparingDouble(e -> e.distanceToSqr(mc.player)));
            for (Entity e : sources.subList(0, Math.min(14, sources.size()))) {
                if (e.isSpectator()) continue;
                int l = lightOf(e);
                if (l > 0) want.put(e.getId(), l);
            }
        }
        // quitar las luces que ya no tocan o que se han movido
        Iterator<Map.Entry<Integer, Placed>> it = PLACED.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Placed> en = it.next();
            Placed pl = en.getValue();
            Entity e = level.getEntity(en.getKey());
            Integer l = want.get(en.getKey());
            BlockPos now = e == null || l == null ? null : spot(level, e);
            if (now != null && now.equals(pl.pos) && l == pl.level) {
                want.remove(en.getKey());
                continue;
            }
            restore(level, pl);
            it.remove();
        }
        for (Map.Entry<Integer, Integer> en : want.entrySet()) {
            Entity e = level.getEntity(en.getKey());
            if (e == null) continue;
            BlockPos p = spot(level, e);
            if (p == null) continue;
            BlockState prev = level.getBlockState(p);
            if (prev.is(Blocks.LIGHT)) {
                // ya hay una luz (otra fuente en el mismo sitio): se usa la mas fuerte
                if (prev.getValue(LightBlock.LEVEL) >= en.getValue()) continue;
                prev = Blocks.AIR.defaultBlockState();
            }
            level.setBlock(p, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, en.getValue()), 18);
            PLACED.put(en.getKey(), new Placed(p.immutable(), en.getValue(), prev));
            updates++;
        }
    }

    private static void restore(ClientLevel level, Placed pl) {
        BlockState s = level.getBlockState(pl.pos);
        if (s.is(Blocks.LIGHT) && s.getValue(LightBlock.LEVEL) == pl.level) {
            for (Placed other : PLACED.values()) if (other != pl && other.pos.equals(pl.pos)) return; // otra fuente la usa
            level.setBlock(pl.pos, pl.previous.isAir() ? pl.previous : Blocks.AIR.defaultBlockState(), 18);
        }
    }

    /** Para las pruebas: la luz de bloques que se ve en el cliente en esa posicion. */
    public static int blockLight(BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos);
    }

    public static int active() {
        return PLACED.size();
    }

    private DynamicLights() {}
}
