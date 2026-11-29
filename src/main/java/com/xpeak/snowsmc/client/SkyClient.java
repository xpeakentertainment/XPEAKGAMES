package com.xpeak.snowsmc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.sky.SkyBubble;
import com.xpeak.snowsmc.sky.SkyRealm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** El cielo en el cliente: nunca llueve, el mar de nubes queda por debajo de las islas y la burbuja se ve como una pompa. */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID, value = Dist.CLIENT)
public final class SkyClient {
    public static final ResourceLocation EFFECTS = new ResourceLocation(SnowsMod.MODID, "sky");

    /** Cielo como el del mundo normal, pero las nubes pasan por debajo (a la altura 92). */
    public static class Effects extends DimensionSpecialEffects {
        public Effects() {
            super(92.0F, true, SkyType.NORMAL, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
            return color.multiply(brightness * 0.94F + 0.06F, brightness * 0.94F + 0.06F, brightness * 0.91F + 0.09F);
        }

        @Override
        public boolean isFoggyAt(int x, int z) {
            return false;
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.dimension() == SkyRealm.LEVEL) {
            // alli arriba no llueve nunca
            mc.level.setRainLevel(0.0F);
            mc.level.setThunderLevel(0.0F);
        }
    }

    /** La burbuja: una pompa transparente que brilla un poco. */
    public static class BubbleRenderer extends EntityRenderer<SkyBubble> {
        private static final ResourceLocation TEX = new ResourceLocation(SnowsMod.MODID, "textures/entity/sky_bubble.png");
        public static int rendered;

        public BubbleRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public void render(SkyBubble e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            rendered++;
            float t = e.tickCount + partial;
            float r = 1.05F + Mth.sin(t * 0.25F) * 0.04F;
            pose.pushPose();
            pose.translate(0.0, 1.0, 0.0);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(t * 2.0F));
            VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(TEX));
            Matrix4f m = pose.last().pose();
            Matrix3f n = pose.last().normal();
            int lat = 12, lon = 18;
            for (int i = 0; i < lat; i++) {
                float a0 = Mth.PI * i / lat - Mth.HALF_PI, a1 = Mth.PI * (i + 1) / lat - Mth.HALF_PI;
                for (int j = 0; j < lon; j++) {
                    float b0 = Mth.TWO_PI * j / lon, b1 = Mth.TWO_PI * (j + 1) / lon;
                    vert(vc, m, n, r, a0, b0, j / (float) lon, i / (float) lat);
                    vert(vc, m, n, r, a1, b0, j / (float) lon, (i + 1) / (float) lat);
                    vert(vc, m, n, r, a1, b1, (j + 1) / (float) lon, (i + 1) / (float) lat);
                    vert(vc, m, n, r, a0, b1, (j + 1) / (float) lon, i / (float) lat);
                }
            }
            pose.popPose();
            super.render(e, yaw, partial, pose, buffers, light);
        }

        private static void vert(VertexConsumer vc, Matrix4f m, Matrix3f n, float r, float lat, float lon, float u, float v) {
            float x = Mth.cos(lat) * Mth.cos(lon), y = Mth.sin(lat), z = Mth.cos(lat) * Mth.sin(lon);
            vc.vertex(m, x * r, y * r * 1.08F, z * r).color(255, 255, 255, 150).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(0xF000F0).normal(n, x, y, z).endVertex();
        }

        @Override
        public ResourceLocation getTextureLocation(SkyBubble e) {
            return TEX;
        }
    }

    private SkyClient() {}
}
