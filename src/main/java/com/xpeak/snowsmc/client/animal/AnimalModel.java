package com.xpeak.snowsmc.client.animal;

import com.xpeak.snowsmc.animal.SnowCreature;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Modelo comun de todos los animales. Las animaciones van por el nombre de la pieza:
 * head, leg_fl/fr/bl/br, leg_l/leg_r, arm_l/arm_r, leg_l1..r4 (insectos), wing_l/wing_r, tail, tail2, neck, trunk, seg1..6, tentacle1..6.
 */
public class AnimalModel<T extends Mob & SnowCreature> extends HierarchicalModel<T> {
    private final ModelPart root;
    private final Map<String, ModelPart> parts = new HashMap<>();

    public AnimalModel(ModelPart root, String id) {
        this.root = root;
        Map<String, List<String>> paths = AnimalModelLoader.PATHS.getOrDefault(id, Map.of());
        for (Map.Entry<String, List<String>> e : paths.entrySet()) {
            ModelPart p = root;
            try {
                for (String n : e.getValue()) p = p.getChild(n);
                parts.put(e.getKey(), p);
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    private ModelPart p(String name) {
        return parts.get(name);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float walk = limbSwing * 0.6662F;
        float amt = Math.min(1.0F, limbSwingAmount);
        boolean flying = !entity.onGround() && entity.spec().flying();
        boolean sitting = entity.sittingPose();

        ModelPart head = p("head");
        if (head != null) {
            head.yRot += headYaw * Mth.DEG_TO_RAD * (p("neck") != null ? 0.5F : 1.0F);
            head.xRot += headPitch * Mth.DEG_TO_RAD * 0.8F;
        }
        ModelPart neck = p("neck");
        if (neck != null) neck.yRot += headYaw * Mth.DEG_TO_RAD * 0.5F;

        swing("leg_fl", walk, amt, 1.2F, 0.0F);
        swing("leg_br", walk, amt, 1.2F, 0.0F);
        swing("leg_fr", walk, amt, 1.2F, Mth.PI);
        swing("leg_bl", walk, amt, 1.2F, Mth.PI);
        swing("leg_l", walk, amt, 1.1F, 0.0F);
        swing("leg_r", walk, amt, 1.1F, Mth.PI);
        swing("arm_l", walk, amt, 0.9F, Mth.PI);
        swing("arm_r", walk, amt, 0.9F, 0.0F);
        for (int i = 1; i <= 4; i++) {
            ModelPart l = p("leg_l" + i), r = p("leg_r" + i);
            float ph = i * 1.7F;
            if (l != null) l.yRot += Mth.cos(walk * 2.0F + ph) * 0.4F * amt;
            if (r != null) r.yRot += Mth.cos(walk * 2.0F + ph + Mth.PI) * 0.4F * amt;
        }

        ModelPart wl = p("wing_l"), wr = p("wing_r");
        boolean swims = entity.spec().swims();
        boolean inWater = entity.isInWater();
        if (swims && wl != null && wr != null) {
            // mantas y rayas: las alas ondulan despacio
            float f = Mth.sin(age * 0.15F) * (inWater ? 0.4F : 0.08F);
            wl.zRot += f;
            wr.zRot -= f;
        } else if (wl != null && wr != null) {
            if (flying) {
                boolean insect = entity.spec().kind() == com.xpeak.snowsmc.animal.AnimalSpec.Kind.HOVER;
                float f = Mth.sin(age * (insect ? 2.6F : 0.9F)) * (insect ? 0.6F : 0.9F);
                if (insect && wl.xRot == 0.0F && wl.zRot == 0.0F) {
                    wl.zRot += f;
                    wr.zRot -= f;
                } else {
                    wl.zRot += 0.4F + f;
                    wr.zRot -= 0.4F + f;
                }
            } else {
                float f = Mth.sin(age * 0.08F) * 0.03F;
                wl.zRot += f;
                wr.zRot -= f;
            }
        }

        ModelPart tail = p("tail");
        if (tail != null) {
            tail.yRot += Mth.sin(age * 0.12F) * 0.18F + Mth.cos(walk) * 0.2F * amt;
        }
        ModelPart tail2 = p("tail2");
        if (tail2 != null) tail2.yRot += Mth.sin(age * 0.12F - 0.8F) * 0.25F + Mth.cos(walk - 0.8F) * 0.3F * amt;
        ModelPart trunk = p("trunk");
        if (trunk != null) trunk.xRot += Mth.sin(age * 0.07F) * 0.12F;
        ModelPart fan = p("fan");
        if (fan != null) fan.xRot += Mth.sin(age * 0.05F) * 0.05F;
        for (int i = 1; i <= 8; i++) {
            ModelPart seg = p("seg" + i);
            if (seg != null) seg.yRot += Mth.sin(age * 0.25F + i * 0.9F + walk) * (i == 1 ? 0.15F : 0.3F);
            ModelPart t = p("tentacle" + i);
            if (t != null) {
                t.xRot += Mth.sin(age * 0.15F + i) * 0.18F;
                t.zRot += Mth.cos(age * 0.13F + i * 1.3F) * 0.18F;
            }
        }
        ModelPart body = p("body");
        String sid = entity.spec().id();
        if (body != null && (sid.equals("void_jellyfish") || sid.equals("jellyfish") || sid.equals("abyssal_jelly"))) {
            body.y += Mth.sin(age * 0.1F) * 0.6F;
        }
        if (swims) {
            // nadando: el cuerpo sigue la inclinacion, la cola y las aletas se mueven mas; fuera del agua se tumba de lado
            if (body != null && inWater && p("tentacle1") == null) body.xRot += headPitch * Mth.DEG_TO_RAD;
            if (tail != null) tail.yRot += Mth.sin(age * 0.45F) * 0.22F * (inWater ? 1.0F : 2.5F);
            if (tail2 != null) tail2.yRot += Mth.sin(age * 0.45F - 0.9F) * 0.3F * (inWater ? 1.0F : 2.5F);
            ModelPart fl = p("fin_l"), fr = p("fin_r");
            if (fl != null) fl.zRot += Mth.sin(age * 0.35F) * 0.3F;
            if (fr != null) fr.zRot -= Mth.sin(age * 0.35F) * 0.3F;
            ModelPart lure = p("lure");
            if (lure != null) lure.xRot += Mth.sin(age * 0.08F) * 0.15F;
            if (!inWater && body != null) body.zRot += 1.4F;
        }
        if (entity instanceof com.xpeak.snowsmc.boss.SnowBoss boss) bossPose(boss, age);
        // habitantes del cielo: la aureola flota, las alas se mueven al respirar y el Godlem levanta los brazos al dar un regalo
        ModelPart halo = p("halo");
        if (halo != null) {
            halo.y += Mth.sin(age * 0.1F) * 0.6F;
            halo.yRot += age * 0.02F;
        }
        if (entity instanceof com.xpeak.snowsmc.sky.Angelano) {
            if (wl != null && wr != null) {
                float f = Mth.sin(age * 0.12F) * 0.12F;
                wl.yRot += f;
                wr.yRot -= f;
            }
            ModelPart b = p("body");
            if (b != null) b.xRot += Mth.sin(age * 0.07F) * 0.02F;
        }
        if (entity instanceof com.xpeak.snowsmc.sky.IronGodlem g) {
            ModelPart al = p("arm_l"), ar = p("arm_r");
            int gift = g.giftTicks();
            if (gift > 0 && al != null && ar != null) {
                float k = Math.min(1.0F, gift / 10.0F);
                al.xRot = Mth.lerp(k, al.xRot, -2.8F);
                ar.xRot = Mth.lerp(k, ar.xRot, -2.8F);
                al.zRot += 0.3F * k;
                ar.zRot -= 0.3F * k;
            } else if (al != null && ar != null) {
                al.zRot += 0.05F + Mth.sin(age * 0.05F) * 0.03F;
                ar.zRot -= 0.05F + Mth.sin(age * 0.05F) * 0.03F;
            }
            ModelPart cape = p("cape");
            if (cape != null) cape.xRot += 0.08F + Mth.sin(age * 0.06F) * 0.05F + amt * 0.3F;
        }
        if (entity instanceof com.xpeak.snowsmc.aqua.CoralGolem g && g.attackTicks() > 0) {
            ModelPart al = p("arm_l"), ar = p("arm_r");
            float k = g.attackTicks() / 10.0F;
            if (al != null) al.xRot = -2.0F + 1.5F * (1.0F - k);
            if (ar != null) ar.xRot = -2.0F + 1.5F * (1.0F - k);
        }
        if (sitting) {
            this.root.y += 3.0F;
            for (String n : new String[]{"leg_bl", "leg_br", "leg_l", "leg_r"}) {
                ModelPart l = p(n);
                if (l != null) l.xRot = -1.2F;
            }
        }
    }

    /** Jefes: brazos arriba al lanzar un ataque, golpe al atacar cuerpo a cuerpo, brazos extra y respiracion. */
    private void bossPose(com.xpeak.snowsmc.boss.SnowBoss boss, float age) {
        float breathe = Mth.sin(age * 0.08F);
        ModelPart body = p("body");
        if (body != null) body.xRot += breathe * 0.03F;
        float atk = boss.getAttackAnim(age - (int) age);
        for (String side : new String[]{"l", "r"}) {
            float sign = side.equals("l") ? 1.0F : -1.0F;
            ModelPart arm = p("arm_" + side), arm2 = p("arm_" + side + "2");
            if (arm != null) {
                if (boss.isCasting()) {
                    arm.xRot = -2.6F + Mth.sin(age * 0.6F) * 0.15F;
                    arm.zRot += sign * 0.35F;
                } else if (atk > 0) {
                    arm.xRot = -1.9F + Mth.sin(atk * Mth.PI) * 1.8F;
                }
            }
            if (arm2 != null) {
                arm2.xRot += Mth.sin(age * 0.11F + (sign > 0 ? 0 : Mth.PI)) * 0.35F - (boss.isCasting() ? 1.2F : 0.0F);
                arm2.zRot += sign * (0.25F + Mth.sin(age * 0.07F) * 0.1F);
            }
        }
        ModelPart head = p("head");
        if (head != null && boss.isCasting()) head.xRot -= 0.3F;
    }

    private void swing(String name, float walk, float amt, float k, float phase) {
        ModelPart l = p(name);
        if (l != null) l.xRot += Mth.cos(walk + phase) * k * amt;
    }
}
