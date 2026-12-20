package com.questboard.quest;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Синхронизация сервер -> клиент без собственного пакета:
 * сервер шлёт системное сообщение с меткой, клиентская часть мода его перехватывает и не показывает.
 */
public final class Sync {
    public static final String PREFIX = "@@QB@@";

    private Sync() {}

    public static void send(ServerPlayer sp, PlayerQuests q) {
        sp.sendSystemMessage(Component.literal(PREFIX + q.encode()));
    }
}
