package com.xpeak.snowsmc.aqua;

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
import net.minecraft.world.entity.LivingEntity;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * Acualdeano: el aldeano de las aldeas burbuja de Aquaria. Tiene branquias y aletas, respira bajo el agua y comercia con cosas
 * del mar. Si alguien le pega, el Golem de coral de su aldea va a por el.
 */
public class Acualdeano extends AbstractVillager implements SnowCreature {
    public static final AnimalSpec SPEC = new AnimalSpec("acualdeano", AnimalSpec.Kind.GROUND, MobCategory.MISC, 0.6F, 1.95F, 1.0F, 20.0D, 0.5D,
            0.0D, 0.0D, AnimalSpec.Behavior.PASSIVE, null, null, 0.0F, "minecraft:entity.villager.ambient", "minecraft:entity.villager.hurt",
            "minecraft:entity.villager.death", 0.85F, false, true, "day", "", 0x2A8A9A, 0xF0C060);
    private BlockPos home;

    public Acualdeano(EntityType<? extends Acualdeano> type, Level level) {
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
        goalSelector.addGoal(2, new PanicGoal(this, 0.6D));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.35D));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.3D));
        goalSelector.addGoal(9, new InteractGoal(this, Player.class, 3.0F, 1.0F));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    public void setHome(BlockPos pos) {
        home = pos;
        restrictTo(pos, 18);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    // ------------------------------------------------------------------ tratos (cosas del mar)

    private static MerchantOffer offer(ItemStack cost, ItemStack result, int uses) {
        return new MerchantOffer(cost, result, uses, 4, 0.05F);
    }

    private static ItemStack st(Supplier<? extends net.minecraft.world.level.ItemLike> it, int n) {
        return new ItemStack(it.get(), n);
    }

    /** Todos los tratos posibles (cada acualdeano ofrece 6 al azar; siempre las algas de aire). Publico para las pruebas. */
    public static List<MerchantOffer> allOffers() {
        List<MerchantOffer> l = new ArrayList<>();
        l.add(offer(new ItemStack(Items.EMERALD, 1), st(AquaContent.AIR_KELP, 4), 16));
        l.add(offer(new ItemStack(Items.EMERALD, 6), st(AquaContent.BUBBLE_HELMET, 1), 3));
        l.add(offer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.PRISMARINE_CRYSTALS, 8), 12));
        l.add(offer(new ItemStack(Items.EMERALD, 1), new ItemStack(Items.SEA_LANTERN, 3), 12));
        l.add(offer(new ItemStack(Items.EMERALD, 8), new ItemStack(Items.HEART_OF_THE_SEA, 1), 2));
        l.add(offer(new ItemStack(Items.EMERALD, 10), new ItemStack(Items.TRIDENT, 1), 2));
        l.add(offer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.NAUTILUS_SHELL, 2), 8));
        l.add(offer(new ItemStack(Items.EMERALD, 3), new ItemStack(Items.TURTLE_HELMET, 1), 3));
        l.add(offer(new ItemStack(Items.EMERALD, 4), EnchantedBookItem.createForEnchantment(new EnchantmentInstance(Enchantments.DEPTH_STRIDER, 3)), 3));
        l.add(offer(new ItemStack(Items.EMERALD, 4), EnchantedBookItem.createForEnchantment(new EnchantmentInstance(Enchantments.RESPIRATION, 3)), 3));
        l.add(offer(new ItemStack(Items.EMERALD, 3), EnchantedBookItem.createForEnchantment(new EnchantmentInstance(Enchantments.AQUA_AFFINITY, 1)), 3));
        l.add(offer(new ItemStack(Items.COD, 10), new ItemStack(Items.EMERALD, 2), 16));
        l.add(offer(new ItemStack(Items.KELP, 24), new ItemStack(Items.EMERALD, 1), 16));
        l.add(offer(new ItemStack(Items.EMERALD, 1), new ItemStack(Items.TROPICAL_FISH_BUCKET, 1), 6));
        l.add(offer(new ItemStack(Items.EMERALD, 1), new ItemStack(Items.SEA_PICKLE, 6), 12));
        return l;
    }

    @Override
    protected void updateTrades() {
        MerchantOffers offers = getOffers();
        List<MerchantOffer> all = allOffers();
        Collections.shuffle(all, new java.util.Random(getUUID().getLeastSignificantBits()));
        offers.add(allOffers().get(0));
        for (int i = 0, n = 0; i < all.size() && n < 5; i++) {
            if (all.get(i).getResult().is(AquaContent.AIR_KELP.get())) continue;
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
    public boolean hurt(DamageSource source, float amount) {
        boolean r = super.hurt(source, amount);
        // el Golem de coral defiende a su aldea
        if (r && !level().isClientSide && source.getEntity() instanceof LivingEntity attacker && !(attacker instanceof CoralGolem))
            for (CoralGolem g : level().getEntitiesOfClass(CoralGolem.class, getBoundingBox().inflate(32.0D)))
                if (!(attacker instanceof Player pl && (pl.isCreative() || pl.isSpectator()))) g.setTarget(attacker);
        return r;
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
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
        return 0.85F;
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
