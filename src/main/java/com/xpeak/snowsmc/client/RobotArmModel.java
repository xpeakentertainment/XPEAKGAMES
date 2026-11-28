package com.xpeak.snowsmc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.robot.RobotArmType;
import com.xpeak.snowsmc.robot.RobotHelper;
import com.xpeak.snowsmc.robot.RobotPortalEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Brazo robot: manga metalica + la pieza de cada tipo. Coordenadas relativas al hombro, como el brazo del jugador.
 * La motosierra y el lanzacohetes usan robot_arms.png; los brazos nuevos, robot_arms_extra.png.
 */
public class RobotArmModel {
    public static final ModelLayerLocation RIGHT = new ModelLayerLocation(new ResourceLocation(SnowsMod.MODID, "robot_arm"), "right");
    public static final ModelLayerLocation LEFT = new ModelLayerLocation(new ResourceLocation(SnowsMod.MODID, "robot_arm"), "left");
    public static final ModelLayerLocation EXTRA_RIGHT = new ModelLayerLocation(new ResourceLocation(SnowsMod.MODID, "robot_arm_extra"), "right");
    public static final ModelLayerLocation EXTRA_LEFT = new ModelLayerLocation(new ResourceLocation(SnowsMod.MODID, "robot_arm_extra"), "left");
    public static final ResourceLocation TEXTURE = new ResourceLocation(SnowsMod.MODID, "textures/entity/robot_arms.png");
    public static final ResourceLocation EXTRA_TEXTURE = new ResourceLocation(SnowsMod.MODID, "textures/entity/robot_arms_extra.png");
    public static final ModelLayerLocation V2_RIGHT = new ModelLayerLocation(new ResourceLocation(SnowsMod.MODID, "robot_arm_v2"), "right");
    public static final ModelLayerLocation V2_LEFT = new ModelLayerLocation(new ResourceLocation(SnowsMod.MODID, "robot_arm_v2"), "left");
    public static final ResourceLocation V2_TEXTURE = new ResourceLocation(SnowsMod.MODID, "textures/entity/robot_arms_v2.png");
    private static final int FULL_BRIGHT = 0xF000F0;

    private final ModelPart sleeve, shoulder, motor, bar, chain, rocketBody, barrels;
    private final ModelPart harpoonTube, harpoonTip, harpoonSpool, flameBody, flameNozzle, flameTank, portalBody, portalProngs, portalCore,
            exoBody, exoBarrel, exoCoils, exoCore, illusionBody, illusionCrystal, catapultPalm, catapultFingers, gasBody, gasNozzle, gasTank;
    private final ModelPart teslaBody, teslaCoil, teslaProngs, teslaOrb, cryoBody, cryoNozzle, cryoTank, cryoFins, drillMotor, drillBit,
            gravRing, gravCore, gravClaws, shieldBody, shieldEmitter, shieldPanel;

    public RobotArmModel(ModelPart root, ModelPart extra, ModelPart v2) {
        sleeve = root.getChild("sleeve");
        shoulder = root.getChild("shoulder");
        motor = root.getChild("motor");
        bar = root.getChild("bar");
        chain = root.getChild("chain");
        rocketBody = root.getChild("rocket_body");
        barrels = root.getChild("barrels");
        harpoonTube = extra.getChild("harpoon_tube");
        harpoonTip = extra.getChild("harpoon_tip");
        harpoonSpool = extra.getChild("harpoon_spool");
        flameBody = extra.getChild("flame_body");
        flameNozzle = extra.getChild("flame_nozzle");
        flameTank = extra.getChild("flame_tank");
        portalBody = extra.getChild("portal_body");
        portalProngs = extra.getChild("portal_prongs");
        portalCore = extra.getChild("portal_core");
        exoBody = extra.getChild("exo_body");
        exoBarrel = extra.getChild("exo_barrel");
        exoCoils = extra.getChild("exo_coils");
        exoCore = extra.getChild("exo_core");
        illusionBody = extra.getChild("illusion_body");
        illusionCrystal = extra.getChild("illusion_crystal");
        catapultPalm = extra.getChild("catapult_palm");
        catapultFingers = extra.getChild("catapult_fingers");
        gasBody = extra.getChild("gas_body");
        gasNozzle = extra.getChild("gas_nozzle");
        gasTank = extra.getChild("gas_tank");
        teslaBody = v2.getChild("tesla_body");
        teslaCoil = v2.getChild("tesla_coil");
        teslaProngs = v2.getChild("tesla_prongs");
        teslaOrb = v2.getChild("tesla_orb");
        cryoBody = v2.getChild("cryo_body");
        cryoNozzle = v2.getChild("cryo_nozzle");
        cryoTank = v2.getChild("cryo_tank");
        cryoFins = v2.getChild("cryo_fins");
        drillMotor = v2.getChild("drill_motor");
        drillBit = v2.getChild("drill_bit");
        gravRing = v2.getChild("grav_ring");
        gravCore = v2.getChild("grav_core");
        gravClaws = v2.getChild("grav_claws");
        shieldBody = v2.getChild("shield_body");
        shieldEmitter = v2.getChild("shield_emitter");
        shieldPanel = v2.getChild("shield_panel");
    }

