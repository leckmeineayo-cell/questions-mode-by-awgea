package com.questboard.quest;

/** Все времена в тиках (20 тиков = 1 секунда). Считаются только пока игрок онлайн. */
public final class QuestConfig {
    public static final int SLOTS = 3;
    /** Через сколько невыполненное задание исчезает: 2 часа. */
    public static final int EXPIRE_TICKS = 2 * 60 * 60 * 20;
    /** Пауза до нового задания после выполнения: 1 час. */
    public static final int COMPLETE_COOLDOWN = 60 * 60 * 20;
    /** Пауза до нового задания после истечения: 15 минут. */
    public static final int EXPIRED_COOLDOWN = 15 * 60 * 20;

    private QuestConfig() {}
}
