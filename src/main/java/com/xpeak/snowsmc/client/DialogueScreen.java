package com.xpeak.snowsmc.client;

import com.xpeak.snowsmc.network.V4Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Ventana de dialogo con un NPC: su nombre, su retrato, el texto apareciendo letra a letra y las respuestas para elegir.
 * Al elegir "Comerciar" dice su frase y despues se abren sus tratos; con "Nada, gracias" se despide.
 */
public class DialogueScreen extends Screen {
    private record Option(Component label, int choice, String reply) {}

    public static DialogueScreen current;
    public static String lastText = "", lastNpc = "";
    public static int openedCount;

    private final int entityId;
    private final String npc;
    private final int flags, quest, stage, questCount;
    private final ItemStack questItem;
    private String text;
    private float shown;
    private final List<Option> options = new ArrayList<>();
    private final List<Button> buttons = new ArrayList<>();
    /** Despues de elegir: la frase de respuesta y lo que se hace al terminar (-1 = cerrar). */
    private int pendingChoice = -1, closeTimer = -1;
    private boolean replying;

    public DialogueScreen(int entityId, String npc, int variant, int flags, String questItem, int questCount, int quest, int stage) {
        super(Component.literal(""));
        this.entityId = entityId;
        this.npc = npc;
        this.flags = flags;
        this.quest = quest;
        this.stage = stage;
        this.questCount = questCount;
        Item it = questItem.isEmpty() ? null : ForgeRegistries.ITEMS.getValue(new ResourceLocation(questItem));
        this.questItem = it == null ? ItemStack.EMPTY : new ItemStack(it, Math.max(1, questCount));
        buildText(variant);
    }

