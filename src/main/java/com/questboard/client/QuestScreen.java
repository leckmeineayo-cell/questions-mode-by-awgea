package com.questboard.client;

import com.questboard.QuestMenu;
import com.questboard.quest.QuestDef;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class QuestScreen extends AbstractContainerScreen<QuestMenu> {

    public QuestScreen(QuestMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = QuestMenu.WIDTH;
        this.imageHeight = QuestMenu.HEIGHT;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        Font font = this.font;

        // панель
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF000000);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC6C6C6);

        // фон слотов
        for (Slot s : this.menu.slots) {
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, 0xFF373737);
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF8B8B8B);
        }

        // задания
        for (int i = 0; i < 3; i++) {
            int by = y + 18 + i * 32;
            QuestDef d = ClientQuests.def(i);
            g.drawString(font, font.plainSubstrByWidth(ClientQuests.titleLine(i), 160), x + 8, by,
                    d != null ? 0xFF1A1A66 : 0xFF666666, false);
            if (d != null) {
                g.drawString(font, font.plainSubstrByWidth("Награда: " + d.rewardText(), 160), x + 8, by + 10,
                        0xFF444444, false);
            }
            g.drawString(font, font.plainSubstrByWidth(ClientQuests.infoLine(i), 160), x + 8, by + 20,
                    d != null ? 0xFF006600 : 0xFF884400, false);
        }

        g.drawString(font, "Ячейка сдачи предметов", x + QuestMenu.SLOT_X + 24, y + QuestMenu.SLOT_Y + 5,
                0xFF202020, false);
    }
}
