package com.xpeak.snowsmc.client;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.robot.RobotArmType;
import com.xpeak.snowsmc.robot.RobotArmsV6;
import com.xpeak.snowsmc.robot.RobotHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Cliente de los brazos v6: el tamano de las criaturas (maximizador / minimizador) y la mira del francotirador. */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID, value = Dist.CLIENT)
public final class V6Client {
    private static int holdL, holdR;

    public static void scale(int id, float s) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(id);
        if (e != null) RobotArmsV6.setScale(e, s);
    }

    @SubscribeEvent
    public static void onRenderPre(RenderLivingEvent.Pre<?, ?> event) {
        float s = RobotArmsV6.scale(event.getEntity());
        if (s == 1.0F) return;
        event.getPoseStack().pushPose();
        event.getPoseStack().scale(s, s, s);
    }

    @SubscribeEvent
    public static void onRenderPost(RenderLivingEvent.Post<?, ?> event) {
        if (RobotArmsV6.scale(event.getEntity()) != 1.0F) event.getPoseStack().popPose();
    }

    private static boolean sniper(HumanoidArm side) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        ItemStack torso = RobotHelper.getTorso(mc.player);
        return !torso.isEmpty() && RobotHelper.armType(RobotHelper.getArm(torso, side)) == RobotArmType.SNIPER;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        boolean free = mc.player != null && mc.screen == null;
        holdL = free && sniper(HumanoidArm.LEFT) && mc.options.keyAttack.isDown() ? holdL + 1 : 0;
        holdR = free && sniper(HumanoidArm.RIGHT) && mc.options.keyUse.isDown() ? holdR + 1 : 0;
    }

    /** Apuntando con el francotirador (manteniendo el clic). */
    public static boolean aiming() {
        return holdL >= 7 || holdR >= 7;
    }

    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent event) {
        if (aiming()) event.setNewFovModifier(event.getFovModifier() * 0.2F);
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!aiming() || !mc.options.getCameraType().isFirstPerson()) return;
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        int r = (int) (Math.min(w, h) * 0.42F), cx = w / 2, cy = h / 2;
        int black = 0xFF000000;
        // todo negro menos un circulo en el centro (por franjas)
        for (int y = 0; y < h; y++) {
            int dy = y - cy;
            if (Math.abs(dy) >= r) {
                g.fill(0, y, w, y + 1, black);
                continue;
            }
            int dx = (int) Math.sqrt((double) r * r - (double) dy * dy);
            g.fill(0, y, cx - dx, y + 1, black);
            g.fill(cx + dx, y, w, y + 1, black);
        }
        // reticula
        g.fill(cx - r, cy, cx - 4, cy + 1, black);
        g.fill(cx + 4, cy, cx + r, cy + 1, black);
        g.fill(cx, cy - r, cx + 1, cy - 4, black);
        g.fill(cx, cy + 4, cx + 1, cy + r, black);
        g.fill(cx, cy, cx + 1, cy + 1, 0xFFFF3030);
        for (int k = 1; k <= 4; k++) {
            g.fill(cx - 2, cy + k * r / 6, cx + 3, cy + k * r / 6 + 1, black);
            g.fill(cx + k * r / 6, cy - 2, cx + k * r / 6 + 1, cy + 3, black);
            g.fill(cx - k * r / 6, cy - 2, cx - k * r / 6 + 1, cy + 3, black);
        }
    }

    private V6Client() {}
}
