package com.xpeak.snowsmc.thirst;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.network.ModNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Sed (como en Thirst Was Taken): una barra de 20 puntos encima de la del hambre. Baja con el cansancio del jugador, pero
 * a la mitad de velocidad que el hambre. Se rellena bebiendo: los frascos de agua sin purificar quitan la sed pero pueden
 * sentar mal; en un horno o una hoguera se convierten en agua purificada; con azucar, en bebida energetica.
 * Los datos se guardan en el jugador (persistentData) y se envian al cliente cuando cambian.
 */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID)
public final class Thirst {
    public static final int MAX = 20;
    /** La sed baja a la mitad de velocidad que el hambre. */
    public static final float RATE = 0.5F;
    public static final ResourceKey<DamageType> THIRST_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(SnowsMod.MODID, "thirst"));
    private static final String TAG = "SnowsThirst";

    // ------------------------------------------------------------------ datos

    private static CompoundTag data(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(TAG)) {
            CompoundTag t = new CompoundTag();
            t.putInt("thirst", MAX);
            t.putFloat("quench", 5.0F);
            t.putFloat("exh", 0.0F);
            t.putFloat("lastFood", foodValue(p));
            root.put(TAG, t);
        }
        return root.getCompound(TAG);
    }

    public static int get(Player p) {
        return data(p).getInt("thirst");
    }

    public static float quench(Player p) {
        return data(p).getFloat("quench");
    }

    public static float exhaustion(Player p) {
        return data(p).getFloat("exh");
    }

    public static void set(Player p, int thirst, float quench) {
        CompoundTag t = data(p);
        int th = Math.max(0, Math.min(MAX, thirst));
        t.putInt("thirst", th);
        t.putFloat("quench", Math.max(0.0F, Math.min(th, quench)));
        if (p instanceof ServerPlayer sp) sync(sp);
    }

    /** Bebe: suma sed y "frescor" (como la saturacion del hambre: se gasta antes que la sed). */
    public static void drink(Player p, int thirst, float quench) {
        int th = Math.min(MAX, get(p) + thirst);
        set(p, th, Math.min(th, quench(p) + quench));
    }

    public static void sync(ServerPlayer p) {
        if (p instanceof FakePlayer || p.connection == null) return;
        CompoundTag t = data(p);
        ModNetwork.sendThirst(p, t.getInt("thirst"), t.getFloat("quench"));
        t.putInt("synced", t.getInt("thirst"));
        t.putInt("syncedQ", (int) t.getFloat("quench"));
    }

    // ------------------------------------------------------------------ cada tick

    /** Logica de un tick (publica para las pruebas, que la llaman con jugadores falsos). */
    /**
     * Cuanta "comida" le queda al jugador contando todo: puntos de hambre + saturacion - cansancio/4. Cuando baja es que el
     * hambre se ha gastado; la sed se gasta la mitad (RATE) de eso.
     */
    public static float foodValue(Player p) {
        var f = p.getFoodData();
        return f.getFoodLevel() + f.getSaturationLevel() - f.getExhaustionLevel() / 4.0F;
    }

    public static void update(ServerPlayer p) {
        CompoundTag t = data(p);
        float food = foodValue(p);
        float spent = t.getFloat("lastFood") - food; // si come, sube y no cuenta
        t.putFloat("lastFood", food);
        if (p.isCreative() || p.isSpectator()) return;
        spent = Math.max(0.0F, Math.min(10.0F, spent));
        float exh = t.getFloat("exh") + spent * 4.0F * RATE * com.xpeak.snowsmc.temperature.BodyTemp.thirstFactor(p);
        int thirst = t.getInt("thirst");
        float quench = t.getFloat("quench");
        while (exh >= 4.0F) {
            exh -= 4.0F;
            if (quench > 0.0F) quench = Math.max(0.0F, quench - 1.0F);
            else thirst = Math.max(0, thirst - 1);
        }
        t.putFloat("exh", exh);
        if (p.level().getDifficulty() == Difficulty.PEACEFUL && p.tickCount % 20 == 0 && thirst < MAX) thirst++;
        t.putInt("thirst", thirst);
        t.putFloat("quench", quench);
        // sin agua: hace dano como el hambre (en facil para en 5 corazones, en normal en medio, en dificil mata)
        int timer = t.getInt("dmgTimer");
        if (thirst <= 0) {
            if (++timer >= 80) {
                timer = 0;
                Difficulty d = p.level().getDifficulty();
                if (p.getHealth() > 10.0F || d == Difficulty.HARD || p.getHealth() > 1.0F && d == Difficulty.NORMAL)
                {
                    damageTicks++;
                    p.hurt(damage(p), 1.0F);
                }
            }
        } else timer = 0;
        t.putInt("dmgTimer", timer);
        if (thirst != t.getInt("synced") || (int) quench != t.getInt("syncedQ")) sync(p);
    }

    /** Veces que la sed ha hecho dano (para las pruebas: los jugadores falsos no reciben dano). */
    public static int damageTicks;

    public static DamageSource damage(Player p) {
        return new DamageSource(p.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(THIRST_DAMAGE));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p instanceof FakePlayer) return;
        update(p);
    }

    // ------------------------------------------------------------------ beber

    /** Lo que da cada bebida o comida jugosa al terminar de usarla. Publico para las pruebas. */
    public static void onConsumed(ServerPlayer p, ItemStack stack) {
        if (stack.getItem() instanceof DrinkItem) return; // las bebidas del mod lo hacen ellas mismas
        if (stack.is(Items.POTION)) {
            if (PotionUtils.getPotion(stack) == Potions.WATER) {
                drink(p, 3, 0.0F);
                // agua sin purificar: puede sentar mal
                if (p.getRandom().nextFloat() < 0.5F) {
                    p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 20 * 20, 1));
                    p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 8, 0));
                    p.displayClientMessage(Component.translatable("snowsmc.thirst.dirty"), true);
                }
            } else drink(p, 2, 1.0F);
        } else if (stack.is(Items.MILK_BUCKET)) drink(p, 4, 2.0F);
        else if (stack.is(Items.HONEY_BOTTLE)) drink(p, 3, 1.0F);
        else if (stack.is(Items.MELON_SLICE) || stack.is(Items.SWEET_BERRIES) || stack.is(Items.GLOW_BERRIES) || stack.is(Items.APPLE)) drink(p, 1, 0.5F);
        else if (stack.is(Items.MUSHROOM_STEW) || stack.is(Items.BEETROOT_SOUP) || stack.is(Items.RABBIT_STEW) || stack.is(Items.SUSPICIOUS_STEW)) drink(p, 3, 2.0F);
    }

    @SubscribeEvent
    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer p && !(p instanceof FakePlayer)) onConsumed(p, event.getItem());
    }

    // ------------------------------------------------------------------ guardar al morir / cambiar de dimension

    /** Copia los datos del mod al nuevo jugador (al morir, la sed vuelve a estar llena; las escenas vistas se recuerdan). */
    public static void copyOnClone(Player from, Player to, boolean death) {
        CompoundTag src = from.getPersistentData();
        for (String k : new String[]{TAG, com.xpeak.snowsmc.temperature.BodyTemp.TAG}) {
            if (!death && src.contains(k)) to.getPersistentData().put(k, src.getCompound(k).copy());
            else to.getPersistentData().remove(k);
        }
        // lo que se recuerda siempre (tambien al morir): escenas vistas, encargos del Godlem, la escalera por la que subiste al cielo
        for (String k : new String[]{"SnowsScenes", "SnowsGodlem", "SnowsSkyReturn", "SnowsFirsts"})
            if (src.contains(k)) to.getPersistentData().put(k, src.get(k).copy());
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        copyOnClone(event.getOriginal(), event.getEntity(), event.isWasDeath());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) sync(p);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            data(p).putFloat("lastFood", foodValue(p));
            sync(p);
        }
    }

    @SubscribeEvent
    public static void onChangeDim(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) sync(p);
    }

    private Thirst() {}
}
