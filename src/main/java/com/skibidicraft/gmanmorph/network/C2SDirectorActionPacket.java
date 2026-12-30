package com.skibidicraft.gmanmorph.network;

import com.skibidicraft.gmanmorph.battle.BattleSetup;
import com.skibidicraft.gmanmorph.battle.TitanBattleManager;
import com.skibidicraft.gmanmorph.invasion.InvasionManager;
import com.skibidicraft.gmanmorph.invasion.WorldSiegeManager;
import com.skibidicraft.gmanmorph.portal.CityHQBuilder;
import com.skibidicraft.gmanmorph.portal.CityPortalManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SDirectorActionPacket {
    public enum Action {
        START_INVASION,
        STOP_INVASION,
        START_BATTLE,
        RANDOM_BATTLE,
        CLEAR_BATTLES,
        BUILD_HQ,
        CLEAR_WILD_MOBS,
        TOGGLE_WILD_SPAWNS,
        SIEGE_START,
        SIEGE_TOTAL_WAR,
        SIEGE_CLEAR,
        SIEGE_RESTORE,
        SIEGE_TOGGLE_PLAYER,
        SIEGE_TOGGLE_BLOCKS,
        SIEGE_TOGGLE_REINFORCE,
        SIEGE_BOMBARD,
        SIEGE_MOVE_ANCHOR,
        SIEGE_SYNC,
        SETUP_RED, SETUP_BLUE, SETUP_START, SETUP_PAUSE, SETUP_UNDO, SETUP_CLEAR, SETUP_SYNC
    }

    private final Action action;
    private final String arg;

    public C2SDirectorActionPacket(Action action, String arg) {
        this.action = action;
        this.arg = arg == null ? "" : arg;
    }

    public C2SDirectorActionPacket(Action action) {
        this(action, "");
    }

    public static void encode(C2SDirectorActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeUtf(msg.arg, 64);
    }

    public static C2SDirectorActionPacket decode(FriendlyByteBuf buf) {
        return new C2SDirectorActionPacket(buf.readEnum(Action.class), buf.readUtf(64));
    }

    public static void handle(C2SDirectorActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null || !(sp.level() instanceof ServerLevel sl)) return;
            switch (msg.action) {
                case START_INVASION -> InvasionManager.startInvasion(sp, InvasionManager.Side.byId(msg.arg));
                case STOP_INVASION -> InvasionManager.stopInvasion(sl, sp);
                case START_BATTLE -> {
                    try {
                        int idx = Integer.parseInt(msg.arg);
                        TitanBattleManager.startPreset(sp, idx);
                    } catch (NumberFormatException ignored) {}
                }
                case RANDOM_BATTLE -> TitanBattleManager.startRandomBattle(sp);
                case CLEAR_BATTLES -> TitanBattleManager.clearBattleUnits(sl, sp.position(), 160.0, sp);
                case BUILD_HQ -> CityHQBuilder.buildNearPlayer(sp);
                case CLEAR_WILD_MOBS -> CityPortalManager.clearWildSkibidiMobs(sp);
                case TOGGLE_WILD_SPAWNS -> CityPortalManager.toggleWildSpawns(sp);
                case SIEGE_START -> {
                    WorldSiegeManager.SiegeFaction f = WorldSiegeManager.SiegeFaction.byId(msg.arg);
                    if (f != null) WorldSiegeManager.startFactionSiege(sp, f);
                }
                case SIEGE_TOTAL_WAR -> WorldSiegeManager.startTotalWar(sp);
                case SIEGE_CLEAR -> WorldSiegeManager.clearAllSieges(sp);
                case SIEGE_RESTORE -> WorldSiegeManager.restoreWorld(sp);
                case SIEGE_TOGGLE_PLAYER -> WorldSiegeManager.toggleIgnorePlayer(sp);
                case SIEGE_TOGGLE_BLOCKS -> WorldSiegeManager.toggleBreakWorld(sp);
                case SIEGE_TOGGLE_REINFORCE -> WorldSiegeManager.toggleReinforcements(sp);
                case SIEGE_BOMBARD -> WorldSiegeManager.triggerBombardment(sp);
                case SIEGE_MOVE_ANCHOR -> WorldSiegeManager.moveAnchorNearPlayer(sp);
                case SIEGE_SYNC -> WorldSiegeManager.syncTo(sp);
                case SETUP_RED -> BattleSetup.select(sp, BattleSetup.RED);
                case SETUP_BLUE -> BattleSetup.select(sp, BattleSetup.BLUE);
                case SETUP_START -> BattleSetup.start(sp);
                case SETUP_PAUSE -> BattleSetup.pause(sp);
                case SETUP_UNDO -> BattleSetup.undo(sp);
                case SETUP_CLEAR -> BattleSetup.clear(sp);
                case SETUP_SYNC -> BattleSetup.sync(sp);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
