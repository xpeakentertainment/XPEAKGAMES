package com.xpeak.snowsmc.client.scene;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.scene.SceneId;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.Deque;

/** Cola de escenas en el cliente: espera a que no haya ninguna pantalla abierta (p. ej. "cargando terreno") para empezar. */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID, value = Dist.CLIENT)
public final class SceneController {
    private record Req(SceneId scene, Vec3 focus) {}

    private static final Deque<Req> QUEUE = new ArrayDeque<>();
    public static SceneScreen active;
    public static int finished;
    public static SceneId lastFinished;
    public static SceneId lastStarted;

    public static void queue(int scene, double fx, double fy, double fz) {
        QUEUE.add(new Req(SceneId.byIndex(scene), new Vec3(fx, fy, fz)));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            QUEUE.clear();
            return;
        }
        if (QUEUE.isEmpty() || mc.screen != null || active != null || !mc.player.isAlive()) return;
        Req r = QUEUE.poll();
        lastStarted = r.scene();
        mc.setScreen(new SceneScreen(r.scene(), r.focus()));
    }

    private SceneController() {}
}
