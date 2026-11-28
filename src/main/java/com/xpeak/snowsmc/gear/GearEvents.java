package com.xpeak.snowsmc.gear;

import com.xpeak.snowsmc.SnowsMod;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Bonus por llevar el conjunto completo: cobre (inmune a los rayos y rapido en tormenta), amatista (prisa), esmeralda (heroe de la aldea). */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID)
public final class GearEvents {
    public static boolean fullSet(LivingEntity e, ArmorMaterial mat) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = e.getItemBySlot(slot);
            if (!(s.getItem() instanceof ArmorItem a) || a.getMaterial() != mat) return false;
        }
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player p = event.player;
        if (event.phase != TickEvent.Phase.END || p.level().isClientSide || p.tickCount % 40 != 0) return;
        if (fullSet(p, GearMaterials.EMERALD_ARMOR)) {
            p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 120, 0, true, false, true));
        }
        if (fullSet(p, GearMaterials.AMETHYST_ARMOR)) {
            p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 120, 0, true, false, true));
        }
        if (fullSet(p, GearMaterials.COPPER_ARMOR) && p.level().isThundering()) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 1, true, false, true));
        }
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getSource().is(DamageTypes.LIGHTNING_BOLT) && fullSet(event.getEntity(), GearMaterials.COPPER_ARMOR)) {
            event.setCanceled(true);
        }
    }

    private GearEvents() {}
}
