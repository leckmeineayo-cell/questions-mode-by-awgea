package com.questboard.client;

import com.questboard.QuestBoardMod;
import com.questboard.quest.QuestDef;
import com.questboard.quest.Sync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = QuestBoardMod.MODID, value = Dist.CLIENT)
public final class ClientForgeEvents {
    private ClientForgeEvents() {}

    /** Перехват служебного сообщения с состоянием заданий. */
    @SubscribeEvent
    public static void onChat(ClientChatReceivedEvent e) {
        String s = e.getMessage().getString();
        if (s.startsWith(Sync.PREFIX)) {
            e.setCanceled(true);
            ClientQuests.parse(s.substring(Sync.PREFIX.length()));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientQuests.reset();
    }

    public static void openQuestMenu() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.connection.sendCommand("quests");
    }

    /** Кнопка «Задания» в окне инвентаря. */
    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post e) {
        if (e.getScreen() instanceof InventoryScreen inv) {
            e.addListener(Button.builder(Component.literal("Задания"), b -> openQuestMenu())
                    .bounds(inv.width - 78, 6, 72, 18).build());
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        while (ClientModEvents.OPEN_KEY.consumeClick()) {
            if (mc.player != null && mc.screen == null) openQuestMenu();
        }
    }

    /** Панель заданий в правом верхнем углу. */
    @SubscribeEvent
    public static void onHud(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null || !ClientQuests.received) return;

        GuiGraphics g = e.getGuiGraphics();
        Font font = mc.font;

        int width = font.width("Задания");
        for (int i = 0; i < 3; i++) {
            width = Math.max(width, font.width(ClientQuests.titleLine(i)));
            width = Math.max(width, font.width(ClientQuests.infoLine(i)));
        }
        int w = width + 10;
        int h = 16 + 3 * 25;
        int x = e.getWindow().getGuiScaledWidth() - w - 4;
        int y = 4;

        g.fill(x, y, x + w, y + h, 0x90000000);
        g.drawString(font, "Задания", x + 5, y + 4, 0xFFFFD700, true);

        int yy = y + 16;
        for (int i = 0; i < 3; i++) {
            QuestDef d = ClientQuests.def(i);
            g.drawString(font, ClientQuests.titleLine(i), x + 5, yy, d != null ? 0xFFFFFFFF : 0xFF999999, true);
            g.drawString(font, ClientQuests.infoLine(i), x + 5, yy + 10, d != null ? 0xFF7CFC7C : 0xFFFFAA55, true);
            yy += 25;
        }
    }
}
