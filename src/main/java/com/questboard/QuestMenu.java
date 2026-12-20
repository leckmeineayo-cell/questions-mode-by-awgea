package com.questboard;

import com.questboard.quest.PlayerQuests;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Окно заданий: одна ячейка сдачи + инвентарь игрока. */
public class QuestMenu extends AbstractContainerMenu {
    public static final int WIDTH = 176;
    public static final int HEIGHT = 232;
    public static final int SLOT_X = 8;
    public static final int SLOT_Y = 118;

    private final Container box = new SimpleContainer(1);
    private final Player player;

    public QuestMenu(int id, Inventory inv) {
        super(ModMenus.QUEST.get(), id);
        this.player = inv.player;

        addSlot(new Slot(box, 0, SLOT_X, SLOT_Y));

        int invY = HEIGHT - 82;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, invY + r * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlot(new Slot(inv, c, 8 + c * 18, invY + 58));
        }
    }

    @Override
    public void broadcastChanges() {
        if (player instanceof ServerPlayer sp) {
            ItemStack stack = box.getItem(0);
            if (!stack.isEmpty()) {
                PlayerQuests q = PlayerQuests.of(sp);
                if (q.deliver(stack)) {
                    if (stack.isEmpty()) box.setItem(0, ItemStack.EMPTY);
                    box.setChanged();
                }
            }
        }
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index == 0) {
                if (!moveItemStackTo(stack, 1, this.slots.size(), true)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(stack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) {
            clearContainer(player, box); // вернуть то, что не сдалось
        }
    }
}
