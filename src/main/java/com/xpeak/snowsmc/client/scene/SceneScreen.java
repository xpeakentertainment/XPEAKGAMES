package com.xpeak.snowsmc.client.scene;

import com.xpeak.snowsmc.network.ModNetwork;
import com.xpeak.snowsmc.scene.SceneId;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Una escena de cine: la camara vuela alrededor del sitio (sin atravesar paredes) y vuelve a los ojos del jugador,
 * con franjas negras, titulo y tres frases que se escriben solas. ESC o ESPACIO la saltan.
 */
public class SceneScreen extends Screen {
    public final SceneId scene;
    private final Vec3 focus;
    public final int duration;
    public int tick;
    private boolean started;
    private Entity cam;
    private final List<Vec3> points = new ArrayList<>();
    private float playerYaw, playerPitch;
    private boolean panOnly;
    private boolean prevHideGui;
    private CameraType prevCamera;
    private Entity prevCameraEntity;
    private boolean closed;

    public SceneScreen(SceneId scene, Vec3 focus) {
        super(Component.translatable("snowsmc.scene." + scene.id + ".title"));
        this.scene = scene;
        this.focus = focus;
        this.duration = scene == SceneId.OUTER_END ? 280 : 240;
    }

    @Override
    protected void init() {
        if (started) return;
        started = true;
        Minecraft mc = Minecraft.getInstance();
        prevHideGui = mc.options.hideGui;
        prevCamera = mc.options.getCameraType();
        prevCameraEntity = mc.getCameraEntity();
        mc.options.hideGui = true;
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        playerYaw = mc.player.getYRot();
        playerPitch = mc.player.getXRot();
        buildPath(mc);
        cam = EntityType.MARKER.create(mc.level);
        Vec3 p0 = pos(0);
        cam.moveTo(p0.x, p0.y, p0.z, yaw(0), pitch(0));
        cam.setOldPosAndRot();
        mc.setCameraEntity(cam);
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sound(), 0.8F, 0.9F));
        SceneController.active = this;
    }

    private SoundEvent sound() {
        return switch (scene) {
            case TRIAL_CHAMBER -> SoundEvents.BEACON_ACTIVATE;
            case ANCIENT_CITY -> SoundEvents.WARDEN_HEARTBEAT;
            case NETHER -> SoundEvents.GHAST_AMBIENT;
            case NETHER_FORTRESS -> SoundEvents.BLAZE_AMBIENT;
            case END -> SoundEvents.ENDER_DRAGON_GROWL;
            case OUTER_END -> SoundEvents.END_PORTAL_SPAWN;
            case VILLAGE -> SoundEvents.VILLAGER_CELEBRATE;
            case FIRST_NIGHT -> SoundEvents.ZOMBIE_AMBIENT;
            case DIAMONDS -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case FIRST_BOSS -> SoundEvents.RAVAGER_ROAR;
            case SKY_STAIRWAY -> SoundEvents.BEACON_POWER_SELECT;
            case SKY_REALM -> SoundEvents.AMETHYST_BLOCK_RESONATE;
            case KEEPER_VAULT -> SoundEvents.WARDEN_HEARTBEAT;
            case AQUARIA -> SoundEvents.CONDUIT_ACTIVATE;
        };
    }

    // ------------------------------------------------------------------ camino de la camara

    private boolean free(Minecraft mc, Vec3 c) {
        for (int dy = -1; dy <= 1; dy++) {
            BlockPos b = BlockPos.containing(c.x, c.y + dy * 0.6, c.z);
            if (!mc.level.getBlockState(b).getCollisionShape(mc.level, b).isEmpty()) return false;
            if (!mc.level.getFluidState(b).isEmpty() && scene != SceneId.NETHER && scene != SceneId.AQUARIA) return false;
        }
        return true;
    }

    private boolean sees(Minecraft mc, Vec3 a, Vec3 b) {
        HitResult h = mc.level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
        return h.getType() == HitResult.Type.MISS || h.getLocation().distanceTo(b) < 1.2;
    }

    private void buildPath(Minecraft mc) {
        Vec3 eye = mc.player.getEyePosition(1.0F);
        double rMax, hMax;
        switch (scene) {
            case OUTER_END -> { rMax = 36; hMax = 20; }
            case SKY_STAIRWAY -> { rMax = 22; hMax = 26; }
            case SKY_REALM, VILLAGE -> { rMax = 18; hMax = 10; }
            case AQUARIA -> { rMax = 14; hMax = 4; }
            case KEEPER_VAULT -> { rMax = 9; hMax = 3; }
            case END -> { rMax = 22; hMax = 16; }
            case NETHER -> { rMax = 16; hMax = 9; }
            default -> { rMax = 11; hMax = 5; }
        }
        // empieza al otro lado de donde mira el jugador y le da la vuelta al sitio
        double a0 = Math.toRadians(playerYaw) + Math.PI * 0.5;
        Vec3 prev = null;
        for (int k = 0; k < 3; k++) {
            double ang = a0 + k * Math.toRadians(65);
            Vec3 best = null;
            search:
            for (double r = rMax * (1.0 - k * 0.18); r >= 3.5; r -= 1.5)
                for (double h = hMax * (1.0 - k * 0.25); h >= 0.5; h -= 1.5)
                    for (int j = 0; j < 5; j++) {
                        double aj = ang + (j == 0 ? 0 : (j % 2 == 0 ? 1 : -1) * Math.toRadians(14 * ((j + 1) / 2)));
                        Vec3 c = focus.add(-Math.sin(aj) * r, h, Math.cos(aj) * r);
                        if (!free(mc, c) || !sees(mc, c, focus)) continue;
                        if (prev != null && !sees(mc, prev, c)) continue;
                        best = c;
                        break search;
                    }
            if (best != null) {
                points.add(best);
                prev = best;
            }
        }
        // por encima del hombro y vuelta a los ojos
        Vec3 look = Vec3.directionFromRotation(playerPitch, playerYaw);
        Vec3 shoulder = eye.subtract(look.scale(2.6)).add(0, 0.7, 0);
        if (free(mc, shoulder) && sees(mc, shoulder, eye) && (prev == null || sees(mc, prev, shoulder))) points.add(shoulder);
        if (points.isEmpty()) {
            panOnly = true; // sitio muy cerrado: la camara se queda en los ojos y mira alrededor
            points.add(eye);
        }
        points.add(eye);
    }

    private static Vec3 catmull(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t) {
        double t2 = t * t, t3 = t2 * t;
        return p1.scale(2).add(p2.subtract(p0).scale(t)).add(p0.scale(2).subtract(p1.scale(5)).add(p2.scale(4)).subtract(p3).scale(t2))
                .add(p3.subtract(p0).add(p1.scale(3)).subtract(p2.scale(3)).scale(t3)).scale(0.5);
    }

    private double progress(float t) {
        double x = Mth.clamp(t / duration, 0, 1);
        return x * x * (3 - 2 * x);
    }

    Vec3 pos(float t) {
        int n = points.size();
        if (n == 1) return points.get(0);
        double u = progress(t) * (n - 1);
        int i = Math.min(n - 2, (int) u);
        double f = u - i;
        Vec3 p0 = points.get(Math.max(0, i - 1)), p1 = points.get(i), p2 = points.get(i + 1), p3 = points.get(Math.min(n - 1, i + 2));
        return catmull(p0, p1, p2, p3, f);
    }

    /** Ultimo cuarto: la camara se gira poco a poco hacia donde mira el jugador. */
    private double blend(float t) {
        double x = Mth.clamp((t / duration - 0.72) / 0.28, 0, 1);
        return x * x * (3 - 2 * x);
    }

    float yaw(float t) {
        if (panOnly) return playerYaw - 140F + (float) progress(t) * 140F;
        Vec3 p = pos(t), d = focus.subtract(p);
        float look = (float) (Mth.atan2(d.z, d.x) * (180F / Math.PI)) - 90F;
        if (d.horizontalDistanceSqr() < 1.0) look = playerYaw;
        return look + Mth.wrapDegrees(playerYaw - look) * (float) blend(t);
    }

    float pitch(float t) {
        if (panOnly) return 8F + (playerPitch - 8F) * (float) blend(t);
        Vec3 p = pos(t), d = focus.subtract(p);
        float look = (float) -(Mth.atan2(d.y, Math.sqrt(d.horizontalDistanceSqr())) * (180F / Math.PI));
        if (d.lengthSqr() < 1.0) look = playerPitch;
        return Mth.clamp(look + (playerPitch - look) * (float) blend(t), -89F, 89F);
    }

    public int pathPoints() {
        return points.size();
    }

    public boolean isPanOnly() {
        return panOnly;
    }

    // ------------------------------------------------------------------ tiempo

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !mc.player.isAlive() || cam == null || cam.level() != mc.level) {
            onClose();
            return;
        }
        tick++;
        cam.setOldPosAndRot();
        Vec3 p = pos(tick);
        cam.setPos(p.x, p.y, p.z);
        // giro continuo (sin saltos de 360 grados entre un tick y el siguiente)
        float y = cam.yRotO + Mth.wrapDegrees(yaw(tick) - cam.yRotO);
        cam.setYRot(y);
        cam.setXRot(pitch(tick));
        mc.options.hideGui = true;
        if (tick >= duration) onClose();
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        restore();
    }

    @Override
    public void onClose() {
        restore();
        super.onClose();
    }

    private void restore() {
        if (closed) return;
        closed = true;
        Minecraft mc = Minecraft.getInstance();
        mc.options.hideGui = prevHideGui;
        if (prevCamera != null) mc.options.setCameraType(prevCamera);
        if (mc.player != null) mc.setCameraEntity(prevCameraEntity != null && prevCameraEntity != cam && prevCameraEntity.isAlive() ? prevCameraEntity : mc.player);
        if (SceneController.active == this) SceneController.active = null;
        SceneController.finished++;
        SceneController.lastFinished = scene;
        if (mc.getConnection() != null) ModNetwork.sendSceneDone();
    }

    // ------------------------------------------------------------------ dibujo

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        float t = tick + partial;
        int w = this.width, h = this.height;
        // franjas de cine
        float in = Mth.clamp(t / 16F, 0, 1), out = Mth.clamp((duration - t) / 16F, 0, 1);
        int bar = (int) (h * 0.12F * Math.min(in, out));
        g.fill(0, 0, w, bar, 0xFF000000);
        g.fill(0, h - bar, w, h, 0xFF000000);
        // titulo
        float ta = Mth.clamp((t - 18) / 14F, 0, 1) * Mth.clamp((duration - 46 - t) / 14F, 0, 1);
        if (ta > 0.02F) {
            int a = (int) (ta * 255) << 24;
            String key = "snowsmc.scene." + scene.id;
            g.pose().pushPose();
            g.pose().translate(w / 2F, h * 0.26F, 0);
            g.pose().scale(3F, 3F, 1F);
            Component title = Component.translatable(key + ".title");
            g.drawString(font, title, -font.width(title) / 2, 0, 0xFFD27A | a, true);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().translate(w / 2F, h * 0.26F + 34, 0);
            g.pose().scale(1.4F, 1.4F, 1F);
            Component sub = Component.translatable(key + ".subtitle");
            g.drawString(font, sub, -font.width(sub) / 2, 0, 0xE0E0E0 | a, true);
            g.pose().popPose();
        }
        // frases que se escriben solas, en la franja de abajo
        int lineStart = 46, lineLen = 60;
        int idx = Mth.clamp((int) ((t - lineStart) / lineLen), 0, 2);
        if (t > lineStart && t < duration - 18) {
            String full = Component.translatable("snowsmc.scene." + scene.id + ".line." + idx).getString();
            int chars = Mth.clamp((int) ((t - lineStart - idx * lineLen) * 1.6F), 0, full.length());
            String shown = full.substring(0, chars);
            float la = Mth.clamp((duration - 18 - t) / 10F, 0, 1);
            int y = h - Math.max(bar, 30) + (Math.max(bar, 30) - 9) / 2;
            g.drawString(font, shown, w / 2 - font.width(full) / 2, y, 0xFFFFFF | ((int) (la * 255) << 24), false);
        }
        if (bar > 10)
            g.drawString(font, Component.translatable("snowsmc.scene.skip"), w - font.width(Component.translatable("snowsmc.scene.skip")) - 6, 4, 0x808080);
        // fundido a negro al empezar y al terminar
        float fade = Math.max(Mth.clamp(1F - t / 14F, 0, 1), Mth.clamp((t - (duration - 12)) / 12F, 0, 1));
        if (fade > 0.01F) g.fill(0, 0, w, h, ((int) (fade * 255) << 24));
    }
}
