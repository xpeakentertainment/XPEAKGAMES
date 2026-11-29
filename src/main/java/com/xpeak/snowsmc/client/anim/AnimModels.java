package com.xpeak.snowsmc.client.anim;

import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.UseAnim;

/**
 * Animaciones nuevas para el juego de siempre: los modelos de Minecraft con un poco mas de vida. Cada clase hereda del
 * modelo original (asi armaduras y capas siguen funcionando) y despues de la animacion de siempre anade la suya.
 */
public final class AnimModels {

    /** Cosas comunes a todos los humanoides: inclinarse al correr, saltar y caer, encogerse al recibir un golpe, comer y beber. */
    public static void humanoid(HumanoidModel<?> m, LivingEntity e, float limbSwing, float amount, float age) {
        if (e == null || m.riding || e.isPassenger() || e.isFallFlying() || e.isVisuallySwimming() || e.isSleeping()) return;
        boolean flying = e instanceof Player p && p.getAbilities().flying;
        // inclinarse hacia delante al correr (girando el cuerpo sobre la cadera)
        if (!m.crouching && e.isSprinting() && e.onGround() && !flying) {
            float lean = 0.26F * Mth.clamp(amount * 1.6F, 0F, 1F);
            float s = Mth.sin(lean), c = Mth.cos(lean);
            m.body.xRot += lean;
            m.body.z = -12F * s;
            m.body.y = 12F * (1F - c);
            m.head.z = m.body.z;
            m.head.y = m.body.y;
            for (ModelPart arm : new ModelPart[]{m.rightArm, m.leftArm}) {
                arm.z = m.body.z + 2F * s;
                arm.y = m.body.y + 2F * c;
                arm.xRot += lean;
            }
        }
        // en el aire: brazos abiertos al saltar, agitandolos al caer
        double dy = e.getY() - e.yo;
        if (!e.onGround() && !flying && !e.isInWater() && !e.onClimbable() && !m.crouching) {
            if (dy < -0.3) {
                float f = Mth.clamp((float) (-dy - 0.3) * 2F, 0F, 1F);
                m.rightArm.xRot = Mth.lerp(f, m.rightArm.xRot, -2.7F + Mth.sin(age * 0.9F) * 0.45F);
                m.leftArm.xRot = Mth.lerp(f, m.leftArm.xRot, -2.7F + Mth.sin(age * 0.9F + Mth.PI) * 0.45F);
                m.rightArm.zRot += 0.45F * f;
                m.leftArm.zRot -= 0.45F * f;
                m.rightLeg.xRot = Mth.lerp(f, m.rightLeg.xRot, Mth.sin(age * 0.7F) * 0.5F);
                m.leftLeg.xRot = Mth.lerp(f, m.leftLeg.xRot, -Mth.sin(age * 0.7F) * 0.5F);
            } else if (dy > 0.02) {
                m.rightArm.zRot += 0.28F;
                m.leftArm.zRot -= 0.28F;
                m.rightLeg.xRot = Mth.lerp(0.7F, m.rightLeg.xRot, -0.55F);
                m.leftLeg.xRot = Mth.lerp(0.7F, m.leftLeg.xRot, 0.2F);
            }
        }
        // golpe recibido: se encoge un instante
        if (e.hurtTime > 0) {
            float f = e.hurtTime / 10F;
            m.head.xRot -= 0.22F * f;
            m.rightArm.zRot += 0.28F * f;
            m.leftArm.zRot -= 0.28F * f;
            m.body.xRot -= 0.06F * f;
        }
        // comer y beber tambien se ve desde fuera: el brazo lleva la comida o la bebida a la boca
        if (e.isUsingItem()) {
            UseAnim anim = e.getUseItem().getUseAnimation();
            if (anim == UseAnim.EAT || anim == UseAnim.DRINK) {
                boolean eat = anim == UseAnim.EAT;
                HumanoidArm side = e.getUsedItemHand() == InteractionHand.MAIN_HAND ? e.getMainArm() : e.getMainArm().getOpposite();
                ModelPart arm = side == HumanoidArm.RIGHT ? m.rightArm : m.leftArm;
                arm.xRot = -1.65F + m.head.xRot * 0.5F + Mth.sin(age * (eat ? 1.4F : 0.45F)) * (eat ? 0.14F : 0.05F);
                arm.yRot = (side == HumanoidArm.RIGHT ? -0.5F : 0.5F) + m.head.yRot * 0.4F;
                arm.zRot = 0F;
                if (eat) m.head.xRot += Mth.sin(age * 1.4F) * 0.07F;
                else m.head.xRot -= 0.3F;
            }
        }
    }

    // ------------------------------------------------------------------ jugador

    public static class PlayerAnim extends PlayerModel<AbstractClientPlayer> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(AbstractClientPlayer e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        private final ModelPart cape;

        public PlayerAnim(ModelPart root, boolean slim) {
            super(root, slim);
            allParts = root.getAllParts().toList();
            cape = root.getChild("cloak");
        }

        @Override
        public void setupAnim(AbstractClientPlayer e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            humanoid(this, e, limbSwing, amount, age);
            AnimModels2.human(this, e, limbSwing, amount, age);
            hat.copyFrom(head);
            leftPants.copyFrom(leftLeg);
            rightPants.copyFrom(rightLeg);
            leftSleeve.copyFrom(leftArm);
            rightSleeve.copyFrom(rightArm);
            jacket.copyFrom(body);
            if (!crouching) {
                cape.z = body.z;
                cape.y = body.y;
            }
        }
    }

