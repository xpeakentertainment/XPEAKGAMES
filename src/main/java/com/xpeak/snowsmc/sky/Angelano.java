package com.xpeak.snowsmc.sky;

import com.xpeak.snowsmc.animal.AnimalSpec;
import com.xpeak.snowsmc.animal.SnowCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * Angelano: el aldeano angel de las aldeas de nubes. Tiene alas y aureola, planea si se cae y hace tratos muy buenos.
 * No se le puede pegar.
 */
public class Angelano extends AbstractVillager implements SnowCreature {
    public static final AnimalSpec SPEC = new AnimalSpec("angelano", AnimalSpec.Kind.GROUND, MobCategory.MISC, 0.6F, 1.95F, 1.0F, 20.0D, 0.5D, 0.0D,
            0.0D, AnimalSpec.Behavior.PASSIVE, null, null, 0.0F, "minecraft:entity.villager.ambient", "minecraft:entity.villager.hurt",
            "minecraft:entity.villager.death", 1.3F, false, true, "day", "", 0xF4F0E4, 0xF2D46A);
    private BlockPos home;

    public Angelano(EntityType<? extends Angelano> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0D).add(Attributes.MOVEMENT_SPEED, 0.5D).add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    public AnimalSpec spec() {
        return SPEC;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.35D));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.3D));
        goalSelector.addGoal(9, new InteractGoal(this, Player.class, 3.0F, 1.0F));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    public void setHome(BlockPos pos) {
        home = pos;
        restrictTo(pos, 20);
    }

    // ------------------------------------------------------------------ tratos (muy buenos)

    private static MerchantOffer offer(ItemStack cost, ItemStack result, int uses) {
        return new MerchantOffer(cost, result, uses, 4, 0.0F);
    }

    private static ItemStack st(Supplier<? extends net.minecraft.world.level.ItemLike> it, int n) {
        return new ItemStack(it.get(), n);
    }

    /** Todos los tratos posibles (cada angelano ofrece 6 al azar). Publico para las pruebas. */
    public static List<MerchantOffer> allOffers() {
        List<MerchantOffer> l = new ArrayList<>();
        l.add(offer(new ItemStack(Items.EMERALD, 1), new ItemStack(Items.DIAMOND, 1), 6));
        l.add(offer(new ItemStack(Items.WHEAT, 4), new ItemStack(Items.EMERALD, 2), 16));
        l.add(offer(new ItemStack(Items.EMERALD, 1), st(SkyContent.ANGEL_FEATHER, 4), 16));
        l.add(offer(new ItemStack(Items.EMERALD, 2), st(SkyContent.CELESTIAL_APPLE, 1), 8));
        l.add(offer(new ItemStack(Items.EMERALD, 3), EnchantedBookItem.createForEnchantment(new EnchantmentInstance(Enchantments.FALL_PROTECTION, 4)), 4));
        l.add(offer(new ItemStack(Items.EMERALD, 1), st(SkyContent.CLOUD_ITEM, 16), 16));
        l.add(offer(new ItemStack(Items.EMERALD, 1), new ItemStack(Items.GOLDEN_CARROT, 8), 12));
        l.add(offer(new ItemStack(Items.EMERALD, 6), st(SkyContent.HALO, 1), 2));
        l.add(offer(new ItemStack(Items.EMERALD, 5), st(SkyContent.CLOUD_BOOTS, 1), 2));
        l.add(offer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.EXPERIENCE_BOTTLE, 4), 12));
        l.add(offer(new ItemStack(Items.GOLD_INGOT, 1), new ItemStack(Items.EMERALD, 3), 16));
        l.add(offer(new ItemStack(Items.EMERALD, 2), EnchantedBookItem.createForEnchantment(new EnchantmentInstance(Enchantments.MENDING, 1)), 2));
        l.add(offer(new ItemStack(Items.EMERALD, 1), st(SkyContent.SKY_FLOWER_ITEM, 4), 12));
        return l;
    }

    @Override
    protected void updateTrades() {
        MerchantOffers offers = getOffers();
        List<MerchantOffer> all = allOffers();
        Collections.shuffle(all, new java.util.Random(getUUID().getLeastSignificantBits()));
        // siempre: el diamante por una esmeralda; y 5 mas al azar
        offers.add(allOffers().get(0));
        for (int i = 0, n = 0; i < all.size() && n < 5; i++) {
            if (all.get(i).getResult().is(Items.DIAMOND)) continue;
            offers.add(all.get(i));
            n++;
        }
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp()) level().addFreshEntity(new ExperienceOrb(level(), getX(), getY() + 0.5, getZ(), 3 + random.nextInt(4)));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isAlive() && !isTrading() && !isBaby()) {
            if (!level().isClientSide && !getOffers().isEmpty()) {
                setTradingPlayer(player);
                openTradingScreen(player, getDisplayName(), 1);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    // ------------------------------------------------------------------ intocable

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (SkyNpc.immune(source)) return false;
        return super.hurt(source, amount);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return SkyNpc.immune(source) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // con sus alas planea si se cae, y si se cae muy abajo vuelve volando a casa
        Vec3 m = getDeltaMovement();
        if (!onGround() && m.y < -0.08) setDeltaMovement(m.x, -0.08, m.z);
        resetFallDistance();
        if (!level().isClientSide && getY() < SkyRealm.FALL_Y - 10) {
            BlockPos h = home != null ? home : hasRestriction() ? getRestrictCenter() : null;
            if (h != null) teleportTo(h.getX() + 0.5, h.getY() + 1, h.getZ() + 0.5);
        }
        if (!level().isClientSide && tickCount % 12000 == 0 && offers != null) offers.forEach(MerchantOffer::resetUses);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isTrading() ? SoundEvents.VILLAGER_TRADE : SoundEvents.VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.35F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.putLong("Home", home.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Home")) setHome(BlockPos.of(tag.getLong("Home")));
    }
}
