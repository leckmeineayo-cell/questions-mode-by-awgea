package com.questboard;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(QuestBoardMod.MODID)
public class QuestBoardMod {
    public static final String MODID = "questboard";

    public QuestBoardMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModMenus.MENUS.register(bus);
    }
}
