package com.xpeak.snowsmc.client;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.temperature.BodyTemp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/** Barra de temperatura corporal (encima de la armadura) y el tinte de la pantalla con mucho calor. */
public final class TempClient {
    public static final ResourceLocation ICONS = new ResourceLocation(SnowsMod.MODID, "textures/gui/temperature.png");
    public static float body, target, shown;
    public static int drawn;

    public static void set(float b, float t) {
        body = b;
        target = t;
    }

    /** Color de la barra para una temperatura (azul helado - verde a gusto - rojo abrasador). */
    public static int color(float t) {
        float f = Mth.clamp((t - BodyTemp.MIN) / (BodyTemp.MAX - BodyTemp.MIN), 0.0F, 1.0F);
        int[][] stops = {{0x2a, 0x6c, 0xff}, {0x6c, 0xd0, 0xff}, {0x5a, 0xdc, 0x5a}, {0xff, 0xb0, 0x30}, {0xff, 0x3a, 0x2a}};
        float x = f * (stops.length - 1);
        int i = Math.min(stops.length - 2, (int) x);
        float k = x - i;
        int r = (int) Mth.lerp(k, stops[i][0], stops[i + 1][0]);
        int g = (int) Mth.lerp(k, stops[i][1], stops[i + 1][1]);
        int b = (int) Mth.lerp(k, stops[i][2], stops[i + 1][2]);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    public static void render(ForgeGui gui, GuiGraphics g, float partial, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || !gui.shouldDrawSurvivalElements() || mc.player == null) return;
        gui.setupOverlayRenderState(true, false);
        shown = Mth.lerp(0.15F, shown, body);
        int left = width / 2 - 91;
        int top = height - gui.leftHeight;
        gui.leftHeight += 10;
        int ticks = gui.getGuiTicks();
        boolean cold = shown <= BodyTemp.COLD, hot = shown >= BodyTemp.HOT;
        // iconos: copo de nieve a la izquierda, sol a la derecha (parpadean si hace mucho frio o calor)
        int jx = cold && ticks % 6 < 3 ? 1 : 0;
        g.blit(ICONS, left + jx, top, cold && shown <= BodyTemp.FREEZING + 2 && ticks % 10 < 5 ? 18 : 0, 0, 9, 9, 64, 16);
        g.blit(ICONS, left + 72, top, hot && shown >= BodyTemp.BURNING - 2 && ticks % 10 < 5 ? 27 : 9, 0, 9, 9, 64, 16);
        // barra
        int bx = left + 11, bw = 59, by = top + 2;
        g.fill(bx - 1, by - 1, bx + bw + 1, by + 6, 0xFF101418);
        for (int i = 0; i < bw; i++) {
            float t = BodyTemp.MIN + (BodyTemp.MAX - BodyTemp.MIN) * i / (bw - 1.0F);
            int c = color(t);
            if (Math.abs(t) > 2.5F) c = (c & 0x00FFFFFF) | 0x90000000; // fuera de la zona a gusto, mas apagada
            g.fill(bx + i, by, bx + i + 1, by + 5, c);
        }
        // hacia donde va (marca pequena) y donde esta el cuerpo (marca grande)
        int tx = bx + Math.round((Mth.clamp(target, BodyTemp.MIN, BodyTemp.MAX) - BodyTemp.MIN) / (BodyTemp.MAX - BodyTemp.MIN) * (bw - 1));
        g.fill(tx, by + 1, tx + 1, by + 4, 0xAAFFFFFF);
        int mx = bx + Math.round((Mth.clamp(shown, BodyTemp.MIN, BodyTemp.MAX) - BodyTemp.MIN) / (BodyTemp.MAX - BodyTemp.MIN) * (bw - 1));
        g.fill(mx - 1, by - 2, mx + 2, by + 7, 0xFF000000);
        g.fill(mx, by - 1, mx + 1, by + 6, 0xFFFFFFFF);
        // flecha: subiendo o bajando
        if (Math.abs(target - shown) > 1.5F) g.blit(ICONS, mx - 2, by - 7, target > shown ? 36 : 41, 0, 5, 4, 64, 16);
        drawn++;
    }

    /** Con mucho calor la pantalla se tine de naranja (el frio ya lo pinta la escarcha de la nieve polvo). */
    public static void renderTint(ForgeGui gui, GuiGraphics g, float partial, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isCreative() || mc.player.isSpectator()) return;
        if (shown < BodyTemp.HOT + 2.0F) return;
        float f = Mth.clamp((shown - BodyTemp.HOT - 2.0F) / 9.0F, 0.0F, 1.0F);
        float pulse = 0.85F + 0.15F * Mth.sin((mc.player.tickCount + partial) * 0.12F);
        int a = (int) (110 * f * pulse);
        int edge = (a << 24) | 0xFF6A10;
        int clear = 0x00FF6A10;
        int band = height / 4;
        g.fillGradient(0, 0, width, band, edge, clear);
        g.fillGradient(0, height - band, width, height, clear, edge);
        g.fill(0, 0, width, height, ((int) (a * 0.25F) << 24) | 0xFF8A20);
    }

    private TempClient() {}
}
