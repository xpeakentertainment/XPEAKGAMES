package com.xpeak.snowsmc.client.anim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Animaciones de la version 4, al estilo de Fresh Animations: las personas (el jugador, aldeanos, illagers, brujas,
 * piglins...) respiran, giran el cuerpo al andar, mueven la nariz y las orejas y gesticulan al hablar; los animales
 * mueven la cola, las orejas y la cabeza.
 */
public final class AnimModels2 {
    public static int frames;

    /** Devuelve las piezas a su postura original (las animaciones suman giros y desplazamientos sobre ella). */
    public static void resetAll(java.util.List<ModelPart> parts) {
        for (ModelPart p : parts) p.resetPose();
    }

    // ------------------------------------------------------------------ personas

    /** Vida para cualquier humanoide: respirar, balanceo del cuerpo al andar, trepar, nadar y llevar una luz en alto. */
    public static void human(HumanoidModel<?> m, LivingEntity e, float limbSwing, float amount, float age) {
        if (e == null || m.riding || e.isPassenger() || e.isSleeping() || e.isFallFlying() || e.isVisuallySwimming()) return;
        frames++;
        float id = e.getId() * 0.37F;
        // respiracion: el pecho sube y baja muy poco y los brazos se separan al tomar aire
        float breathe = Mth.sin(age * 0.075F + id);
        if (!m.crouching) {
            m.body.xRot += breathe * 0.012F;
            m.rightArm.zRot += 0.035F + breathe * 0.025F;
            m.leftArm.zRot -= 0.035F + breathe * 0.025F;
        }
        // andar: el cuerpo gira un poco contra los brazos y la cabeza lo compensa
        float walk = limbSwing * 0.6662F;
        float twist = Mth.sin(walk) * 0.11F * Math.min(1.0F, amount);
        if (m.attackTime <= 0.0F) {
            m.body.yRot += twist;
            m.head.yRot -= twist * 0.6F;
            m.rightArm.yRot += twist;
            m.leftArm.yRot += twist;
        }
        // trepar escaleras: brazos alternos hacia arriba
        if (e.onClimbable() && !e.onGround()) {
            float c = (float) e.getY() * 3.2F;
            m.rightArm.xRot = -2.4F + Mth.sin(c) * 0.55F;
            m.leftArm.xRot = -2.4F - Mth.sin(c) * 0.55F;
            m.rightLeg.xRot = -0.6F - Mth.sin(c) * 0.5F;
            m.leftLeg.xRot = -0.6F + Mth.sin(c) * 0.5F;
        }
        // en el agua (sin nadar): brazos que bracean
        if (e.isInWater() && !e.onGround()) {
            float sw = age * 0.25F;
            m.rightArm.zRot += 0.6F + Mth.sin(sw) * 0.35F;
            m.leftArm.zRot -= 0.6F + Mth.sin(sw) * 0.35F;
            m.rightLeg.xRot += Mth.sin(sw * 1.3F) * 0.4F;
            m.leftLeg.xRot -= Mth.sin(sw * 1.3F) * 0.4F;
        }
        // una antorcha o un farol en la mano se lleva un poco en alto, para alumbrar
        if (!e.isUsingItem() && m.attackTime <= 0.0F) {
            if (isLight(e.getMainHandItem())) lift(m, e.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? m.rightArm : m.leftArm);
            if (isLight(e.getOffhandItem())) lift(m, e.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? m.leftArm : m.rightArm);
        }
        // al quedarse quieto mira un poco a su alrededor
        if (amount < 0.05F && !(e instanceof Player)) m.head.zRot += Mth.sin(age * 0.021F + id) * 0.06F;
    }

    private static boolean isLight(ItemStack s) {
        return com.xpeak.snowsmc.client.DynamicLights.lightOf(s) > 0 && !s.isEmpty();
    }

    private static void lift(HumanoidModel<?> m, ModelPart arm) {
        arm.xRot = Math.min(arm.xRot, -0.55F) + Mth.sin(m.head.xRot) * 0.2F;
    }

