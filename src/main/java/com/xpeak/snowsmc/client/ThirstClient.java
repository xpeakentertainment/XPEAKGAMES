package com.xpeak.snowsmc.client;

import com.xpeak.snowsmc.SnowsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/** La barra de sed (gotas de agua) encima de la del hambre. */
public final class ThirstClient {
    public static final ResourceLocation ICONS = new ResourceLocation(SnowsMod.MODID, "textures/gui/thirst_icons.png");
    public static int thirst = 20;
    public static float quench = 5.0F;
    public static int drawn;
    private static final RandomSource RANDOM = RandomSource.create();
    private static int lastThirst = 20, flash;

    public static void set(int t, float q) {
        if (t > thirst) flash = 10;
        thirst = t;
        quench = q;
    }

    public static void render(ForgeGui gui, GuiGraphics g, float partial, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || !gui.shouldDrawSurvivalElements() || mc.player == null) return;
        if (mc.player.getVehicle() instanceof LivingEntity) return; // como el hambre: la tapa la vida de la montura
        gui.setupOverlayRenderState(true, false);
        int right = width / 2 + 91;
        int top = height - gui.rightHeight;
        gui.rightHeight += 10;
        int ticks = gui.getGuiTicks();
        RANDOM.setSeed(ticks * 312871L);
        if (flash > 0 && lastThirst != ticks) {
            flash--;
            lastThirst = ticks;
        }
        for (int i = 0; i < 10; i++) {
            int x = right - i * 8 - 9;
            int y = top;
            if (thirst <= 4 && ticks % (thirst * 3 + 1) == 0) y += RANDOM.nextInt(3) - 1; // tiembla con mucha sed
            g.blit(ICONS, x, y, flash > 0 && flash % 4 < 2 ? 36 : 0, 0, 9, 9, 64, 16);
            int v = i * 2 + 1;
            boolean fresh = quench > i * 2;
            if (v < thirst) g.blit(ICONS, x, y, fresh ? 27 : 9, 0, 9, 9, 64, 16);
            else if (v == thirst) g.blit(ICONS, x, y, 18, 0, 9, 9, 64, 16);
        }
        drawn++;
    }

    private ThirstClient() {}
}