    // ------------------------------------------------------------------ monstruos

    public static class ZombieAnim<T extends Zombie> extends ZombieModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        public ZombieAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            humanoid(this, e, limbSwing, amount, age);
            // anda tambaleandose y con la cabeza ladeada
            float sway = Mth.sin(limbSwing * 0.33F) * 0.13F * amount;
            body.zRot = sway;
            head.zRot = Mth.sin(age * 0.045F + e.getId()) * 0.12F + sway * 0.6F;
            rightArm.yRot += Mth.sin(age * 0.1F) * 0.09F;
            leftArm.yRot -= Mth.sin(age * 0.1F + 1.3F) * 0.09F;
            hat.copyFrom(head);
        }
    }

    public static class SkeletonAnim<T extends Mob & RangedAttackMob> extends SkeletonModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        public SkeletonAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            humanoid(this, e, limbSwing, amount, age);
            head.zRot = Mth.sin(age * 0.07F + e.getId()) * 0.07F;
            if (e.hurtTime > 0) head.yRot += Mth.sin(age * 3.1F) * 0.25F * e.hurtTime / 10F; // traqueteo de huesos
            body.zRot = Mth.sin(limbSwing * 0.6662F) * 0.05F * amount;
            hat.copyFrom(head);
        }
    }

    public static class CreeperAnim<T extends Entity> extends CreeperModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        private final ModelPart headP, bodyP;

        public CreeperAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
            headP = root.getChild("head");
            bodyP = root.getChild("body");
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            float sway = Mth.sin(limbSwing * 0.6662F) * 0.06F * amount;
            bodyP.zRot = sway;
            headP.zRot = sway * 0.8F;
            headP.y = 6.0F + Mth.sin(age * 0.11F) * 0.3F; // respira
        }
    }

    // ------------------------------------------------------------------ animales

    /** Pastar: de vez en cuando bajan la cabeza (cada uno a su ritmo). */
    static float graze(Entity e, float age, float amount) {
        if (amount > 0.12F) return 0F;
        float s = Mth.sin(age * 0.018F + e.getId() * 1.7F);
        return s > 0.75F ? (s - 0.75F) / 0.25F : 0F;
    }

    public static class CowAnim<T extends Entity> extends CowModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        public CowAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            float g = graze(e, age, amount);
            head.xRot += g * 0.95F + Mth.sin(limbSwing * 1.33F) * 0.07F * amount;
            head.y = 4.0F + g * 1.5F;
            head.zRot = Mth.sin(age * 0.04F + e.getId()) * 0.05F;
        }
    }

    public static class PigAnim<T extends Entity> extends PigModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        public PigAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            float g = graze(e, age, amount);
            head.xRot += g * 0.6F + Mth.sin(limbSwing * 1.33F) * 0.08F * amount;
            head.zRot = Mth.sin(age * 0.3F) * 0.04F * g + Mth.sin(age * 0.05F + e.getId()) * 0.04F; // hocica
        }
    }

    public static class ChickenAnim<T extends Entity> extends ChickenModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        private final ModelPart headP, beak, wattle, rightWing, leftWing;

        public ChickenAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
            headP = root.getChild("head");
            beak = root.getChild("beak");
            wattle = root.getChild("red_thing");
            rightWing = root.getChild("right_wing");
            leftWing = root.getChild("left_wing");
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            // picotea cuando esta quieta y mueve la cabeza adelante y atras al andar
            float s = Mth.sin(age * 0.06F + e.getId() * 2.3F);
            float peck = amount < 0.1F && s > 0.85F ? (s - 0.85F) / 0.15F : 0F;
            float bob = Mth.sin(limbSwing * 1.3F) * 0.9F * amount;
            for (ModelPart p : new ModelPart[]{headP, beak, wattle}) {
                p.xRot += peck * 1.0F;
                p.z = -4.0F + bob;
            }
            float flap = Math.abs(Mth.sin(limbSwing * 1.33F)) * 0.3F * amount;
            rightWing.zRot += flap;
            leftWing.zRot -= flap;
        }
    }

    public static class VillagerAnim<T extends Entity> extends VillagerModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        private final ModelPart headP, bodyP, arms;

        public VillagerAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
            headP = root.getChild("head");
            bodyP = root.getChild("body");
            arms = root.getChild("arms");
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            if (headP.zRot == 0F) headP.zRot = Mth.sin(age * 0.03F + e.getId()) * 0.08F; // ladea la cabeza al pensar
            bodyP.zRot = Mth.sin(limbSwing * 0.6662F) * 0.05F * amount;
            arms.y = 3.0F + Mth.sin(age * 0.08F) * 0.18F; // respira
            arms.xRot = -0.75F + Mth.sin(age * 0.08F) * 0.03F;
        }
    }

    private AnimModels() {}
}
