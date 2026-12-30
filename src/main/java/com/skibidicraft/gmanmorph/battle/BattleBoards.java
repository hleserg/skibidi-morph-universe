package com.skibidicraft.gmanmorph.battle;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** One roster per director and dimension. Unloading a chunk must not count as a defeat. */
final class BattleBoards extends SavedData {
    static final class Board {
        final UUID owner;
        final LinkedHashMap<UUID, Integer> pieces = new LinkedHashMap<>();
        int side;
        boolean fighting;

        Board(UUID owner) {
            this.owner = owner;
            side = BattleSetup.RED;
        }

        int count(int team) {
            return (int) pieces.values().stream().filter(n -> n == team).count();
        }
    }

    final Map<UUID, Board> boards = new HashMap<>();

    static BattleBoards get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(BattleBoards::load, BattleBoards::new, "gman_battle_boards");
    }

    @Override
    public CompoundTag save(CompoundTag root) {
        ListTag list = new ListTag();
        for (Board board : boards.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("owner", board.owner);
            entry.putInt("side", board.side);
            entry.putBoolean("fighting", board.fighting);
            ListTag pieces = new ListTag();
            board.pieces.forEach((id, side) -> {
                CompoundTag piece = new CompoundTag();
                piece.putUUID("id", id);
                piece.putInt("team", side);
                pieces.add(piece);
            });
            entry.put("pieces", pieces);
            list.add(entry);
        }
        root.put("boards", list);
        return root;
    }

    static BattleBoards load(CompoundTag root) {
        BattleBoards data = new BattleBoards();
        for (Tag item : root.getList("boards", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) item;
            Board board = new Board(entry.getUUID("owner"));
            board.side = entry.getInt("side");
            board.fighting = entry.getBoolean("fighting");
            for (Tag child : entry.getList("pieces", Tag.TAG_COMPOUND)) {
                CompoundTag piece = (CompoundTag) child;
                board.pieces.put(piece.getUUID("id"), piece.getInt("team"));
            }
            data.boards.put(board.owner, board);
        }
        return data;
    }
}
