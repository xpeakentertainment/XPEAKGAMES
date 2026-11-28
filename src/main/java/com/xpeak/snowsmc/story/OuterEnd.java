package com.xpeak.snowsmc.story;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.boss.ModBosses;
import com.xpeak.snowsmc.boss.VoidbornEntity;
import com.xpeak.snowsmc.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The Outer End: una sola isla flotante, la del combate final contra The Voidborn One. */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID)
public final class OuterEnd {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(SnowsMod.MODID, "outer_end"));
    public static final int Y = 64;
    public static final int RADIUS = 44;
    public static final int PILLAR_R = 30;
    public static final int PILLARS = 6;

    /** Datos guardados de The Outer End. */
    public static class Data extends SavedData {
        public boolean arenaBuilt, defeated;
        public int spawnIn = -1;

        static Data load(CompoundTag tag) {
            Data d = new Data();
            d.arenaBuilt = tag.getBoolean("ArenaBuilt");
            d.defeated = tag.getBoolean("Defeated");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putBoolean("ArenaBuilt", arenaBuilt);
            tag.putBoolean("Defeated", defeated);
            return tag;
        }
    }

    public static Data data(ServerLevel l) {
        return l.getDataStorage().computeIfAbsent(Data::load, Data::new, "snowsmc_outer_end");
    }

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(LEVEL);
    }

    /** Lleva al jugador a The Outer End (construye la isla la primera vez y despierta al jefe). */
    public static void enter(ServerPlayer p) {
        ServerLevel oe = level(p.server);
        if (oe == null) return;
        Data d = data(oe);
        if (!d.arenaBuilt) {
            buildArena(oe);
            d.arenaBuilt = true;
            d.setDirty();
        }
        p.teleportTo(oe, 0.5D, Y + 1, PILLAR_R + 6.5D, 180.0F, 0.0F);
        if (!d.defeated && bossAlive(oe) == null && d.spawnIn < 0) {
            d.spawnIn = 160;
            title(p, Component.translatable("snowsmc.story.outer_end").withStyle(ChatFormatting.DARK_PURPLE),
                    Component.translatable("snowsmc.story.outer_end_sub").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Vuelve a casa (a tu cama o al spawn del mundo). Si ending, se muestra el final de Snow's MC+. */
    public static void leave(ServerPlayer p, boolean ending) {
        MinecraftServer s = p.server;
        ServerLevel target = s.getLevel(p.getRespawnDimension());
        BlockPos pos = p.getRespawnPosition();
        if (target == null || pos == null) {
            target = s.overworld();
            pos = target.getSharedSpawnPos();
            pos = target.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
        }
        p.teleportTo(target, pos.getX() + 0.5D, pos.getY() + 0.6D, pos.getZ() + 0.5D, p.getYRot(), 0.0F);
        if (ending) ModNetwork.sendEnding(p);
    }

    public static VoidbornEntity bossAlive(ServerLevel oe) {
        for (Entity e : oe.getAllEntities()) if (e instanceof VoidbornEntity v && v.isAlive()) return v;
        return null;
    }

    public static void title(ServerPlayer p, Component title, Component sub) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 80, 20));
        p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel l) || l.dimension() != LEVEL) return;
        Data d = data(l);
        if (d.spawnIn > 0 && --d.spawnIn == 0) {
            d.spawnIn = -1;
            if (!d.defeated && bossAlive(l) == null) spawnBoss(l);
        }
    }

    public static VoidbornEntity spawnBoss(ServerLevel l) {
        VoidbornEntity v = (VoidbornEntity) ModBosses.type("voidborn_one").create(l);
        if (v == null) return null;
        v.moveTo(0.5D, Y - 24, 0.5D, 180.0F, 0.0F);
        v.setPersistenceRequired();
        l.addFreshEntity(v);
        v.startIntro();
        for (ServerPlayer p : l.players())
            title(p, Component.literal("THE VOIDBORN ONE").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD),
                    Component.translatable("snowsmc.story.voidborn_sub").withStyle(ChatFormatting.LIGHT_PURPLE));
        l.playSound(null, 0, Y, 0, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 30.0F, 0.4F);
        return v;
    }

    /** Llamado cuando muere The Voidborn One: se abre el portal de vuelta en el altar. */
    public static void onBossDefeated(ServerLevel l) {
        Data d = data(l);
        d.defeated = true;
        d.setDirty();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                l.setBlock(new BlockPos(dx, Y, dz), StoryContent.THRESHOLD_PORTAL.get().defaultBlockState(), 3);
        for (ServerPlayer p : l.players()) {
            title(p, Component.translatable("snowsmc.story.victory").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.translatable("snowsmc.story.victory_sub").withStyle(ChatFormatting.LIGHT_PURPLE));
            p.sendSystemMessage(Component.translatable("snowsmc.story.go_home").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    // ------------------------------------------------------------------ la isla

    public static BlockPos pillarTop(int i) {
        double a = i * Math.PI * 2 / PILLARS;
        int h = 14 + (i % 3) * 4;
        return new BlockPos((int) Math.round(Math.cos(a) * PILLAR_R), Y + h, (int) Math.round(Math.sin(a) * PILLAR_R));
    }

    public static void buildArena(ServerLevel l) {
        int r = RADIUS + 4;
        for (int cx = -r >> 4; cx <= r >> 4; cx++) for (int cz = -r >> 4; cz <= r >> 4; cz++) l.getChunk(cx, cz);
        RandomSource rnd = RandomSource.create(77L);
        BlockState stone = StoryContent.ABYSS_STONE.get().defaultBlockState();
        BlockState bricks = StoryContent.ABYSS_BRICKS.get().defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                double ang = Math.atan2(z, x);
                double edge = RADIUS + 3 * Math.sin(ang * 5) + 2 * Math.cos(ang * 3);
                double d = Math.sqrt(x * x + z * z);
                if (d > edge) continue;
                int depth = (int) (3 + 18 * (1 - (d / edge) * (d / edge)));
                for (int y = 0; y < depth; y++) {
                    BlockState s = y == 0 ? stone : (rnd.nextInt(9) == 0 ? Blocks.OBSIDIAN.defaultBlockState() : (rnd.nextInt(4) == 0 ? Blocks.END_STONE.defaultBlockState() : stone));
                    l.setBlock(p.set(x, Y - y, z), s, 2);
                }
                if (d < 7) l.setBlock(p.set(x, Y, z), bricks, 2);
                else if (Math.abs(d - 12) < 0.6 || Math.abs(d - 20) < 0.6) l.setBlock(p.set(x, Y, z), bricks, 2);
                else if (rnd.nextInt(40) == 0) l.setBlock(p.set(x, Y + 1, z), Blocks.END_ROD.defaultBlockState(), 2);
            }
        // altar central (aqui aparece el portal de vuelta)
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) l.setBlock(p.set(x, Y, z), (Math.abs(x) == 2 || Math.abs(z) == 2) ? StoryContent.THRESHOLD_BRICKS.get().defaultBlockState() : bricks, 2);
        // pilares de obsidiana (en la segunda fase el jefe pone cristales encima)
        for (int i = 0; i < PILLARS; i++) {
            BlockPos top = pillarTop(i);
            for (int y = Y + 1; y < top.getY(); y++)
                for (int x = -3; x <= 3; x++)
                    for (int z = -3; z <= 3; z++)
                        if (x * x + z * z <= 7) l.setBlock(p.set(top.getX() + x, y, top.getZ() + z),
                                rnd.nextInt(7) == 0 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState(), 2);
            l.setBlock(top.below(), Blocks.BEDROCK.defaultBlockState(), 2);
        }
        // plataforma de llegada
        for (int x = -2; x <= 2; x++) for (int z = PILLAR_R + 4; z <= PILLAR_R + 9; z++) l.setBlock(p.set(x, Y, z), bricks, 2);
    }

    private OuterEnd() {}
}