    /** Copia los brazos y piernas a la segunda capa de la piel (mangas, pantalones, chaqueta, sombrero). */
    public static void copyLayers(PlayerModel<?> m) {
        m.hat.copyFrom(m.head);
        m.leftPants.copyFrom(m.leftLeg);
        m.rightPants.copyFrom(m.rightLeg);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightSleeve.copyFrom(m.rightArm);
        m.jacket.copyFrom(m.body);
    }

    /** Si el jugador esta hablando con esta entidad (dialogo abierto o tratos) gesticula. */
    static boolean talking(Entity e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.distanceToSqr(e) > 36.0) return false;
        var d = com.xpeak.snowsmc.client.DialogueScreen.current;
        return mc.screen instanceof net.minecraft.client.gui.screens.inventory.MerchantScreen
                || d != null && mc.screen == d && mc.crosshairPickEntity == e || d != null && mc.screen == d && mc.player.distanceToSqr(e) < 9.0;
    }

    /** Aldeanos, brujas y vendedores: nariz que se mueve, cabeza que asiente al hablar y brazos que gesticulan. */
    static void villagerLife(ModelPart head, ModelPart nose, ModelPart body, ModelPart arms, Entity e, float limbSwing, float amount, float age) {
        float id = e.getId() * 0.53F;
        if (nose != null) {
            nose.xRot += Mth.sin(age * 0.19F + id) * 0.05F;
            nose.zRot += Mth.sin(age * 0.13F + id) * 0.07F;
        }
        if (talking(e)) {
            head.xRot += Mth.sin(age * 0.45F) * 0.12F;
            if (nose != null) nose.xRot += Mth.sin(age * 0.9F) * 0.1F;
            if (arms != null) {
                arms.xRot += Mth.sin(age * 0.3F) * 0.18F - 0.15F;
                arms.y -= Mth.abs(Mth.sin(age * 0.3F)) * 0.6F;
            }
        }
        // al andar se balancean y dan saltitos
        body.zRot += Mth.sin(limbSwing * 0.6662F) * 0.05F * amount;
        if (arms != null && amount > 0.2F) arms.y += Mth.abs(Mth.cos(limbSwing * 0.6662F)) * 0.5F * amount;
    }

    public static class WitchAnim<T extends Entity> extends WitchModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        private final ModelPart headP, bodyP, arms;

        public WitchAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
            headP = root.getChild("head");
            bodyP = root.getChild("body");
            arms = root.getChild("arms");
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            villagerLife(headP, nose, bodyP, arms, e, limbSwing, amount, age);
            // la bruja se rie sola de vez en cuando (hombros arriba y abajo)
            float laugh = Mth.sin(age * 0.02F + e.getId());
            if (laugh > 0.92F) bodyP.y += Mth.sin(age * 1.6F) * 0.4F;
        }
    }

    public static class VillagerAnim2<T extends Entity> extends VillagerModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        private final ModelPart headP, bodyP, arms;

        public VillagerAnim2(ModelPart root) {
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
            arms.y = 3.0F + Mth.sin(age * 0.08F) * 0.18F; // respira
            arms.xRot = -0.75F + Mth.sin(age * 0.08F) * 0.03F;
            villagerLife(headP, nose, bodyP, arms, e, limbSwing, amount, age);
        }
    }

    public static class IllagerAnim<T extends AbstractIllager> extends IllagerModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        private final ModelPart headP, bodyP, arms, rightArmP, leftArmP;

        public IllagerAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
            headP = root.getChild("head");
            bodyP = root.getChild("body");
            arms = root.getChild("arms");
            rightArmP = root.getChild("right_arm");
            leftArmP = root.getChild("left_arm");
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            float id = e.getId() * 0.41F;
            // andan encorvados y desconfiados, mirando a los lados
            bodyP.xRot += 0.06F + Mth.sin(age * 0.07F + id) * 0.015F;
            headP.zRot += Mth.sin(age * 0.05F + id) * 0.07F;
            bodyP.yRot += Mth.sin(limbSwing * 0.6662F) * 0.12F * amount;
            arms.y += Mth.sin(age * 0.08F + id) * 0.2F;
            if (e.isAggressive()) {
                // enfadados: se echan hacia delante
                bodyP.xRot += 0.08F;
                headP.xRot += 0.1F;
                rightArmP.zRot += Mth.sin(age * 0.3F) * 0.05F;
                leftArmP.zRot -= Mth.sin(age * 0.3F) * 0.05F;
            }
        }
    }

    public static class PiglinAnim<T extends Mob> extends PiglinModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        private final ModelPart leftEarP;

        public PiglinAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
            leftEarP = head.getChild("left_ear");
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            AnimModels.humanoid(this, e, limbSwing, amount, age);
            human(this, e, limbSwing, amount, age);
            // las orejas rebotan al andar y se agitan de vez en cuando
            float flop = Mth.sin(limbSwing * 1.3F) * 0.35F * amount + Mth.sin(age * 0.12F + e.getId()) * 0.08F;
            float shake = Mth.sin(age * 0.035F + e.getId()) > 0.9F ? Mth.sin(age * 2.2F) * 0.3F : 0.0F;
            rightEar.zRot += flop + shake;
            leftEarP.zRot -= flop + shake;
            copyLayers(this);
        }
    }

    public static class ZombieVillagerAnim<T extends Zombie> extends ZombieVillagerModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        public ZombieVillagerAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            AnimModels.humanoid(this, e, limbSwing, amount, age);
            float sway = Mth.sin(limbSwing * 0.33F) * 0.13F * amount;
            body.zRot = sway;
            head.zRot = Mth.sin(age * 0.045F + e.getId()) * 0.12F + sway * 0.6F;
            hat.copyFrom(head);
        }
    }

    public static class DrownedAnim<T extends Zombie> extends DrownedModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        public DrownedAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            // flota como si siguiera bajo el agua
            float f = Mth.sin(age * 0.06F + e.getId());
            head.zRot = f * 0.1F;
            body.zRot = Mth.sin(limbSwing * 0.33F) * 0.1F * amount;
            leftArm.zRot -= 0.08F + f * 0.05F;
            rightArm.zRot += 0.08F + f * 0.05F;
            hat.copyFrom(head);
        }
    }

    public static class EndermanAnim<T extends LivingEntity> extends EndermanModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        public EndermanAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            float id = e.getId() * 0.7F;
            // brazos larguisimos que se mecen despacio y la cabeza ladeada
            if (!carrying) {
                rightArm.zRot += 0.06F + Mth.sin(age * 0.05F + id) * 0.05F;
                leftArm.zRot -= 0.06F + Mth.sin(age * 0.05F + id + 1.0F) * 0.05F;
            }
            head.zRot += Mth.sin(age * 0.03F + id) * 0.12F;
            if (creepy) head.zRot += Mth.sin(age * 0.9F) * 0.06F;
            hat.copyFrom(head);
        }
    }

    // ------------------------------------------------------------------ animales y bichos

    public static class SpiderAnim<T extends Entity> extends SpiderModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        private final ModelPart headP, body0, body1;
        private final ModelPart[] legs;

        public SpiderAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
            headP = root.getChild("head");
            body0 = root.getChild("body0");
            body1 = root.getChild("body1");
            String[] n = {"right_hind_leg", "left_hind_leg", "right_middle_hind_leg", "left_middle_hind_leg", "right_middle_front_leg",
                    "left_middle_front_leg", "right_front_leg", "left_front_leg"};
            legs = new ModelPart[n.length];
            for (int i = 0; i < n.length; i++) legs[i] = root.getChild(n[i]);
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            float id = e.getId() * 0.9F;
            // el abdomen respira y se balancea; quieta, mueve las patas de vez en cuando
            body1.xRot += Mth.sin(age * 0.1F + id) * 0.06F;
            body1.yRot += Mth.sin(limbSwing * 0.6662F) * 0.12F * amount;
            float bob = Mth.abs(Mth.sin(limbSwing * 1.3F)) * amount;
            for (ModelPart p : new ModelPart[]{headP, body0, body1}) p.y += -bob * 0.7F;
            if (amount < 0.05F)
                for (int i = 0; i < legs.length; i++) legs[i].zRot += Mth.sin(age * 0.2F + i * 1.3F + id) * (Mth.sin(age * 0.03F + i) > 0.8F ? 0.12F : 0.02F);
            headP.zRot += Mth.sin(age * 0.07F + id) * 0.08F;
        }
    }

    public static class IronGolemAnim<T extends IronGolem> extends IronGolemModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        private final ModelPart headP, bodyP;

        public IronGolemAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
            headP = root.getChild("head");
            bodyP = root.getChild("body");
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            // pesado: el cuerpo se ladea con cada paso y la cabeza mira despacio
            bodyP.zRot += Mth.sin(limbSwing * 0.6662F) * 0.06F * amount;
            bodyP.xRot += Mth.sin(age * 0.05F) * 0.01F;
            headP.zRot += Mth.sin(age * 0.025F + e.getId()) * 0.06F;
        }
    }

    public static class WolfAnim<T extends Wolf> extends WolfModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        private final ModelPart headP, realHead, tail;

        public WolfAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
            headP = root.getChild("head");
            realHead = headP.getChild("real_head");
            tail = root.getChild("tail");
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            // contento si esta domesticado: menea la cola; ladea la cabeza mirando al jugador
            float wag = e.isTame() ? Mth.sin(age * 0.6F) * 0.45F : Mth.sin(age * 0.1F + e.getId()) * 0.12F;
            tail.yRot += wag;
            if (amount < 0.1F) realHead.zRot += Mth.sin(age * 0.04F + e.getId()) * 0.12F;
            headP.y += Mth.sin(limbSwing * 1.33F) * 0.3F * amount;
        }
    }

    public static class SheepAnim<T extends Sheep> extends SheepModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        public SheepAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            sheepLife(head, body, e, limbSwing, amount, age);
        }
    }

    public static class SheepFurAnim<T extends Sheep> extends SheepFurModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        public SheepFurAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            sheepLife(head, body, e, limbSwing, amount, age);
        }
    }

    static void sheepLife(ModelPart head, ModelPart body, Entity e, float limbSwing, float amount, float age) {
        head.zRot = Mth.sin(age * 0.05F + e.getId()) * 0.07F;
        head.xRot += Mth.sin(limbSwing * 1.33F) * 0.06F * amount;
        body.zRot = Mth.sin(limbSwing * 0.6662F) * 0.04F * amount;
    }

    public static class PolarBearAnim<T extends PolarBear> extends PolarBearModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        public PolarBearAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            head.zRot = Mth.sin(limbSwing * 0.6662F) * 0.1F * amount + Mth.sin(age * 0.04F + e.getId()) * 0.05F;
            body.zRot = Mth.sin(limbSwing * 0.6662F) * 0.05F * amount;
            float g = AnimModels.graze(e, age, amount);
            head.xRot += g * 0.5F;
        }
    }

    public static class GoatAnim<T extends Goat> extends GoatModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        public GoatAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            float g = AnimModels.graze(e, age, amount);
            head.xRot += g * 0.8F;
            head.zRot = Mth.sin(age * 0.06F + e.getId()) * 0.06F;
        }
    }

    public static class HorseAnim<T extends AbstractHorse> extends HorseModel<T> {
        /** Todas las piezas: se vuelven a su postura original al empezar cada fotograma (si no, los "+=" se acumulan). */
        private java.util.List<ModelPart> allParts = java.util.List.of();

        @Override
        public void prepareMobModel(T e, float limbSwing, float amount, float partialTick) {
            AnimModels2.resetAll(allParts);
            super.prepareMobModel(e, limbSwing, amount, partialTick);
        }

        private final ModelPart tail;

        public HorseAnim(ModelPart root) {
            super(root);
            allParts = root.getAllParts().toList();
            tail = body.getChild("tail");
        }

        @Override
        public void setupAnim(T e, float limbSwing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, amount, age, headYaw, headPitch);
            // espanta moscas con la cola y cabecea al andar
            tail.yRot += Mth.sin(age * 0.09F + e.getId()) * 0.25F;
            tail.zRot += Mth.sin(age * 0.13F + e.getId()) * 0.08F;
            headParts.xRot += Mth.sin(limbSwing * 0.6662F * 2.0F) * 0.06F * amount;
        }
    }

    private AnimModels2() {}
}