    public static void open(int entityId, String npc, int variant, int flags, String questItem, int questCount, int quest, int stage) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        current = new DialogueScreen(entityId, npc, variant, flags, questItem, questCount, quest, stage);
        lastNpc = npc;
        openedCount++;
        mc.setScreen(current);
    }

    private static String tr(String key, String fallback, Object... args) {
        return I18n.exists(key) ? I18n.get(key, args) : I18n.get(fallback, args);
    }

    private String key(String part) {
        return "snowsmc.dialogue." + npc + "." + part;
    }

    private String generic(String part) {
        return npc.startsWith("villager.") ? "snowsmc.dialogue.villager.generic." + part : "snowsmc.dialogue.villager.generic." + part;
    }

    private void buildText(int variant) {
        boolean canTrade = (flags & 1) != 0;
        if (npc.equals("godlem")) {
            String q = I18n.get("snowsmc.dialogue.godlem.quest." + quest);
            switch (stage) {
                case 1 -> {
                    text = I18n.get("snowsmc.dialogue.godlem.thanks." + Math.floorMod(quest - 1, 10)) + "  " + q;
                    options.add(new Option(Component.translatable("snowsmc.dialogue.option.thanks"), -1, ""));
                }
                case 2 -> {
                    text = I18n.get("snowsmc.dialogue.godlem.missing") + "  " + q;
                    options.add(new Option(Component.translatable("snowsmc.dialogue.option.ok"), -1, ""));
                }
                default -> {
                    text = I18n.get("snowsmc.dialogue.godlem.greet." + ((flags & 4) != 0 ? 0 : 1)) + "  " + q;
                    if ((flags & 2) != 0) {
                        options.add(new Option(Component.translatable("snowsmc.dialogue.option.deliver"), 2, ""));
                        options.add(new Option(Component.translatable("snowsmc.dialogue.option.later_short"), -1, I18n.get("snowsmc.dialogue.godlem.later")));
                    } else {
                        options.add(new Option(Component.translatable("snowsmc.dialogue.option.later"), -1, I18n.get("snowsmc.dialogue.godlem.later")));
                        options.add(new Option(Component.translatable("snowsmc.dialogue.option.bye"), -1, I18n.get("snowsmc.dialogue.godlem.bye")));
                    }
                }
            }
            return;
        }
        text = tr(key("greet." + variant), key("greet.0"));
        if (!I18n.exists(key("greet." + variant)) && !I18n.exists(key("greet.0"))) text = I18n.get(generic("greet." + variant % 3));
        if (canTrade) {
            options.add(new Option(Component.translatable("snowsmc.dialogue.option.trade"), 0, tr(key("trade"), generic("trade"))));
            options.add(new Option(Component.translatable("snowsmc.dialogue.option.bye"), -1, tr(key("bye"), generic("bye"))));
        } else options.add(new Option(Component.translatable("snowsmc.dialogue.option.leave"), -1, tr(key("bye"), generic("bye"))));
        lastText = text;
    }

    // medidas de la caja (las mismas en init y en render para que los botones no pisen el retrato)
    private static final int BOX_MARGIN = 20, PAD = 8, PORTRAIT_W = 66, TEXT_GAP = 12, BTN_H = 20, BTN_GAP = 6, ROW_H = 24;
    private int buttonRows = 1;

    /** Borde izquierdo de la zona de texto (a la derecha del retrato). */
    private int textLeft() {
        return BOX_MARGIN + PAD + PORTRAIT_W + TEXT_GAP;
    }

    private int textRight() {
        return width - BOX_MARGIN - TEXT_GAP;
    }

    /** Ultima posicion de botones calculada (la usa la prueba para comprobar que no pisan el retrato). */
    public static int lastButtonsLeft = -1, lastPortraitRight = -1;

    @Override
    protected void init() {
        buttons.clear();
        int n = Math.max(1, options.size());
        int areaL = textLeft(), areaR = textRight(), avail = Math.max(40, areaR - areaL);
        // ancho comun: el que necesite la etiqueta mas larga, sin pasar de 150 ni del hueco disponible
        int need = 0;
        for (Option o : options) need = Math.max(need, font.width(o.label) + 16);
        int bw = Math.max(need, Math.min(150, (avail - BTN_GAP * (n - 1)) / n));
        bw = Math.min(bw, avail);
        int perRow = Math.max(1, Math.min(n, (avail + BTN_GAP) / (bw + BTN_GAP)));
        buttonRows = (n + perRow - 1) / perRow;
        int bottom = height - 12;
        int minX = Integer.MAX_VALUE;
        for (int i = 0; i < options.size(); i++) {
            int row = i / perRow, inRow = Math.min(perRow, options.size() - row * perRow), col = i % perRow;
            int rowW = inRow * (bw + BTN_GAP) - BTN_GAP;
            int x = areaR - rowW + col * (bw + BTN_GAP);
            int y = bottom - PAD - BTN_H - (buttonRows - 1 - row) * ROW_H;
            Option o = options.get(i);
            Button b = Button.builder(o.label, btn -> pick(o)).bounds(x, y, bw, BTN_H).build();
            b.visible = shown >= text.length() && !replying;
            buttons.add(addRenderableWidget(b));
            minX = Math.min(minX, x);
        }
        lastButtonsLeft = minX;
        lastPortraitRight = BOX_MARGIN + PAD + PORTRAIT_W;
    }

    /** Elige la respuesta numero i (tambien la usa la prueba del cliente). */
    public void testPick(int i) {
        if (i >= 0 && i < options.size()) {
            shown = text.length();
            pick(options.get(i));
        }
    }

    public int optionCount() {
        return options.size();
    }

    public String text() {
        return text;
    }

    private void pick(Option o) {
        if (replying) return;
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        replying = true;
        for (Button b : buttons) b.visible = false;
        if (o.choice == 2) {
            // entregar el encargo: el servidor contesta con otro dialogo (si no contesta, se cierra)
            V4Network.sendChoice(entityId, 2);
            text = "...";
            shown = 3;
            closeTimer = 60;
            return;
        }
        if (o.reply.isEmpty()) {
            onClose();
            return;
        }
        pendingChoice = o.choice;
        text = o.reply;
        lastText = text;
        shown = 0;
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        Entity e = mc.level == null ? null : mc.level.getEntity(entityId);
        if (e == null || !e.isAlive() || mc.player == null || mc.player.distanceToSqr(e) > 144.0) {
            onClose();
            return;
        }
        float before = shown;
        shown = Math.min(text.length(), shown + 1.6F);
        if ((int) shown != (int) before && (int) shown % 3 == 0 && shown < text.length())
            mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT.value(), 1.6F, 0.12F));
        boolean typed = shown >= text.length();
        for (Button b : buttons) b.visible = typed && !replying;
        if (replying && typed && closeTimer < 0) closeTimer = 24;
        if (closeTimer > 0 && --closeTimer == 0) {
            if (pendingChoice == 0) {
                // dice su frase y ahora si: se abren sus tratos (la ventana de tratos sustituye a esta)
                pendingChoice = -1;
                V4Network.sendChoice(entityId, 0);
                closeTimer = 40;
            } else {
                if (pendingChoice == 1) V4Network.sendChoice(entityId, 1);
                pendingChoice = -1;
                onClose();
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        // clic en la caja: termina de escribir el texto (o pasa la respuesta)
        if (shown < text.length()) shown = text.length();
        else if (replying && closeTimer > 1) closeTimer = 1;
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        super.onClose();
        if (current == this) current = null;
    }

    private List<String> wrap(String s, int w) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            String t = line.length() == 0 ? word : line + " " + word;
            if (font.width(t) > w && line.length() > 0) {
                out.add(line.toString());
                line = new StringBuilder(word);
            } else line = new StringBuilder(t);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        Minecraft mc = Minecraft.getInstance();
        int left = BOX_MARGIN, right = width - BOX_MARGIN, bottom = height - 12;
        // la caja crece si el texto es largo (el Iron Godlem habla mucho) y deja sitio a las filas de botones
        int textW = textRight() - textLeft();
        int lines = wrap(text, textW).size();
        int buttonSpace = PAD + BTN_H + 10 + (buttonRows - 1) * ROW_H;
        int top = bottom - Math.min((int) (height * 0.75F), Math.max(100, 24 + lines * 11 + buttonSpace));
        boolean buttonsShown = !buttons.isEmpty() && buttons.get(0).visible;
        int textBottom = buttonsShown ? bottom - buttonSpace + 4 : bottom - 10;
        // oscurece un poco la parte de abajo
        g.fillGradient(0, top - 40, width, height, 0x00000000, 0xA0000000);
        g.fill(left, top, right, bottom, 0xE6101822);
        int border = npc.equals("angelano") || npc.equals("godlem") ? 0xFFF2D46A : npc.equals("acualdeano") ? 0xFF3AC0D0 : 0xFFB98A4A;
        g.fill(left, top, right, top + 1, border);
        g.fill(left, bottom - 1, right, bottom, border);
        g.fill(left, top, left + 1, bottom, border);
        g.fill(right - 1, top, right, bottom, border);
        Entity e = mc.level == null ? null : mc.level.getEntity(entityId);
        // retrato
        int px = left + PAD, pw = PORTRAIT_W;
        g.fill(px, top + 8, px + pw, bottom - 8, 0xFF1C2A36);
        if (e instanceof LivingEntity le) {
            g.enableScissor(px, top + 8, px + pw, bottom - 8);
            float s = Math.min(1.0F, 1.95F / Math.max(0.6F, le.getBbHeight()));
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, px + pw / 2, bottom - 14, (int) (34 * s), px + pw / 2.0F - mouseX,
                    top + 30.0F - mouseY, le);
            g.disableScissor();
        }
        // nombre y texto
        int tx = textLeft();
        Component name = e != null ? e.getDisplayName() : Component.literal("?");
        g.drawString(font, name, tx, top + 9, 0xFFE8B84A, true);
        int y = top + 24;
        int maxW = textW;
        String visible = text.substring(0, Math.min(text.length(), (int) shown));
        // se parte el texto completo (para que las palabras no salten de linea mientras aparecen)
        int count = 0;
        for (String line : wrap(text, maxW)) {
            if (y + 9 > textBottom) break;
            int n = Math.max(0, Math.min(line.length(), visible.length() - count));
            g.drawString(font, line.substring(0, n), tx, y, 0xFFF4F4F4, false);
            count += line.length() + 1;
            y += 11;
            if (n < line.length()) break;
        }
        if (!questItem.isEmpty() && stage != 1 && !replying) {
            g.renderItem(questItem, right - 30, top + 8);
            g.renderItemDecorations(font, questItem, right - 30, top + 8);
        }
        if (shown >= text.length() && replying && closeTimer > 0 && mc.player != null && mc.player.tickCount % 20 < 10)
            g.drawString(font, "▼", right - 16, bottom - 14, 0xFFE8B84A, false);
        super.render(g, mouseX, mouseY, partial);
    }
}
