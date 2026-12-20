package com.questboard;

import com.questboard.quest.PlacedBlocks;
import com.questboard.quest.PlayerQuests;
import com.questboard.quest.QuestType;
import com.questboard.quest.Sync;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.TradeWithVillagerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = QuestBoardMod.MODID)
public final class ServerEvents {
    private static final Map<UUID, Vec3> LAST_POS = new HashMap<>();
    private static final Map<UUID, Float> MAX_FALL = new HashMap<>();

    private ServerEvents() {}

    // ---------- главный тик ----------

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer sp)) return;

        PlayerQuests q = PlayerQuests.of(sp);
        q.ensureInit();
        q.tickTimers();

        trackRun(sp, q);
        trackFall(sp, q);
        if (q.hasActive(QuestType.FRIEND) && sp.getServer() != null && sp.getServer().getPlayerCount() >= 2) {
            q.addProgress(QuestType.FRIEND, 1);
        }

        if (sp.tickCount % 6000 == 0) PlacedBlocks.save(sp);
        if (q.consumeDirty() || sp.tickCount % 20 == 0) Sync.send(sp, q);
    }

    /** Бег: только пешком по земле (ходьба и бег), без транспорта и полёта. */
    private static void trackRun(ServerPlayer sp, PlayerQuests q) {
        Vec3 now = sp.position();
        Vec3 last = LAST_POS.put(sp.getUUID(), now);
        if (last == null || !q.hasActive(QuestType.RUN)) return;
        double d = Math.hypot(now.x - last.x, now.z - last.z);
        if (d > 0 && d < 1.5 && sp.onGround() && !sp.isPassenger()
                && !sp.getAbilities().flying && !sp.isSwimming()) {
            q.addProgress(QuestType.RUN, d);
        }
    }

    /** Падение: запоминаем максимальную дальность падения, при приземлении проверяем, что игрок жив. */
    private static void trackFall(ServerPlayer sp, PlayerQuests q) {
        if (!q.hasActive(QuestType.FALL)) {
            MAX_FALL.remove(sp.getUUID());
            return;
        }
        float fd = sp.fallDistance;
        if (fd > 0.5f) {
            MAX_FALL.merge(sp.getUUID(), fd, Math::max);
            return;
        }
        Float max = MAX_FALL.remove(sp.getUUID());
        if (max != null && max >= 100f && sp.isAlive() && sp.getHealth() > 0f) {
            q.addProgress(QuestType.FALL, 1);
        }
    }

    // ---------- блоки ----------

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) PlacedBlocks.add(sp, e.getPos());
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer sp)) return;
        if (PlacedBlocks.remove(sp, e.getPos())) return; // свой блок — не считается
        PlayerQuests.of(sp).addProgress(QuestType.BREAK, 1);
    }

    // ---------- убийства, торговля, крафт ----------

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer dead) {
            MAX_FALL.remove(dead.getUUID());
        }
        if (e.getSource().getEntity() instanceof ServerPlayer killer && e.getEntity() instanceof Enemy) {
            PlayerQuests.of(killer).addProgress(QuestType.KILL, 1);
        }
    }

    @SubscribeEvent
    public static void onTrade(TradeWithVillagerEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            PlayerQuests.of(sp).addProgress(QuestType.TRADE, 1);
        }
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        PlayerQuests q = PlayerQuests.of(sp);
        if (!q.hasActive(QuestType.STICKS)) return;
        Container grid = e.getInventory();
        int n = 0;
        for (int i = 0; i < grid.getContainerSize(); i++) {
            if (grid.getItem(i).is(Items.STICK)) n++;
        }
        if (n > 0) q.addProgress(QuestType.STICKS, n);
    }

    // ---------- вход / выход / смерть ----------

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            PlayerQuests q = PlayerQuests.of(sp);
            q.ensureInit();
            q.markDirty();
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            PlacedBlocks.forget(sp);
            LAST_POS.remove(sp.getUUID());
            MAX_FALL.remove(sp.getUUID());
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        CompoundTag old = e.getOriginal().getPersistentData();
        if (old.contains(PlayerQuests.KEY, Tag.TAG_COMPOUND)) {
            e.getEntity().getPersistentData().put(PlayerQuests.KEY, old.getCompound(PlayerQuests.KEY).copy());
        }
    }

    // ---------- команда /quests ----------

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("quests").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            p.openMenu(new SimpleMenuProvider(
                    (id, inv, player) -> new QuestMenu(id, inv), Component.literal("Задания")));
            return 1;
        }));
    }
}
