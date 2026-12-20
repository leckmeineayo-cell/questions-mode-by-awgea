package com.questboard.quest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

public final class Rewards {
    private Rewards() {}

    public static void give(ServerPlayer p, ItemStack s) {
        if (s.isEmpty()) return;
        p.getInventory().add(s);
        if (!s.isEmpty()) p.drop(s, false);
    }

    public static ItemStack friendDiamond() {
        ItemStack d = new ItemStack(Items.DIAMOND);
        d.setHoverName(Component.literal("дружба по сети")
                .withStyle(Style.EMPTY.withColor(ChatFormatting.LIGHT_PURPLE).withItalic(false)));
        return d;
    }

    /** 128 досок: 4 случайных разных вида дерева по 32. */
    public static void planks(ServerPlayer p) {
        List<Item> all = new ArrayList<>(List.of(
                Items.OAK_PLANKS, Items.SPRUCE_PLANKS, Items.BIRCH_PLANKS, Items.JUNGLE_PLANKS,
                Items.ACACIA_PLANKS, Items.DARK_OAK_PLANKS, Items.MANGROVE_PLANKS,
                Items.CHERRY_PLANKS, Items.BAMBOO_PLANKS));
        Collections.shuffle(all, new Random(p.getRandom().nextLong()));
        for (int i = 0; i < 4; i++) give(p, new ItemStack(all.get(i), 32));
    }

    /** Железная кирка: Неразрушимость I, Эффективность II, половина прочности. */
    public static void pickaxe(ServerPlayer p) {
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.enchant(Enchantments.UNBREAKING, 1);
        pick.enchant(Enchantments.BLOCK_EFFICIENCY, 2);
        pick.setDamageValue(pick.getMaxDamage() / 2);
        give(p, pick);
    }

    /** Второй игрок тоже получает алмаз «дружба по сети». */
    public static void rewardFriend(ServerPlayer sp) {
        if (sp.getServer() == null) return;
        List<ServerPlayer> others = new ArrayList<>();
        for (ServerPlayer o : sp.getServer().getPlayerList().getPlayers()) {
            if (o != sp) others.add(o);
        }
        if (others.isEmpty()) return;
        ServerPlayer friend = others.get(sp.getRandom().nextInt(others.size()));
        PlayerQuests fq = PlayerQuests.of(friend);
        int slot = fq.findSlot(QuestType.FRIEND);
        if (slot >= 0) {
            fq.complete(slot, false); // выдаст алмаз сам
        } else {
            give(friend, friendDiamond());
            friend.sendSystemMessage(Component.literal(
                    "Ты играл с " + sp.getGameProfile().getName() + " — получен алмаз «дружба по сети»!")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
