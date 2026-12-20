package com.questboard.quest;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

/**
 * @param target сколько нужно набрать (во внутренних единицах)
 * @param div    делитель для показа (для "играй с другом" тики -> минуты)
 * @param item   предмет для сдачи (только для DELIVER, иначе null)
 */
public record QuestDef(int id, QuestType type, String title, String rewardText,
                       int target, int div, Supplier<Item> item, Consumer<ServerPlayer> reward) {
}
