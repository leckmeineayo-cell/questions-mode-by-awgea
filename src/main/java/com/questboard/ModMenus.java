package com.questboard;

import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, QuestBoardMod.MODID);

    public static final RegistryObject<MenuType<QuestMenu>> QUEST =
            MENUS.register("quest", () -> new MenuType<>(QuestMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private ModMenus() {}
}
