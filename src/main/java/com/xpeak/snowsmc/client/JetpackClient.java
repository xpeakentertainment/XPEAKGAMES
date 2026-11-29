package com.xpeak.snowsmc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.jetpack.Jetpack;
import com.xpeak.snowsmc.jetpack.JetpackContent;
import com.xpeak.snowsmc.network.V4Network;
import com.xpeak.snowsmc.robot.RobotHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Jetpack en el cliente: empuja mientras mantienes el salto en el aire, la barra de combustible y el modelo en la espalda. */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID, value = Dist.CLIENT)
public final class JetpackClient {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(SnowsMod.MODID, "jetpack"), "main");
    public static final ResourceLocation TEXTURE = new ResourceLocation(SnowsMod.MODID, "textures/entity/jetpack.png");
    public static ModelPart model;
    public static boolean thrusting;
    public static int thrustTicks, rendered;
    /** Para la prueba del cliente: mantener el "salto" sin teclado. */
    public static volatile boolean testHold;

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("pack", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, 1.0F, 3.0F, 7, 8, 1)
                .texOffs(0, 10).addBox(-4.5F, 0.0F, 4.0F, 4, 10, 3)
                .texOffs(14, 10).addBox(0.5F, 0.0F, 4.0F, 4, 10, 3)
                .texOffs(0, 24).addBox(-3.5F, 10.0F, 4.5F, 2, 2, 2)
                .texOffs(8, 24).addBox(1.5F, 10.0F, 4.5F, 2, 2, 2)
                .texOffs(16, 0).addBox(-4.0F, -1.0F, 4.5F, 3, 1, 2)
                .texOffs(16, 4).addBox(1.0F, -1.0F, 4.5F, 3, 1, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 32);
    }

    /** Puede volar ahora mismo (lleva jetpack con combustible y esta en el aire con el salto pulsado). */
    public static boolean canThrust(LocalPlayer p) {
        ItemStack torso = RobotHelper.getTorso(p);
        if (!Jetpack.hasJetpack(torso) || Jetpack.fuel(torso) <= 0 || RobotHelper.isBroken(torso)) return false;
        boolean jump = p.input != null && p.input.jumping || testHold;
        return jump && !p.onGround() && !p.getAbilities().flying && !p.isPassenger() && !p.isInWater() && !p.isFallFlying() && !p.isSpectator();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.isPaused()) {
            thrusting = false;
            return;
        }
        boolean want = canThrust(p);
        if (want) {
            Vec3 v = p.getDeltaMovement();
            double up = Math.min(v.y + Jetpack.THRUST, Jetpack.MAX_UP);
            double hx = v.x, hz = v.z;
            if (p.zza > 0.0F) {
                Vec3 look = Vec3.directionFromRotation(0.0F, p.getYRot());
                hx += look.x * 0.025;
                hz += look.z * 0.025;
                double sp = Math.sqrt(hx * hx + hz * hz);
                if (sp > 0.75) {
                    hx *= 0.75 / sp;
                    hz *= 0.75 / sp;
                }
            }
            p.setDeltaMovement(hx, up, hz);
            p.resetFallDistance();
            thrustTicks++;
        }
        if (want != thrusting || want && p.tickCount % 10 == 0) V4Network.sendThrust(want);
        thrusting = want;
    }

    /** Barra de combustible a la izquierda de la barra rapida. */
    public static void renderHud(ForgeGui gui, GuiGraphics g, float partial, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui || p.isSpectator()) return;
        ItemStack torso = RobotHelper.getTorso(p);
        if (!Jetpack.hasJetpack(torso)) return;
        float f = Jetpack.fuel(torso) / (float) Jetpack.MAX_FUEL;
        int x = width / 2 - 91 - 13, y = height - 23;
        g.fill(x, y, x + 9, y + 22, 0xB0101418);
        g.fill(x, y, x + 9, y + 1, 0xFF8A8A8A);
        g.fill(x, y + 21, x + 9, y + 22, 0xFF8A8A8A);
        int fh = Math.round(19 * f);
        boolean low = f < 0.15F;
        int col = low ? (p.tickCount % 10 < 5 ? 0xFFFF3030 : 0xFF801010) : thrusting && p.tickCount % 4 < 2 ? 0xFFFFE060 : 0xFFFF9A20;
        if (fh > 0) g.fill(x + 2, y + 20 - fh, x + 7, y + 20, col);
        g.pose().pushPose();
        g.pose().translate(x - 3.5F, y - 15.0F, 0.0F);
        g.pose().scale(0.95F, 0.95F, 1.0F);
        g.renderItem(new ItemStack(JetpackContent.JETPACK.get()), 0, 0);
        g.pose().popPose();
    }

    /** Pinta el jetpack en la espalda del torso robot. */
    public static void renderOnBack(PoseStack pose, MultiBufferSource buffers, int light, PlayerModel<?> parent) {
        if (model == null) return;
        pose.pushPose();
        parent.body.translateAndRotate(pose);
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        rendered++;
    }

    private JetpackClient() {}
}
