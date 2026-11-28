package com.xpeak.snowsmc.animal;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.sounds.SoundEvents;

/** Disparo a distancia de los mobs nuevos: esporas venenosas, hielo que ralentiza o bolas de fuego. */
public class SnowRangedGoal extends Goal {
    private final SnowMonster mob;
    private int cooldown = 40;

    public SnowRangedGoal(SnowMonster mob) {
        this.mob = mob;
    }

    @Override
    public boolean canUse() {
        LivingEntity t = mob.getTarget();
        return t != null && t.isAlive();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity t = mob.getTarget();
        if (t == null) return;
        if (--cooldown > 0) return;
        double d = mob.distanceTo(t);
        if (d < 3.0D || d > 18.0D || !mob.hasLineOfSight(t)) {
            cooldown = 10;
            return;
        }
        cooldown = 50 + mob.getRandom().nextInt(30);
        double dx = t.getX() - mob.getX(), dy = t.getY(0.4D) - mob.getEyeY(), dz = t.getZ() - mob.getZ();
        if (mob.has("shoot_fire")) {
            SmallFireball f = new SmallFireball(mob.level(), mob, dx, dy, dz);
            f.setPos(mob.getX(), mob.getEyeY() - 0.2D, mob.getZ());
            mob.level().addFreshEntity(f);
            mob.playSound(SoundEvents.BLAZE_SHOOT, 1.0F, 1.0F);
            return;
        }
        ThrownPotion p = new ThrownPotion(mob.level(), mob);
        p.setItem(PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), mob.has("shoot_poison") ? Potions.POISON : Potions.SLOWNESS));
        p.setXRot(p.getXRot() + 20.0F);
        p.shoot(dx, dy + d * 0.2D, dz, 0.75F, 6.0F);
        mob.level().addFreshEntity(p);
        mob.playSound(SoundEvents.WITCH_THROW, 1.0F, 0.8F + mob.getRandom().nextFloat() * 0.4F);
    }
}
