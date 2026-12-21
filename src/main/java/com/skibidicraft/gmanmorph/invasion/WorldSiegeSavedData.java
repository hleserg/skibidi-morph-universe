package com.skibidicraft.gmanmorph.invasion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class WorldSiegeSavedData extends SavedData {
    private static final String NAME = "gman_morph_siege_snapshot";
    public static final int MAX_BLOCKS = 140_000;

    private final LinkedHashMap<BlockPos, BlockState> blocks = new LinkedHashMap<>();

    public static WorldSiegeSavedData get(ServerLevel sl) {
        return sl.getDataStorage().computeIfAbsent(
                tag -> load(sl, tag),
                WorldSiegeSavedData::new,
                NAME
        );
    }

    public boolean record(BlockPos pos, BlockState state) {
        if (blocks.size() >= MAX_BLOCKS) return false;
        BlockPos imm = pos.immutable();
        if (!blocks.containsKey(imm)) {
            blocks.put(imm, state);
            setDirty();
            return true;
        }
        return false;
    }

    public int size() {
        return blocks.size();
    }

    public LinkedHashMap<BlockPos, BlockState> takeAll() {
        LinkedHashMap<BlockPos, BlockState> copy = new LinkedHashMap<>(blocks);
        if (!blocks.isEmpty()) {
            blocks.clear();
            setDirty();
        }
        return copy;
    }

    public static WorldSiegeSavedData load(ServerLevel sl, CompoundTag tag) {
        WorldSiegeSavedData d = new WorldSiegeSavedData();
        if (!tag.contains("palette", Tag.TAG_LIST)
                || !tag.contains("pos", Tag.TAG_LONG_ARRAY)
                || !tag.contains("idx", Tag.TAG_INT_ARRAY)) {
            return d;
        }
        HolderGetter<Block> getter = sl.holderLookup(Registries.BLOCK);
        ListTag pt = tag.getList("palette", Tag.TAG_COMPOUND);
        List<BlockState> palette = new ArrayList<>(pt.size());
        for (int i = 0; i < pt.size(); i++) {
            palette.add(NbtUtils.readBlockState(getter, pt.getCompound(i)));
        }
        long[] posArr = tag.getLongArray("pos");
        int[] idxArr = tag.getIntArray("idx");
        int count = Math.min(posArr.length, idxArr.length);
        count = Math.min(count, MAX_BLOCKS);
        for (int i = 0; i < count; i++) {
            int pi = idxArr[i];
            if (pi >= 0 && pi < palette.size()) {
                d.blocks.put(BlockPos.of(posArr[i]), palette.get(pi));
            }
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        Map<BlockState, Integer> palMap = new HashMap<>();
        ListTag pt = new ListTag();
        int n = blocks.size();
        long[] posArr = new long[n];
        int[] idxArr = new int[n];
        int i = 0;
        for (Map.Entry<BlockPos, BlockState> e : blocks.entrySet()) {
            BlockState st = e.getValue();
            Integer pi = palMap.get(st);
            if (pi == null) {
                pi = pt.size();
                palMap.put(st, pi);
                pt.add(NbtUtils.writeBlockState(st));
            }
            posArr[i] = e.getKey().asLong();
            idxArr[i] = pi;
            i++;
        }
        tag.put("palette", pt);
        tag.putLongArray("pos", posArr);
        tag.putIntArray("idx", idxArr);
        return tag;
    }
}
