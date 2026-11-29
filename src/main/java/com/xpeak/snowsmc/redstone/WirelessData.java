package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Redstone inalambrica: que emisores y receptores hay en cada canal de una dimension (se guarda con el mundo). */
public class WirelessData extends SavedData {
    public static final int CHANNELS = 16;
    private final Map<Integer, Map<Long, Integer>> tx = new HashMap<>();
    private final Map<Integer, Set<Long>> rx = new HashMap<>();

    public static WirelessData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(WirelessData::load, WirelessData::new, "snowsmc_wireless");
    }

    /** Senal del canal: la mas fuerte de todos sus emisores. */
    public int power(int ch) {
        Map<Long, Integer> m = tx.get(ch);
        int p = 0;
        if (m != null) for (int v : m.values()) p = Math.max(p, v);
        return p;
    }

    /** Apunta la senal de un emisor; devuelve true si cambia la del canal. */
    public boolean setTx(int ch, BlockPos pos, int signal) {
        int before = power(ch);
        Map<Long, Integer> m = tx.computeIfAbsent(ch, k -> new HashMap<>());
        Integer old = m.put(pos.asLong(), signal);
        if (old == null || old != signal) setDirty();
        return power(ch) != before;
    }

    public boolean removeTx(int ch, BlockPos pos) {
        int before = power(ch);
        Map<Long, Integer> m = tx.get(ch);
        if (m != null && m.remove(pos.asLong()) != null) setDirty();
        return power(ch) != before;
    }

    public void addRx(int ch, BlockPos pos) {
        if (rx.computeIfAbsent(ch, k -> new HashSet<>()).add(pos.asLong())) setDirty();
    }

    public void removeRx(int ch, BlockPos pos) {
        Set<Long> s = rx.get(ch);
        if (s != null && s.remove(pos.asLong())) setDirty();
    }

    public Set<Long> receivers(int ch) {
        return rx.getOrDefault(ch, Set.of());
    }

    public static WirelessData load(CompoundTag tag) {
        WirelessData d = new WirelessData();
        for (Tag t : tag.getList("tx", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.tx.computeIfAbsent(c.getInt("ch"), k -> new HashMap<>()).put(c.getLong("pos"), c.getInt("sig"));
        }
        for (Tag t : tag.getList("rx", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.rx.computeIfAbsent(c.getInt("ch"), k -> new HashSet<>()).add(c.getLong("pos"));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag t = new ListTag();
        tx.forEach((ch, m) -> m.forEach((pos, sig) -> {
            CompoundTag c = new CompoundTag();
            c.putInt("ch", ch);
            c.putLong("pos", pos);
            c.putInt("sig", sig);
            t.add(c);
        }));
        ListTag r = new ListTag();
        rx.forEach((ch, s) -> s.forEach(pos -> {
            CompoundTag c = new CompoundTag();
            c.putInt("ch", ch);
            c.putLong("pos", pos);
            r.add(c);
        }));
        tag.put("tx", t);
        tag.put("rx", r);
        return tag;
    }
}
