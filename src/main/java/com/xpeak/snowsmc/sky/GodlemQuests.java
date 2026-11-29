package com.xpeak.snowsmc.sky;

import com.xpeak.snowsmc.network.V4Network;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.function.Supplier;

/**
 * Encargos del Iron Godlem: quiere conocer el mundo de abajo. Cada encargo es un objeto de alli y la recompensa, cosas
 * del cielo. Despues de los 10 vuelve a empezar (siempre tiene curiosidad).
 */
public final class GodlemQuests {
    public record Quest(Supplier<Item> item, int count, List<Supplier<ItemStack>> rewards) {}

    public static final String TAG = "SnowsGodlem";

    private static Supplier<ItemStack> r(Supplier<? extends net.minecraft.world.level.ItemLike> it, int n) {
        return () -> new ItemStack(it.get(), n);
    }

    private static Supplier<ItemStack> r(Item it, int n) {
        return () -> new ItemStack(it, n);
    }

    public static final List<Quest> QUESTS = List.of(
            new Quest(() -> Items.WHEAT, 16, List.of(r(SkyContent.ANGEL_FEATHER, 6), r(SkyContent.CELESTIAL_APPLE, 1))),
            new Quest(() -> Items.APPLE, 8, List.of(r(SkyContent.CLOUD_BOOTS, 1))),
            new Quest(() -> Items.COD, 6, List.of(r(SkyContent.CELESTIAL_APPLE, 2), r(SkyContent.ANGEL_FEATHER, 4))),
            new Quest(() -> Items.COAL, 16, List.of(r(SkyContent.HALO, 1))),
            new Quest(() -> Items.LAVA_BUCKET, 1, List.of(r(SkyContent.CELESTIAL_APPLE, 3), r(Items.BUCKET, 1))),
            new Quest(() -> Items.REDSTONE, 24, List.of(r(SkyContent.ANGEL_FEATHER, 12), r(Items.EXPERIENCE_BOTTLE, 8))),
            new Quest(() -> Items.PUMPKIN, 4, List.of(r(Items.DIAMOND, 3), r(SkyContent.SKY_FLOWER_ITEM, 6))),
            new Quest(() -> Items.DIAMOND, 2, List.of(r(SkyContent.CELESTIAL_SWORD, 1))),
            new Quest(() -> Items.BLAZE_ROD, 4, List.of(r(SkyContent.CELESTIAL_APPLE, 4), r(Items.EMERALD, 16))),
            new Quest(() -> Items.ENDER_PEARL, 4, List.of(r(Items.TOTEM_OF_UNDYING, 1), r(Items.ENCHANTED_GOLDEN_APPLE, 1))));

    public static int done(ServerPlayer p) {
        return p.getPersistentData().getCompound(TAG).getInt("done");
    }

    public static void setDone(ServerPlayer p, int n) {
        CompoundTag t = p.getPersistentData().getCompound(TAG);
        t.putInt("done", n);
        p.getPersistentData().put(TAG, t);
    }

    public static Quest current(ServerPlayer p) {
        return QUESTS.get(done(p) % QUESTS.size());
    }

    public static int count(ServerPlayer p, Item item) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(item)) n += s.getCount();
        }
        return n;
    }

    /** stage: 0 saludo y encargo, 1 gracias (recien entregado), 2 te falta algo. */
    public static void openDialogue(ServerPlayer p, IronGodlem g, int stage) {
        int done = done(p);
        Quest q = current(p);
        Item item = q.item().get();
        int flags = (count(p, item) >= q.count() ? 2 : 0) | (done == 0 ? 4 : 0);
        var id = ForgeRegistries.ITEMS.getKey(item);
        g.getLookControl().setLookAt(p, 30.0F, 30.0F);
        V4Network.sendDialogue(p, g.getId(), "godlem", 0, flags, id == null ? "" : id.toString(), q.count(), done % QUESTS.size(), stage);
    }

    /** Entrega el encargo actual (si lo tienes): te da la recompensa y te pide el siguiente. Publico para las pruebas. */
    public static boolean deliver(ServerPlayer p, IronGodlem g) {
        Quest q = current(p);
        Item item = q.item().get();
        if (count(p, item) < q.count()) {
            openDialogue(p, g, 2);
            return false;
        }
        int left = q.count();
        for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(item)) {
                int take = Math.min(left, s.getCount());
                s.shrink(take);
                left -= take;
            }
        }
        for (Supplier<ItemStack> r : q.rewards()) {
            ItemStack s = r.get();
            if (!p.getInventory().add(s)) p.drop(s, false);
        }
        setDone(p, done(p) + 1);
        g.celebrate();
        p.serverLevel().sendParticles(ParticleTypes.END_ROD, g.getX(), g.getY() + 3.0, g.getZ(), 40, 0.8, 0.8, 0.8, 0.05);
        p.level().playSound(null, g.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1.0F, 0.7F);
        p.level().playSound(null, g.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 1.0F, 1.0F);
        openDialogue(p, g, 1);
        return true;
    }

    private GodlemQuests() {}
}
