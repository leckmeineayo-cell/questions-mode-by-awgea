package com.questboard.quest;

import static com.questboard.quest.QuestType.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;

/** Список всех заданий. Здесь меняются тексты, количества и награды. */
public final class Quests {
    public static final List<QuestDef> ALL = new ArrayList<>();
    private static final Map<Integer, QuestDef> BY_ID = new HashMap<>();

    private static void add(int id, QuestType type, String title, String reward, int target, int div,
                            Supplier<Item> item, Consumer<ServerPlayer> give) {
        QuestDef d = new QuestDef(id, type, title, reward, target, div, item, give);
        ALL.add(d);
        BY_ID.put(id, d);
    }

    public static QuestDef byId(int id) {
        return BY_ID.get(id);
    }

    static {
        add(1, DELIVER, "Сдай 64 земли в ячейку", "2 железных слитка", 64, 1, () -> Items.DIRT,
                p -> Rewards.give(p, new ItemStack(Items.IRON_INGOT, 2)));

        add(2, BREAK, "Сломай 75 блоков (не свои)", "3 уровня опыта", 75, 1, null,
                p -> p.giveExperienceLevels(3));

        add(3, RUN, "Пробеги 5000 блоков", "Зелье скорости", 5000, 1, null,
                p -> Rewards.give(p, PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.SWIFTNESS)));

        add(4, TRADE, "Поторгуйся с жителем 5 раз", "5 изумрудов", 5, 1, null,
                p -> Rewards.give(p, new ItemStack(Items.EMERALD, 5)));

        add(5, DELIVER, "Сдай 5 алмазов в ячейку", "2 уровня и 10 изумрудов", 5, 1, () -> Items.DIAMOND,
                p -> {
                    p.giveExperienceLevels(2);
                    Rewards.give(p, new ItemStack(Items.EMERALD, 10));
                });

        add(6, DELIVER, "Сдай 32 печи в ячейку", "5 блоков угля", 32, 1, () -> Items.FURNACE,
                p -> Rewards.give(p, new ItemStack(Items.COAL_BLOCK, 5)));

        add(7, KILL, "Убей 100 монстров", "3 алмаза, 3 ур., 1 изумруд", 100, 1, null,
                p -> {
                    Rewards.give(p, new ItemStack(Items.DIAMOND, 3));
                    p.giveExperienceLevels(3);
                    Rewards.give(p, new ItemStack(Items.EMERALD, 1));
                });

        add(8, DELIVER, "Сдай 64 камня в ячейку", "Кирка: Неразр. I, Эфф. II", 64, 1, () -> Items.STONE,
                Rewards::pickaxe);

        add(9, FALL, "Выживи, упав на 100 блоков", "Алмаз и 1 уровень", 1, 1, null,
                p -> {
                    Rewards.give(p, new ItemStack(Items.DIAMOND, 1));
                    p.giveExperienceLevels(1);
                });

        add(10, DELIVER, "Сдай золотой блок в ячейку", "Алмаз, железо, 10 угля", 1, 1, () -> Items.GOLD_BLOCK,
                p -> {
                    Rewards.give(p, new ItemStack(Items.DIAMOND, 1));
                    Rewards.give(p, new ItemStack(Items.IRON_INGOT, 1));
                    Rewards.give(p, new ItemStack(Items.COAL, 10));
                });

        add(11, STICKS, "Потрать 450 палок в крафте", "128 досок разных деревьев", 450, 1, null,
                Rewards::planks);

        add(12, FRIEND, "Играй с другом 15 минут", "Алмаз «дружба по сети»", 15 * 60 * 20, 1200, null,
                p -> Rewards.give(p, Rewards.friendDiamond()));
    }

    private Quests() {}
}
