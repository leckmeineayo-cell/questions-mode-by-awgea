package com.questboard.quest;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** Запоминает блоки, которые поставил игрок (последние 3000 на измерение), чтобы они не шли в зачёт. */
public final class PlacedBlocks {
    private static final int MAX_PER_DIM = 3000;
    private static final Map<UUID, Map<String, LinkedHashSet<Long>>> DATA = new HashMap<>();

    private PlacedBlocks() {}

    private static String dim(ServerPlayer p) {
        return p.level().dimension().location().toString();
    }

    private static Map<String, LinkedHashSet<Long>> data(ServerPlayer p) {
        return DATA.computeIfAbsent(p.getUUID(), u -> load(p));
    }

    private static Map<String, LinkedHashSet<Long>> load(ServerPlayer p) {
        Map<String, LinkedHashSet<Long>> m = new HashMap<>();
        CompoundTag c = PlayerQuests.root(p).getCompound("placed");
        for (String k : c.getAllKeys()) {
            LinkedHashSet<Long> s = new LinkedHashSet<>();
            for (long l : c.getLongArray(k)) s.add(l);
            m.put(k, s);
        }
        return m;
    }

    public static void add(ServerPlayer p, BlockPos pos) {
        LinkedHashSet<Long> s = data(p).computeIfAbsent(dim(p), k -> new LinkedHashSet<>());
        s.add(pos.asLong());
        if (s.size() > MAX_PER_DIM) {
            Iterator<Long> it = s.iterator();
            it.next();
            it.remove();
        }
    }

    /** true, если этот блок ставил сам игрок (и убирает его из памяти). */
    public static boolean remove(ServerPlayer p, BlockPos pos) {
        LinkedHashSet<Long> s = data(p).get(dim(p));
        return s != null && s.remove(pos.asLong());
    }

    public static void save(ServerPlayer p) {
        Map<String, LinkedHashSet<Long>> m = DATA.get(p.getUUID());
        if (m == null) return;
        CompoundTag c = new CompoundTag();
        for (Map.Entry<String, LinkedHashSet<Long>> e : m.entrySet()) {
            c.putLongArray(e.getKey(), e.getValue().stream().mapToLong(Long::longValue).toArray());
        }
        PlayerQuests.root(p).put("placed", c);
    }

    public static void forget(ServerPlayer p) {
        save(p);
        DATA.remove(p.getUUID());
    }
}
