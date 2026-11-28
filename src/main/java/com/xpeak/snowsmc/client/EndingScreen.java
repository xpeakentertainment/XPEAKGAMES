package com.xpeak.snowsmc.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** El final de Snow's MC+: texto que sube despacio sobre fondo negro (Esc para saltarlo). */
public class EndingScreen extends Screen {
    public static final int LINES = 34;
    private final List<FormattedCharSequence> lines = new ArrayList<>();
    private final List<Integer> colors = new ArrayList<>();
    private float scroll;
    /** Cuantas veces se ha abierto (para las pruebas). */
    public static int opened;

    public EndingScreen() {
        super(Component.translatable("snowsmc.ending.title"));
    }

    public static void open() {
        opened++;
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new EndingScreen());
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.7F, 0.8F));
    }

    @Override
    protected void init() {
        lines.clear();
        colors.clear();
        int w = Math.min(320, this.width - 40);
        for (int i = 0; i < LINES; i++) {
            String key = "snowsmc.ending.line." + i;
            Component c = Component.translatable(key);
            int color = c.getString().startsWith("—") || c.getString().startsWith("*") ? 0xC080FF : (i == 0 ? 0xFFD040 : 0xFFFFFF);
            List<FormattedCharSequence> split = this.font.split(c, w);
            if (split.isEmpty()) split = List.of(FormattedCharSequence.EMPTY);
            for (FormattedCharSequence s : split) {
                lines.add(s);
                colors.add(color);
            }
        }
    }

    @Override
    public void tick() {
        scroll += 0.55F;
        if (scroll > lines.size() * 12 + this.height + 40) onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, this.width, this.height, 0xFF050208);
        float y = this.height - (scroll + partial * 0.55F);
        for (int i = 0; i < lines.size(); i++) {
            int yy = (int) (y + i * 12);
            if (yy < -12 || yy > this.height) continue;
            g.drawCenteredString(this.font, lines.get(i), this.width / 2, yy, colors.get(i));
        }
        g.drawString(this.font, Component.translatable("snowsmc.ending.skip"), 6, this.height - 12, 0x806090);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