    /** Piezas de los brazos de la version 2 (Tesla, criogenico, taladro, gravitatorio, escudo). Textura robot_arms_v2.png. */
    public static LayerDefinition createV2(boolean right) {
        float cx = right ? -1.0F : 1.0F;
        float outer = right ? cx - 4.0F : cx + 3.0F;
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Tesla: cuerpo de cobre, bobina, dos puntas y una esfera de energia
        root.addOrReplaceChild("tesla_body", CubeListBuilder.create().texOffs(0, 0).addBox(cx - 2.5F, 7.0F, -2.5F, 5, 5, 5), PartPose.ZERO);
        root.addOrReplaceChild("tesla_coil", CubeListBuilder.create().texOffs(20, 0).addBox(cx - 2.0F, 12.0F, -2.0F, 4, 3, 4), PartPose.ZERO);
        root.addOrReplaceChild("tesla_prongs", CubeListBuilder.create()
                .texOffs(36, 0).addBox(cx - 2.0F, 15.0F, -0.5F, 1, 3, 1)
                .texOffs(36, 0).addBox(cx + 1.0F, 15.0F, -0.5F, 1, 3, 1), PartPose.ZERO);
        root.addOrReplaceChild("tesla_orb", CubeListBuilder.create().texOffs(40, 0).addBox(cx - 1.0F, 15.5F, -1.0F, 2, 2, 2), PartPose.ZERO);
        // Criogenico: cuerpo azul, boquilla ancha, deposito y aletas de refrigeracion
        root.addOrReplaceChild("cryo_body", CubeListBuilder.create().texOffs(0, 12).addBox(cx - 2.5F, 8.0F, -2.5F, 5, 5, 5), PartPose.ZERO);
        root.addOrReplaceChild("cryo_nozzle", CubeListBuilder.create().texOffs(20, 12).addBox(cx - 1.5F, 13.0F, -1.5F, 3, 3, 3), PartPose.ZERO);
        root.addOrReplaceChild("cryo_tank", CubeListBuilder.create().texOffs(32, 12).addBox(cx - 1.5F, 1.0F, 2.5F, 3, 7, 3), PartPose.ZERO);
        root.addOrReplaceChild("cryo_fins", CubeListBuilder.create().texOffs(44, 12).addBox(outer, 5.0F, -2.0F, 1, 6, 4), PartPose.ZERO);
        // Taladro: motor y broca conica (gira)
        root.addOrReplaceChild("drill_motor", CubeListBuilder.create().texOffs(0, 24).addBox(cx - 3.0F, 7.0F, -3.0F, 6, 5, 6), PartPose.ZERO);
        PartDefinition bit = root.addOrReplaceChild("drill_bit", CubeListBuilder.create(), PartPose.offset(cx, 12.0F, 0.0F));
        bit.addOrReplaceChild("cone", CubeListBuilder.create()
                .texOffs(24, 24).addBox(-2.0F, 0.0F, -2.0F, 4, 3, 4)
                .texOffs(40, 24).addBox(-1.5F, 3.0F, -1.5F, 3, 3, 3)
                .texOffs(52, 24).addBox(-1.0F, 6.0F, -1.0F, 2, 2, 2)
                .texOffs(52, 28).addBox(-0.5F, 8.0F, -0.5F, 1, 2, 1), PartPose.ZERO);
        // Gravitatorio: anillo, nucleo morado y garras
        root.addOrReplaceChild("grav_ring", CubeListBuilder.create().texOffs(0, 36).addBox(cx - 3.0F, 9.0F, -3.0F, 6, 2, 6), PartPose.ZERO);
        root.addOrReplaceChild("grav_core", CubeListBuilder.create().texOffs(24, 36).addBox(cx - 1.5F, 11.0F, -1.5F, 3, 3, 3), PartPose.ZERO);
        root.addOrReplaceChild("grav_claws", CubeListBuilder.create()
                .texOffs(36, 36).addBox(cx - 3.0F, 11.0F, -0.5F, 1, 5, 1)
                .texOffs(36, 36).addBox(cx + 2.0F, 11.0F, -0.5F, 1, 5, 1)
                .texOffs(36, 36).addBox(cx - 0.5F, 11.0F, -3.0F, 1, 5, 1)
                .texOffs(36, 36).addBox(cx - 0.5F, 11.0F, 2.0F, 1, 5, 1), PartPose.ZERO);
        // Escudo: cuerpo, emisor y panel de energia en el antebrazo
        root.addOrReplaceChild("shield_body", CubeListBuilder.create().texOffs(0, 46).addBox(cx - 2.5F, 7.0F, -2.5F, 5, 6, 5), PartPose.ZERO);
        root.addOrReplaceChild("shield_emitter", CubeListBuilder.create().texOffs(20, 46).addBox(cx - 1.5F, 13.0F, -1.5F, 3, 2, 3), PartPose.ZERO);
        root.addOrReplaceChild("shield_panel", CubeListBuilder.create().texOffs(32, 46).addBox(outer - (right ? 0.0F : 0.0F), 2.0F, -4.0F, 1, 10, 8), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition create(boolean right) {
        float cx = right ? -1.0F : 1.0F;
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("sleeve", CubeListBuilder.create().texOffs(0, 0).addBox(cx - 2.5F, -2.5F, -2.5F, 5, 13, 5), PartPose.ZERO);
        root.addOrReplaceChild("shoulder", CubeListBuilder.create().texOffs(20, 0).addBox(cx - 3.0F, -3.5F, -3.0F, 6, 4, 6), PartPose.ZERO);
        root.addOrReplaceChild("motor", CubeListBuilder.create().texOffs(0, 18).addBox(cx - 3.0F, 7.5F, -3.0F, 6, 5, 6), PartPose.ZERO);
        root.addOrReplaceChild("bar", CubeListBuilder.create().texOffs(24, 18).addBox(cx - 1.0F, 12.0F, -2.5F, 2, 12, 5), PartPose.ZERO);
        root.addOrReplaceChild("chain", CubeListBuilder.create().texOffs(0, 36).addBox(cx - 1.5F, 11.5F, -3.0F, 3, 13, 6), PartPose.ZERO);
        root.addOrReplaceChild("rocket_body", CubeListBuilder.create().texOffs(36, 36).addBox(cx - 3.5F, 3.0F, -3.5F, 7, 8, 7), PartPose.ZERO);
        root.addOrReplaceChild("barrels", CubeListBuilder.create()
                .texOffs(44, 0).addBox(cx - 2.5F, 11.0F, -2.5F, 2, 5, 2)
                .texOffs(52, 0).addBox(cx + 0.5F, 11.0F, -2.5F, 2, 5, 2)
                .texOffs(44, 8).addBox(cx - 1.0F, 11.0F, 0.5F, 2, 5, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Piezas de los brazos nuevos (arpon, lanzallamas, portales, exobrazo, ilusiones, catapulta). */
    public static LayerDefinition createExtra(boolean right) {
        float cx = right ? -1.0F : 1.0F;
        float outer = right ? cx - 4.5F : cx + 2.5F;
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("harpoon_tube", CubeListBuilder.create().texOffs(0, 0).addBox(cx - 1.5F, 9.0F, -1.5F, 3, 6, 3), PartPose.ZERO);
        root.addOrReplaceChild("harpoon_tip", CubeListBuilder.create()
                .texOffs(12, 0).addBox(cx - 0.5F, 15.0F, -0.5F, 1, 4, 1)
                .texOffs(16, 0).addBox(cx - 1.5F, 16.0F, -0.5F, 3, 1, 1), PartPose.ZERO);
        root.addOrReplaceChild("harpoon_spool", CubeListBuilder.create().texOffs(24, 0).addBox(outer, 4.0F, -2.0F, 2, 4, 4), PartPose.ZERO);
        root.addOrReplaceChild("flame_body", CubeListBuilder.create().texOffs(0, 10).addBox(cx - 2.5F, 8.0F, -2.5F, 5, 5, 5), PartPose.ZERO);
        root.addOrReplaceChild("flame_nozzle", CubeListBuilder.create().texOffs(20, 10).addBox(cx - 1.0F, 13.0F, -1.0F, 2, 4, 2), PartPose.ZERO);
        root.addOrReplaceChild("flame_tank", CubeListBuilder.create().texOffs(28, 10).addBox(cx - 1.5F, 1.0F, 2.5F, 3, 7, 3), PartPose.ZERO);
        root.addOrReplaceChild("portal_body", CubeListBuilder.create().texOffs(0, 20).addBox(cx - 3.0F, 7.0F, -3.0F, 6, 5, 6), PartPose.ZERO);
        root.addOrReplaceChild("portal_prongs", CubeListBuilder.create()
                .texOffs(24, 20).addBox(cx - 2.5F, 12.0F, -2.5F, 1, 4, 1)
                .texOffs(24, 20).addBox(cx + 1.5F, 12.0F, -2.5F, 1, 4, 1)
                .texOffs(24, 20).addBox(cx - 0.5F, 12.0F, 1.5F, 1, 4, 1), PartPose.ZERO);
        root.addOrReplaceChild("portal_core", CubeListBuilder.create().texOffs(28, 20).addBox(cx - 1.0F, 12.5F, -1.0F, 2, 2, 2), PartPose.ZERO);
        root.addOrReplaceChild("exo_body", CubeListBuilder.create().texOffs(0, 31).addBox(cx - 3.0F, 6.0F, -3.0F, 6, 7, 6), PartPose.ZERO);
        root.addOrReplaceChild("exo_barrel", CubeListBuilder.create().texOffs(24, 31).addBox(cx - 1.5F, 13.0F, -1.5F, 3, 5, 3), PartPose.ZERO);
        root.addOrReplaceChild("exo_coils", CubeListBuilder.create()
                .texOffs(36, 20).addBox(cx - 3.5F, 7.5F, -3.5F, 7, 1, 7)
                .texOffs(36, 20).addBox(cx - 3.5F, 10.5F, -3.5F, 7, 1, 7), PartPose.ZERO);
        root.addOrReplaceChild("exo_core", CubeListBuilder.create().texOffs(36, 31).addBox(cx - 1.0F, 17.6F, -1.0F, 2, 1, 2), PartPose.ZERO);
        root.addOrReplaceChild("illusion_body", CubeListBuilder.create().texOffs(0, 44).addBox(cx - 2.5F, 8.0F, -2.5F, 5, 5, 5), PartPose.ZERO);
        PartDefinition crystal = root.addOrReplaceChild("illusion_crystal", CubeListBuilder.create(),
                PartPose.offsetAndRotation(cx, 13.0F, 0.0F, 0.0F, (float) Math.PI / 4.0F, 0.0F));
        crystal.addOrReplaceChild("gem", CubeListBuilder.create().texOffs(20, 44).addBox(-1.0F, 0.0F, -1.0F, 2, 4, 2), PartPose.ZERO);
        root.addOrReplaceChild("catapult_palm", CubeListBuilder.create().texOffs(28, 44).addBox(cx - 3.0F, 10.5F, -3.0F, 6, 2, 6), PartPose.ZERO);
        root.addOrReplaceChild("catapult_fingers", CubeListBuilder.create()
                .texOffs(52, 44).addBox(cx - 3.0F, 12.5F, -3.0F, 1, 4, 1)
                .texOffs(52, 44).addBox(cx + 2.0F, 12.5F, -3.0F, 1, 4, 1)
                .texOffs(52, 44).addBox(cx - 3.0F, 12.5F, 2.0F, 1, 4, 1)
                .texOffs(52, 44).addBox(cx + 2.0F, 12.5F, 2.0F, 1, 4, 1), PartPose.ZERO);
        root.addOrReplaceChild("gas_body", CubeListBuilder.create().texOffs(44, 31).addBox(cx - 2.5F, 8.0F, -2.5F, 5, 5, 5), PartPose.ZERO);
        root.addOrReplaceChild("gas_nozzle", CubeListBuilder.create().texOffs(56, 44).addBox(cx - 1.0F, 13.0F, -1.0F, 2, 4, 2), PartPose.ZERO);
        root.addOrReplaceChild("gas_tank", CubeListBuilder.create().texOffs(0, 54).addBox(cx - 1.5F, 1.0F, 2.5F, 3, 7, 3), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Dibuja el brazo. {@code active}: el brazo esta funcionando (motosierra girando, disparando, rayo...). */
    public void render(PoseStack pose, MultiBufferSource buffers, int light, RobotArmType type, boolean active, float time, ItemStack arm) {
        int ov = OverlayTexture.NO_OVERLAY;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        sleeve.render(pose, vc, light, ov);
        shoulder.render(pose, vc, light, ov);
        if (type == RobotArmType.CHAINSAW) {
            motor.render(pose, vc, light, ov);
            pose.pushPose();
            if (active) {
                // La motosierra se acerca hacia delante y la cadena vibra
                pose.translate(0.0D, 2.5D / 16.0D, 0.0D);
                float jitter = ((int) (time * 3.0F) % 2 == 0) ? 0.35F : -0.35F;
                pose.translate(jitter / 16.0F * 0.4F, jitter / 16.0F, 0.0D);
            }
            bar.render(pose, vc, light, ov);
            chain.render(pose, vc, light, ov);
            pose.popPose();
            return;
        }
        if (type == RobotArmType.ROCKET) {
            rocketBody.render(pose, vc, light, ov);
            pose.pushPose();
            if (active) pose.translate(0.0D, -1.0D / 16.0D, 0.0D); // retroceso
            barrels.render(pose, vc, light, ov);
            pose.popPose();
            return;
        }
        // Brazos nuevos: otra textura (se pide el buffer despues de terminar con el anterior)
        VertexConsumer ex = buffers.getBuffer(RenderType.entityCutoutNoCull(EXTRA_TEXTURE));
        switch (type) {
            case HARPOON -> {
                harpoonSpool.render(pose, ex, light, ov);
                harpoonTube.render(pose, ex, light, ov);
                if (!active) harpoonTip.render(pose, ex, light, ov); // la punta va volando
            }
            case FLAMETHROWER -> {
                flameTank.render(pose, ex, light, ov);
                flameBody.render(pose, ex, light, ov);
                pose.pushPose();
                if (active) pose.translate(((int) (time * 4.0F) % 2 == 0 ? 0.2F : -0.2F) / 16.0F, 0.0D, 0.0D);
                flameNozzle.render(pose, ex, active ? FULL_BRIGHT : light, ov);
                pose.popPose();
            }
            case PORTAL -> {
                portalBody.render(pose, ex, light, ov);
                portalProngs.render(pose, ex, light, ov);
                int c = RobotPortalEntity.rgb(RobotHelper.nextPortalColor(arm));
                float pulse = 0.75F + 0.25F * (float) Math.sin(time * 0.3F);
                portalCore.render(pose, ex, FULL_BRIGHT, ov, ((c >> 16) & 255) / 255.0F * pulse, ((c >> 8) & 255) / 255.0F * pulse, (c & 255) / 255.0F * pulse, 1.0F);
            }
            case EXO -> {
                exoBody.render(pose, ex, light, ov);
                pose.pushPose();
                if (active) pose.translate(0.0D, ((int) (time * 5.0F) % 2 == 0 ? 0.25F : 0.0F) / 16.0F, 0.0D);
                exoCoils.render(pose, ex, active ? FULL_BRIGHT : light, ov);
                pose.popPose();
                exoBarrel.render(pose, ex, light, ov);
                exoCore.render(pose, ex, FULL_BRIGHT, ov);
            }
            case ILLUSION -> {
                illusionBody.render(pose, ex, light, ov);
                pose.pushPose();
                illusionCrystal.yRot = (float) Math.PI / 4.0F + time * (active ? 0.4F : 0.05F);
                illusionCrystal.render(pose, ex, FULL_BRIGHT, ov);
                pose.popPose();
            }
            case CATAPULT -> {
                catapultPalm.render(pose, ex, light, ov);
                catapultFingers.render(pose, ex, light, ov);
            }
            case TOXIC -> {
                gasTank.render(pose, ex, light, ov);
                gasBody.render(pose, ex, light, ov);
                pose.pushPose();
                if (active) pose.translate(((int) (time * 4.0F) % 2 == 0 ? 0.2F : -0.2F) / 16.0F, 0.0D, 0.0D);
                gasNozzle.render(pose, ex, active ? FULL_BRIGHT : light, ov);
                pose.popPose();
            }
            default -> renderV2(pose, buffers, light, type, active, time);
        }
    }

    private void renderV2(PoseStack pose, MultiBufferSource buffers, int light, RobotArmType type, boolean active, float time) {
        int ov = OverlayTexture.NO_OVERLAY;
        VertexConsumer v = buffers.getBuffer(RenderType.entityCutoutNoCull(V2_TEXTURE));
        switch (type) {
            case TESLA -> {
                teslaBody.render(pose, v, light, ov);
                teslaCoil.render(pose, v, active ? FULL_BRIGHT : light, ov);
                teslaProngs.render(pose, v, light, ov);
                float pulse = active ? 1.0F : 0.7F + 0.3F * (float) Math.sin(time * 0.4F);
                teslaOrb.render(pose, v, FULL_BRIGHT, ov, 0.6F * pulse + 0.4F, 0.85F * pulse + 0.15F, 1.0F, 1.0F);
            }
            case CRYO -> {
                cryoTank.render(pose, v, light, ov);
                cryoFins.render(pose, v, light, ov);
                cryoBody.render(pose, v, light, ov);
                pose.pushPose();
                if (active) pose.translate(((int) (time * 4.0F) % 2 == 0 ? 0.15F : -0.15F) / 16.0F, 0.0D, 0.0D);
                cryoNozzle.render(pose, v, active ? FULL_BRIGHT : light, ov);
                pose.popPose();
            }
            case DRILL -> {
                drillMotor.render(pose, v, light, ov);
                pose.pushPose();
                if (active) pose.translate(0.0D, 1.5D / 16.0D, 0.0D);
                drillBit.yRot = time * (active ? 1.6F : 0.0F);
                drillBit.render(pose, v, light, ov);
                pose.popPose();
            }
            case GRAVITY -> {
                gravRing.render(pose, v, light, ov);
                gravClaws.render(pose, v, light, ov);
                float pulse = 0.75F + 0.25F * (float) Math.sin(time * (active ? 0.8F : 0.2F));
                gravCore.render(pose, v, FULL_BRIGHT, ov, 0.75F * pulse, 0.35F * pulse, 1.0F * pulse, 1.0F);
            }
            case SHIELD -> {
                shieldBody.render(pose, v, light, ov);
                shieldEmitter.render(pose, v, active ? FULL_BRIGHT : light, ov);
                shieldPanel.render(pose, v, active ? FULL_BRIGHT : light, ov);
            }
            default -> {
            }
        }
    }
}
