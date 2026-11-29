package com.xpeak.snowsmc.temperature;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.network.V4Network;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Temperatura corporal. El cuerpo va poco a poco hacia la temperatura del sitio donde estas: el bioma, si esta nublado o
 * lloviendo (hace mas frio), si es de noche, la altura, el agua, el fuego y la lava cerca, el Nether (calor), el End (frio)...
 * La ropa de cuero abriga. Con mucho frio vas mas lento y te congelas; con mucho calor te da mas sed y un golpe de calor.
 * Escala: 0 = a gusto, -20 = congelado, +20 = abrasado.
 */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID)
public final class BodyTemp {
    public static final float MIN = -20.0F, MAX = 20.0F;
    /** A partir de aqui se nota (lentitud / mas sed). */
    public static final float COLD = -9.0F, HOT = 9.0F;
    /** A partir de aqui hace dano. */
    public static final float FREEZING = -18.0F, BURNING = 18.0F;
    public static final ResourceKey<DamageType> HYPOTHERMIA = ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(SnowsMod.MODID, "hypothermia"));
    public static final ResourceKey<DamageType> HEATSTROKE = ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(SnowsMod.MODID, "heatstroke"));
    public static final String TAG = "SnowsTemp";
    /** Cuanto se acerca el cuerpo a la temperatura del sitio cada segundo. */
    public static final float RATE = 0.06F;
    public static int damageTicks;

    // ------------------------------------------------------------------ datos

    private static CompoundTag data(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(TAG)) {
            CompoundTag t = new CompoundTag();
            t.putFloat("body", 0.0F);
            t.putFloat("target", 0.0F);
            root.put(TAG, t);
        }
        return root.getCompound(TAG);
    }

    public static float body(Player p) {
        return data(p).getFloat("body");
    }

    public static float target(Player p) {
        return data(p).getFloat("target");
    }

    public static void setBody(Player p, float v) {
        data(p).putFloat("body", Mth.clamp(v, MIN, MAX));
        if (p instanceof ServerPlayer sp) sync(sp);
    }

    public static void sync(ServerPlayer p) {
        if (p instanceof FakePlayer) return;
        CompoundTag t = data(p);
        V4Network.sendTemp(p, t.getFloat("body"), t.getFloat("target"));
        t.putFloat("sentB", t.getFloat("body"));
        t.putFloat("sentT", t.getFloat("target"));
    }

    // ------------------------------------------------------------------ temperatura del sitio

    private static final ResourceKey<Level> OUTER_END = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(SnowsMod.MODID, "outer_end"));
    public static final ResourceKey<Level> SKY = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(SnowsMod.MODID, "sky"));

    /** Temperatura del aire de un bioma (sin tiempo ni hora). */
    public static float biomeTemp(float base) {
        return Mth.clamp((base - 0.75F) * 10.0F, -16.0F, 14.0F);
    }

    /** Temperatura que tiene el sitio donde esta el jugador. */
    public static float ambient(Player p) {
        Level l = p.level();
        BlockPos pos = p.blockPosition();
        ResourceKey<Level> dim = l.dimension();
        float t;
        if (dim == Level.NETHER) {
            var b = l.getBiome(pos);
            t = b.is(Biomes.SOUL_SAND_VALLEY) ? 9.0F : b.is(Biomes.WARPED_FOREST) ? 10.0F : b.is(Biomes.BASALT_DELTAS) ? 15.0F : 13.0F;
        } else if (dim == Level.END) {
            t = -6.0F;
        } else if (dim == OUTER_END) {
            t = -9.0F;
        } else if (dim == SKY) {
            t = 1.5F; // en el cielo siempre se esta a gusto
        } else if (dim == com.xpeak.snowsmc.limbo.Limbo.LIMBO) {
            t = -3.0F;
        } else if (dim == com.xpeak.snowsmc.aqua.AquaRealm.LEVEL) {
            t = 6.0F; // Aquaria: agua templada (con el -6 de estar en el agua queda a gusto)
        } else {
            Biome biome = l.getBiome(pos).value();
            float base = biome.getBaseTemperature();
            t = biomeTemp(base);
            boolean sky = l.canSeeSky(BlockPos.containing(p.getEyePosition()));
            boolean underground = !sky && pos.getY() < l.getSeaLevel() - 2 && l.getBrightness(LightLayer.SKY, pos) <= 2;
            if (underground) {
                // las cuevas son templadas y cuanto mas hondo, mas calor
                t *= 0.35F;
                if (pos.getY() < 0) t += Math.min(6.0F, 2.0F - pos.getY() / 16.0F);
            } else {
                if (l.isRaining()) {
                    t -= 4.0F; // nublado: hace frio
                    if (l.isThundering()) t -= 2.0F;
                    if (sky && l.isRainingAt(pos.above())) t -= 3.0F; // y encima te mojas
                    else if (sky && biome.coldEnoughToSnow(pos)) t -= 2.0F; // nevando
                }
                boolean day = l.isDay();
                if (!day) t -= base >= 1.5F ? 9.0F : 5.0F; // el desierto de noche es helado
                else if (sky && !l.isRaining()) t += 2.5F; // al sol
                if (pos.getY() > 100) t -= (pos.getY() - 100) / 14.0F;
            }
        }
        if (p.isInWaterOrBubble()) t -= 6.0F;
        if (p.isInPowderSnow || p.wasInPowderSnow) t -= 8.0F;
        if (p.isInLava()) t += 20.0F;
        else if (p.isOnFire()) t += 10.0F;
        t += nearby(l, pos);
        if (p.isSprinting()) t += 1.5F;
        t = clothing(p, t);
        if (t > 0.0F && p.hasEffect(MobEffects.FIRE_RESISTANCE)) t *= 0.2F;
        return Mth.clamp(t, -24.0F, 24.0F);
    }

    /** Calor (fuego, lava, hogueras, hornos encendidos, antorchas) y frio (hielo, nieve) que hay alrededor. */
    public static float nearby(Level l, BlockPos c) {
        float heat = 0.0F, cold = 0.0F;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -3; dx <= 3; dx++)
            for (int dy = -2; dy <= 2; dy++)
                for (int dz = -3; dz <= 3; dz++) {
                    m.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    BlockState s = l.getBlockState(m);
                    if (s.isAir()) continue;
                    float d = 1.0F + Mth.sqrt(dx * dx + dy * dy + dz * dz);
                    if (s.is(Blocks.LAVA)) heat += 8.0F / d;
                    else if (s.is(BlockTags.FIRE)) heat += 6.0F / d;
                    else if (s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT)) heat += 7.0F / d;
                    else if (s.is(Blocks.MAGMA_BLOCK)) heat += 3.0F / d;
                    else if (s.getBlock() instanceof AbstractFurnaceBlock && s.getValue(AbstractFurnaceBlock.LIT)) heat += 4.0F / d;
                    else if (s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH) || s.is(Blocks.LANTERN) || s.is(Blocks.SOUL_LANTERN)) heat += 0.8F / d;
                    else if (s.is(BlockTags.ICE) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW)) cold += 0.6F / d;
                }
        return Math.min(heat, 14.0F) - Math.min(cold, 5.0F);
    }

    /** La ropa de cuero abriga; con calor, la armadura de metal agobia. */
    public static float clothing(Player p, float t) {
        int leather = 0, metal = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = p.getItemBySlot(slot);
            if (s.getItem() instanceof ArmorItem a) {
                if (a.getMaterial() == ArmorMaterials.LEATHER) leather++;
                else metal++;
            }
        }
        if (t < 0.0F) return Math.min(0.0F, t + leather * 3.5F + metal * 0.5F);
        if (t > 4.0F) return t + leather * 1.0F + metal * 0.6F;
        return t;
    }

    // ------------------------------------------------------------------ cada tick

    /** Un tick del jugador (publico para las pruebas). */
    public static void update(ServerPlayer p) {
        CompoundTag t = data(p);
        float body = t.getFloat("body");
        boolean safe = p.isCreative() || p.isSpectator();
        if (p.tickCount % 20 == 3) {
            float target = safe ? 0.0F : ambient(p);
            t.putFloat("target", target);
            body += (target - body) * RATE;
            if (Math.abs(target - body) < 0.02F) body = target;
            body = Mth.clamp(body, MIN, MAX);
            t.putFloat("body", body);
            if (!safe) effects(p, body);
            if (Math.abs(body - t.getFloat("sentB")) > 0.05F || Math.abs(target - t.getFloat("sentT")) > 0.25F) sync(p);
        }
        // congelarse se ve como en la nieve polvo (y a partir de cierto frio, hace dano como ella)
        if (!safe && body <= COLD - 1.0F) {
            int want = (int) (140 * Mth.clamp((-body - 10.0F) / 8.0F, 0.0F, 1.0F)) + (body <= FREEZING ? 4 : 0);
            if (p.getTicksFrozen() < want) p.setTicksFrozen(want);
        }
    }

    public static void effects(ServerPlayer p, float body) {
        boolean hurt = p.level().getDifficulty() != Difficulty.PEACEFUL;
        CompoundTag t = data(p);
        int timer = t.getInt("dmg") + 1;
        if (body <= COLD) {
            p.causeFoodExhaustion(0.06F); // tiritar gasta energia
            if (body <= COLD - 3.0F) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, body <= FREEZING + 2.0F ? 1 : 0, true, false, true));
            if (body <= COLD - 6.0F) p.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 50, 0, true, false, true));
        }
        if (body >= HOT + 4.0F) p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 0, true, false, true));
        if (body >= BURNING - 2.0F && p.getRandom().nextInt(6) == 0) p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0, true, false, true));
        if (body <= FREEZING || body >= BURNING) {
            if (timer >= 3) {
                timer = 0;
                if (hurt) {
                    damageTicks++;
                    p.hurt(damage(p, body < 0.0F ? HYPOTHERMIA : HEATSTROKE), 1.0F);
                }
            }
        } else timer = 0;
        t.putInt("dmg", timer);
        // avisos al pasar de nivel
        int band = body <= FREEZING ? -2 : body <= COLD ? -1 : body >= BURNING ? 2 : body >= HOT ? 1 : 0;
        int last = t.getInt("band");
        if (band != last) {
            t.putInt("band", band);
            if (Math.abs(band) > Math.abs(last) && band != 0)
                p.displayClientMessage(Component.translatable("snowsmc.temp.warn." + (band < 0 ? "cold" : "hot") + Math.abs(band)), true);
        }
    }

    /** Con calor la sed baja mas deprisa (x1 a x2). */
    public static float thirstFactor(Player p) {
        float b = body(p);
        return b <= HOT ? 1.0F : 1.0F + Mth.clamp((b - HOT) / (MAX - HOT), 0.0F, 1.0F);
    }

    public static DamageSource damage(Player p, ResourceKey<DamageType> type) {
        return new DamageSource(p.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p instanceof FakePlayer) return;
        update(p);
    }

    // ------------------------------------------------------------------ comida y bebida

    /** Cuanto cambia la temperatura del cuerpo al tomar algo (negativo = refresca). Publico para la descripcion y las pruebas. */
    public static float drinkTemp(ItemStack s) {
        if (s.isEmpty()) return 0.0F;
        if (s.getItem() == com.xpeak.snowsmc.thirst.ThirstContent.HOT_CHOCOLATE.get()) return 6.0F;
        if (s.getItem() == com.xpeak.snowsmc.thirst.ThirstContent.PURIFIED_WATER.get()) return -2.5F;
        if (s.getItem() == com.xpeak.snowsmc.thirst.ThirstContent.ENERGY_DRINK.get()) return -3.0F;
        if (s.is(Items.POTION) && PotionUtils.getPotion(s) == Potions.WATER) return -2.0F;
        if (s.is(Items.MELON_SLICE) || s.is(Items.MILK_BUCKET)) return -1.5F;
        if (s.is(Items.MUSHROOM_STEW) || s.is(Items.BEETROOT_SOUP) || s.is(Items.RABBIT_STEW) || s.is(Items.SUSPICIOUS_STEW)) return 4.0F;
        return 0.0F;
    }

    public static void onConsumed(Player p, ItemStack s) {
        float d = drinkTemp(s);
        if (d == 0.0F) return;
        float b = body(p);
        // refresca si tienes calor (o templa si tienes frio), pero no te lleva al otro extremo
        if (d < 0.0F && b > -6.0F) setBody(p, Math.max(-6.0F, b + d));
        else if (d > 0.0F && b < 6.0F) setBody(p, Math.min(6.0F, b + d));
    }

    @SubscribeEvent
    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer p && !(p instanceof FakePlayer)) onConsumed(p, event.getItem());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) sync(p);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            if (!event.isEndConquered()) data(p).putFloat("body", 0.0F);
            sync(p);
        }
    }

    @SubscribeEvent
    public static void onChangeDim(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) sync(p);
    }

    private BodyTemp() {}
}
