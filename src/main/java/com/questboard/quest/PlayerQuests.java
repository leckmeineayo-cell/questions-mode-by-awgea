package com.questboard.quest;

import static com.questboard.quest.QuestConfig.*;

import java.util.HashSet;
import java.util.List;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Состояние заданий игрока. Хранится в persistent data игрока (сохраняется вместе с ним). */
public final class PlayerQuests {
    public static final String KEY = "questboard";
    private static final Set<UUID> DIRTY = new HashSet<>();

    private final ServerPlayer player;
    private final CompoundTag root;

    private PlayerQuests(ServerPlayer player) {
        this.player = player;
        this.root = root(player);
    }

    public static PlayerQuests of(ServerPlayer p) {
        return new PlayerQuests(p);
    }

    public static CompoundTag root(ServerPlayer p) {
        CompoundTag pd = p.getPersistentData();
        if (!pd.contains(KEY, Tag.TAG_COMPOUND)) pd.put(KEY, new CompoundTag());
        return pd.getCompound(KEY);
    }

    public boolean initialized() {
        return root.contains("slots", Tag.TAG_LIST);
    }

    public void ensureInit() {
        if (initialized()) return;
        ListTag list = new ListTag();
        for (int i = 0; i < SLOTS; i++) {
            CompoundTag t = new CompoundTag();
            t.putInt("id", -1);
            t.putInt("cd", 0);
            list.add(t);
        }
        root.put("slots", list);
        player.sendSystemMessage(Component.literal(
                "Тебе доступны задания (справа сверху). Сдача предметов: кнопка «Задания» в инвентаре, клавиша J или /quests.")
                .withStyle(ChatFormatting.GOLD));
        markDirty();
    }

    private CompoundTag slot(int i) {
        return root.getList("slots", Tag.TAG_COMPOUND).getCompound(i);
    }

    public int id(int i) { return slot(i).getInt("id"); }
    public int progress(int i) { return (int) slot(i).getDouble("progress"); }
    public int time(int i) { return slot(i).getInt("time"); }
    public int cooldown(int i) { return slot(i).getInt("cd"); }

    public QuestDef def(int i) {
        int id = id(i);
        return id < 0 ? null : Quests.byId(id);
    }

    public boolean hasActive(QuestType type) {
        return findSlot(type) >= 0;
    }

    public int findSlot(QuestType type) {
        if (!initialized()) return -1;
        for (int i = 0; i < SLOTS; i++) {
            QuestDef d = def(i);
            if (d != null && d.type() == type) return i;
        }
        return -1;
    }

    // ---------- таймеры ----------

    public void tickTimers() {
        if (!initialized()) return;
        for (int i = 0; i < SLOTS; i++) {
            CompoundTag t = slot(i);
            QuestDef d = def(i);
            if (d != null) {
                int left = t.getInt("time") - 1;
                if (left <= 0) {
                    clear(i, EXPIRED_COOLDOWN);
                    player.sendSystemMessage(Component.literal(
                            "Задание «" + d.title() + "» истекло. Новое появится через 15 минут.")
                            .withStyle(ChatFormatting.RED));
                } else {
                    t.putInt("time", left);
                }
            } else {
                if (t.getInt("id") >= 0) { // задание из старой версии мода
                    t.putInt("id", -1);
                    t.putInt("cd", 0);
                }
                int cd = t.getInt("cd") - 1;
                if (cd <= 0) assignNew(i); else t.putInt("cd", cd);
            }
        }
    }

    private void assignNew(int i) {
        Set<Integer> used = new HashSet<>();
        for (int j = 0; j < SLOTS; j++) {
            if (j != i && id(j) >= 0) used.add(id(j));
        }
        List<QuestDef> pool = new ArrayList<>();
        for (QuestDef d : Quests.ALL) {
            if (!used.contains(d.id())) pool.add(d);
        }
        if (pool.isEmpty()) return;
        QuestDef d = pool.get(player.getRandom().nextInt(pool.size()));
        CompoundTag t = slot(i);
        t.putInt("id", d.id());
        t.putDouble("progress", 0);
        t.putInt("time", EXPIRE_TICKS);
        t.putInt("cd", 0);
        player.sendSystemMessage(Component.literal("Новое задание: " + d.title() + " (награда: " + d.rewardText() + ")")
                .withStyle(ChatFormatting.YELLOW));
        markDirty();
    }

    public void clear(int i, int cooldownTicks) {
        CompoundTag t = slot(i);
        t.putInt("id", -1);
        t.putDouble("progress", 0);
        t.putInt("time", 0);
        t.putInt("cd", cooldownTicks);
        markDirty();
    }

    // ---------- прогресс ----------

    public void addProgress(QuestType type, double amount) {
        if (!initialized()) return;
        for (int i = 0; i < SLOTS; i++) {
            QuestDef d = def(i);
            if (d == null || d.type() != type) continue;
            CompoundTag t = slot(i);
            double old = t.getDouble("progress");
            double now = old + amount;
            t.putDouble("progress", now);
            if (now >= d.target()) {
                complete(i, true);
            } else if (type != QuestType.RUN && type != QuestType.FRIEND
                    && (int) (now / d.div()) != (int) (old / d.div())) {
                markDirty();
            }
        }
    }

    /** Забирает из стопки нужные предметы для активных заданий-сдач. true, если что-то забрано. */
    public boolean deliver(ItemStack stack) {
        if (!initialized() || stack.isEmpty()) return false;
        for (int i = 0; i < SLOTS; i++) {
            QuestDef d = def(i);
            if (d == null || d.type() != QuestType.DELIVER || d.item() == null) continue;
            if (!stack.is(d.item().get())) continue;
            CompoundTag t = slot(i);
            int need = d.target() - (int) t.getDouble("progress");
            int take = Math.min(need, stack.getCount());
            if (take <= 0) continue;
            stack.shrink(take);
            t.putDouble("progress", t.getDouble("progress") + take);
            if (t.getDouble("progress") >= d.target()) complete(i, true); else markDirty();
            return true;
        }
        return false;
    }

    public void complete(int i, boolean propagate) {
        QuestDef d = def(i);
        if (d == null) return;
        d.reward().accept(player);
        clear(i, COMPLETE_COOLDOWN);
        player.sendSystemMessage(Component.literal(
                "Задание выполнено: " + d.title() + ". Награда: " + d.rewardText()
                        + ". Новое появится через 1 час.").withStyle(ChatFormatting.GREEN));
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS, 1.0f, 1.0f);
        if (propagate && d.type() == QuestType.FRIEND) Rewards.rewardFriend(player);
    }

    // ---------- синхронизация ----------

    public void markDirty() { DIRTY.add(player.getUUID()); }

    public boolean consumeDirty() { return DIRTY.remove(player.getUUID()); }

    public String encode() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < SLOTS; i++) {
            sb.append(id(i)).append(',').append(progress(i)).append(',')
              .append(time(i)).append(',').append(cooldown(i)).append(';');
        }
        return sb.toString();
    }
}
