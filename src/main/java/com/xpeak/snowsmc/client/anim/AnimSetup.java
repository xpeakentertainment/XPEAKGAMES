package com.xpeak.snowsmc.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.client.scene.SceneController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/** Pone los modelos con animaciones nuevas y mejora el movimiento de la mano y la camara en primera persona. */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID, value = Dist.CLIENT)
public final class AnimSetup {
    public static final List<String> SWAPPED = new ArrayList<>();
    private static Field modelField;

    /** Cambia el modelo de un renderer por la version animada (solo si es del mismo tipo o un hijo suyo). */
    static boolean swap(EntityRenderer<?> renderer, EntityModel<?> model, String name) {
        if (!(renderer instanceof LivingEntityRenderer<?, ?> lr)) return false;
        try {
            if (modelField == null) {
                for (Field f : LivingEntityRenderer.class.getDeclaredFields())
                    if (EntityModel.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        modelField = f;
                        break;
                    }
            }
            Object old = modelField.get(lr);
            if (old == null || !old.getClass().isAssignableFrom(model.getClass())) {
                SnowsMod.LOGGER.warn("Animaciones: no se cambia el modelo de {} ({})", name, old == null ? "null" : old.getClass().getName());
                return false;
            }
            modelField.set(lr, model);
            SWAPPED.add(name);
            return true;
        } catch (Exception e) {
            SnowsMod.LOGGER.warn("Animaciones: no se pudo cambiar el modelo de {}", name, e);
            return false;
        }
    }

    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        SWAPPED.clear();
        EntityModelSet m = event.getEntityModels();
        swap(event.getRenderer(EntityType.ZOMBIE), new AnimModels.ZombieAnim<>(m.bakeLayer(ModelLayers.ZOMBIE)), "zombie");
        swap(event.getRenderer(EntityType.HUSK), new AnimModels.ZombieAnim<>(m.bakeLayer(ModelLayers.HUSK)), "husk");
        swap(event.getRenderer(EntityType.SKELETON), new AnimModels.SkeletonAnim<>(m.bakeLayer(ModelLayers.SKELETON)), "skeleton");
        swap(event.getRenderer(EntityType.WITHER_SKELETON), new AnimModels.SkeletonAnim<>(m.bakeLayer(ModelLayers.WITHER_SKELETON)), "wither_skeleton");
        swap(event.getRenderer(EntityType.CREEPER), new AnimModels.CreeperAnim<>(m.bakeLayer(ModelLayers.CREEPER)), "creeper");
        swap(event.getRenderer(EntityType.COW), new AnimModels.CowAnim<>(m.bakeLayer(ModelLayers.COW)), "cow");
        swap(event.getRenderer(EntityType.MOOSHROOM), new AnimModels.CowAnim<>(m.bakeLayer(ModelLayers.MOOSHROOM)), "mooshroom");
        swap(event.getRenderer(EntityType.PIG), new AnimModels.PigAnim<>(m.bakeLayer(ModelLayers.PIG)), "pig");
        swap(event.getRenderer(EntityType.CHICKEN), new AnimModels.ChickenAnim<>(m.bakeLayer(ModelLayers.CHICKEN)), "chicken");
        swap(event.getRenderer(EntityType.VILLAGER), new AnimModels.VillagerAnim<>(m.bakeLayer(ModelLayers.VILLAGER)), "villager");
        swap(event.getRenderer(EntityType.WANDERING_TRADER), new AnimModels.VillagerAnim<>(m.bakeLayer(ModelLayers.WANDERING_TRADER)), "wandering_trader");
        for (String skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer pr) {
                boolean slim = skin.equals("slim");
                swap(pr, new AnimModels.PlayerAnim(m.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim), "player_" + skin);
            }
        }
        SnowsMod.LOGGER.info("Animaciones nuevas en: {}", SWAPPED);
    }

    // ------------------------------------------------------------------ primera persona

    private static float vy, vyO, roll, rollO, sprint, sprintO, landing;
    private static boolean wasOnGround = true;
    private static int frame, appliedFrame = -1;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.isPaused()) return;
        Vec3 v = mc.player.getDeltaMovement();
        vyO = vy;
        rollO = roll;
        sprintO = sprint;
        // la mano se queda un poco atras al saltar y cae al aterrizar
        vy = Mth.lerp(0.35F, vy, (float) Mth.clamp(v.y, -1.0, 1.0));
        boolean onGround = mc.player.onGround();
        if (onGround && !wasOnGround && mc.player.fallDistance > 0.0F || onGround && !wasOnGround) landing = 1.0F;
        landing *= 0.8F;
        wasOnGround = onGround;
        // al moverse de lado la camara se inclina un poquito
        float yaw = mc.player.getYRot() * Mth.DEG_TO_RAD;
        double side = v.x * Math.cos(yaw) + v.z * Math.sin(yaw);
        roll = Mth.lerp(0.25F, roll, (float) Mth.clamp(side * 9.0, -1.6, 1.6));
        sprint = Mth.lerp(0.2F, sprint, mc.player.isSprinting() && onGround ? 1F : 0F);
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) frame++;
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (appliedFrame == frame) return; // una vez por fotograma: la otra mano hereda el movimiento
        appliedFrame = frame;
        float pt = event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        float y = Mth.lerp(pt, vyO, vy), s = Mth.lerp(pt, sprintO, sprint);
        pose.translate(0.0, -y * 0.09 - landing * 0.06, 0.0);
        if (s > 0.01F) {
            float t = (Minecraft.getInstance().player.tickCount + pt) * 0.7F;
            pose.translate(Mth.sin(t) * 0.012 * s, -0.035 * s, 0.0);
            pose.mulPose(Axis.ZP.rotationDegrees(4.0F * s * (event.getHand() == InteractionHand.MAIN_HAND ? 1 : -1)));
        }
        lastHandOffset = -y * 0.09F - landing * 0.06F;
    }

    public static float lastHandOffset;
    public static float lastRoll;

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || SceneController.active != null || !mc.options.getCameraType().isFirstPerson() || mc.getCameraEntity() != mc.player) return;
        float r = Mth.lerp((float) event.getPartialTick(), rollO, roll);
        lastRoll = r;
        event.setRoll(event.getRoll() + r);
    }

    private AnimSetup() {}
}
