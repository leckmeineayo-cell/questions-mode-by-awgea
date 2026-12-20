package com.questboard.client;

import com.questboard.quest.QuestDef;
import com.questboard.quest.Quests;

/** Копия состояния заданий на клиенте (приходит от сервера раз в секунду и при изменениях). */
public final class ClientQuests {
    public static final int[] ID = {-1, -1, -1};
    public static final int[] PROGRESS = new int[3];
    public static final int[] TIME = new int[3];
    public static final int[] CD = new int[3];
    public static boolean received = false;

    private ClientQuests() {}

    public static void parse(String payload) {
        String[] parts = payload.split(";");
        for (int i = 0; i < 3 && i < parts.length; i++) {
            String[] f = parts[i].split(",");
            if (f.length < 4) continue;
            try {
                ID[i] = Integer.parseInt(f[0]);
                PROGRESS[i] = Integer.parseInt(f[1]);
                TIME[i] = Integer.parseInt(f[2]);
                CD[i] = Integer.parseInt(f[3]);
            } catch (NumberFormatException ignored) {
            }
        }
        received = true;
    }

    public static void reset() {
        for (int i = 0; i < 3; i++) {
            ID[i] = -1; PROGRESS[i] = 0; TIME[i] = 0; CD[i] = 0;
        }
        received = false;
    }

    public static QuestDef def(int slot) {
        return ID[slot] < 0 ? null : Quests.byId(ID[slot]);
    }

    public static String progressText(int slot) {
        QuestDef d = def(slot);
        if (d == null) return "";
        return (PROGRESS[slot] / d.div()) + "/" + (d.target() / d.div());
    }

    public static String fmtTime(int ticks) {
        int s = Math.max(0, ticks / 20);
        int h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, sec) : String.format("%d:%02d", m, sec);
    }

    /** Первая строка слота: название задания или «пусто». */
    public static String titleLine(int slot) {
        QuestDef d = def(slot);
        return d != null ? d.title() : "Слот пуст";
    }

    /** Вторая строка слота: прогресс и время. */
    public static String infoLine(int slot) {
        QuestDef d = def(slot);
        if (d == null) return "Новое задание через " + fmtTime(CD[slot]);
        return progressText(slot) + " · осталось " + fmtTime(TIME[slot]);
    }
}
