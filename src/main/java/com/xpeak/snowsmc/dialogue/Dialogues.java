package com.xpeak.snowsmc.dialogue;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.network.V4Network;
import com.xpeak.snowsmc.sky.Angelano;
import com.xpeak.snowsmc.sky.GodlemQuests;
import com.xpeak.snowsmc.sky.IronGodlem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Dialogos: al hacer clic derecho a un aldeano, al vendedor ambulante, a un angelano o al Iron Godlem, antes de comerciar
 * te saludan y puedes elegir "Comerciar" o "Nada, gracias". Agachado se va directo a los tratos (como antes).
 */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID)
public final class Dialogues {
    /** Saludos distintos que tiene cada aldeano (se elige uno al azar). */
    public static final int VARIANTS = 3;
    private static final Set<UUID> BYPASS = new HashSet<>();
    public static int opened, traded;
    public static String lastNpc = "";

    public static boolean isNpc(Entity e) {
        return e instanceof Villager v && !v.isBaby() || e instanceof WanderingTrader || e instanceof Angelano || e instanceof IronGodlem
                || e instanceof com.xpeak.snowsmc.aqua.Acualdeano;
    }

    /** Si este clic abre un dialogo (mismas reglas en el cliente y en el servidor). */
    public static boolean intercepts(Player p, Entity t, ItemStack held) {
        if (!isNpc(t) || p.isShiftKeyDown() || p.isSpectator() || BYPASS.contains(p.getUUID())) return false;
        if (held.is(Items.NAME_TAG) || held.is(Items.LEAD) || held.getItem() instanceof SpawnEggItem) return false;
        if (t instanceof AbstractVillager av && (av.isSleeping() || av.isTrading())) return false;
        return true;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        Player p = event.getEntity();
        Entity t = event.getTarget();
        if (!intercepts(p, t, p.getItemInHand(event.getHand()))) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() == InteractionHand.MAIN_HAND && p instanceof ServerPlayer sp && !(sp instanceof FakePlayer)) open(sp, t);
    }

    /** Clave de textos del NPC: villager.farmer, villager.none, wandering_trader, angelano, godlem... */
    public static String npcKey(Entity t) {
        if (t instanceof Villager v) {
            VillagerProfession prof = v.getVillagerData().getProfession();
            ResourceLocation id = ForgeRegistries.VILLAGER_PROFESSIONS.getKey(prof);
            return "villager." + (id == null ? "none" : id.getPath());
        }
        if (t instanceof WanderingTrader) return "wandering_trader";
        if (t instanceof Angelano) return "angelano";
        if (t instanceof com.xpeak.snowsmc.aqua.Acualdeano) return "acualdeano";
        if (t instanceof IronGodlem) return "godlem";
        return "villager.none";
    }

    public static boolean canTrade(Entity t) {
        if (t instanceof Villager v) {
            VillagerProfession prof = v.getVillagerData().getProfession();
            return prof != VillagerProfession.NONE && prof != VillagerProfession.NITWIT && !v.getOffers().isEmpty();
        }
        if (t instanceof AbstractVillager av) return !av.getOffers().isEmpty();
        return false;
    }

    /** Abre el dialogo en el cliente del jugador (publico para las pruebas). */
    public static void open(ServerPlayer sp, Entity t) {
        String npc = npcKey(t);
        opened++;
        lastNpc = npc;
        if (t instanceof IronGodlem g) {
            GodlemQuests.openDialogue(sp, g, 0);
            return;
        }
        int variant = sp.getRandom().nextInt(npc.equals("wandering_trader") ? 1 : VARIANTS);
        if (t instanceof AbstractVillager av) {
            av.playSound(t instanceof Angelano ? SoundEvents.AMETHYST_BLOCK_CHIME
                    : t instanceof com.xpeak.snowsmc.aqua.Acualdeano ? SoundEvents.BUBBLE_COLUMN_BUBBLE_POP : SoundEvents.VILLAGER_AMBIENT, 1.0F, 1.0F);
            av.getLookControl().setLookAt(sp, 30.0F, 30.0F);
        }
        V4Network.sendDialogue(sp, t.getId(), npc, variant, canTrade(t) ? 1 : 0, "", 0, 0, 0);
    }

    /** Lo que el jugador ha elegido en el dialogo: 0 comerciar, 1 nada gracias, 2 entregar el encargo del Godlem. */
    public static void choose(ServerPlayer sp, int entityId, int choice) {
        Entity t = sp.level().getEntity(entityId);
        if (t == null || !t.isAlive() || sp.distanceToSqr(t) > 100.0) return;
        if (choice == 0 && canTrade(t)) {
            BYPASS.add(sp.getUUID());
            try {
                sp.interactOn(t, InteractionHand.MAIN_HAND);
                traded++;
            } finally {
                BYPASS.remove(sp.getUUID());
            }
        } else if (choice == 2 && t instanceof IronGodlem g) GodlemQuests.deliver(sp, g);
    }

    private Dialogues() {}
}
