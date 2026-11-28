package com.xpeak.snowsmc.client.animal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.animal.SnowCreature;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/** Renderizador comun de los animales de Snow's MC+ (modelo y textura propios de cada uno). */
public class AnimalRenderer<T extends Mob & SnowCreature> extends MobRenderer<T, AnimalModel<T>> {
    private final ResourceLocation texture;
    private final float scale;

    public AnimalRenderer(EntityRendererProvider.Context ctx, String id, float scale, float width, boolean glow) {
        super(ctx, new AnimalModel<>(ctx.bakeLayer(AnimalModelLoader.layer(id)), id), Math.max(0.15F, width * 0.5F));
        this.texture = new ResourceLocation(SnowsMod.MODID, "textures/entity/animal/" + id + ".png");
        this.scale = scale;
        if (glow) {
            RenderType eyes = RenderType.eyes(new ResourceLocation(SnowsMod.MODID, "textures/entity/animal/" + id + "_glow.png"));
            this.addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return eyes;
                }
            });
        }
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partial) {
        float s = scale * (entity.isBaby() ? 0.55F : 1.0F);
        pose.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
