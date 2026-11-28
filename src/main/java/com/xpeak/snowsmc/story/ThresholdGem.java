package com.xpeak.snowsmc.story;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Las 6 Gemas del Umbral: cada una la guarda un jefe del Nether. Abren el portal hacia The Outer End. */
public enum ThresholdGem implements StringRepresentable {
    EMBER("ember", "ember_lord", ChatFormatting.GOLD),
    BLOOD("blood", "blood_queen", ChatFormatting.RED),
    ASH("ash", "ash_colossus", ChatFormatting.GRAY),
    SOUL("soul", "soul_reaper", ChatFormatting.AQUA),
    BONE("bone", "bone_king", ChatFormatting.WHITE),
    SPORE("spore", "spore_mother", ChatFormatting.DARK_AQUA);

    public final String id;
    public final String boss;
    public final ChatFormatting color;

    ThresholdGem(String id, String boss, ChatFormatting color) {
        this.id = id;
        this.boss = boss;
        this.color = color;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public String itemId() {
        return id + "_gem";
    }

    /** Objeto de cada gema. */
    public static class GemItem extends Item {
        public final ThresholdGem gem;

        public GemItem(ThresholdGem gem) {
            super(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant());
            this.gem = gem;
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return true;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
            tips.add(Component.translatable("item.snowsmc.threshold_gem.tip").withStyle(gem.color));
            tips.add(Component.translatable("item.snowsmc.threshold_gem.from", Component.translatable("entity.snowsmc." + gem.boss))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
