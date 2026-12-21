package com.skibidicraft.gmanmorph.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PlayerBaseSavedData extends SavedData {
    private static final String NAME = "gman_morph_player_base";
    public static final int MAX_EXTRA_BLOCKS = 40_000;

    public boolean exists = false;
    public ResourceLocation dimId = Level.OVERWORLD.location();
    public BlockPos anchor = BlockPos.ZERO;
    public int minX, minY, minZ, maxX, maxY, maxZ;
    public int radius = 32;
    public boolean autoSave = true;

    public List<BlockState> palette = new ArrayList<>();
    public Map<BlockState, Integer> paletteIndex = new HashMap<>();
    public int[] data = new int[0];

    public final LinkedHashMap<BlockPos, BlockState> extraBlocks = new LinkedHashMap<>();
    public final Map<BlockPos, CompoundTag> blockEntities = new HashMap<>();

    public static PlayerBaseSavedData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(
                tag -> load(overworld, tag),
                PlayerBaseSavedData::new,
                NAME
        );
    }

    public int sizeX() { return Math.max(0, maxX - minX + 1); }
    public int sizeY() { return Math.max(0, maxY - minY + 1); }
    public int sizeZ() { return Math.max(0, maxZ - minZ + 1); }

    public int indexOf(int x, int y, int z) {
        int sx = sizeX();
        int sz = sizeZ();
        return (y - minY) * sx * sz + (z - minZ) * sx + (x - minX);
    }

    public void resetPalette() {
        palette.clear();
        paletteIndex.clear();
    }

    public int paletteId(BlockState st) {
        Integer existing = paletteIndex.get(st);
        if (existing != null) return existing;
        int id = palette.size();
        palette.add(st);
        paletteIndex.put(st, id);
        return id;
    }

    public boolean isInsidePrimary(BlockPos pos) {
        return exists
                && pos.getX() >= minX && pos.getX() <= maxX
                && pos.getY() >= minY && pos.getY() <= maxY
                && pos.getZ() >= minZ && pos.getZ() <= maxZ;
    }

    public boolean isInsideAutoExpand(BlockPos pos) {
        if (!exists) return false;
        int margin = Math.max(radius + 16, 48);
        return Math.abs(pos.getX() - anchor.getX()) <= margin
                && Math.abs(pos.getZ() - anchor.getZ()) <= margin
                && pos.getY() >= anchor.getY() - 24
                && pos.getY() <= anchor.getY() + 56;
    }

    public boolean putBlock(BlockPos pos, BlockState st) {
        if (isInsidePrimary(pos)) {
            int idx = indexOf(pos.getX(), pos.getY(), pos.getZ());
            if (idx >= 0 && idx < data.length) {
                int pid = paletteId(st);
                if (data[idx] != pid) {
                    data[idx] = pid;
                    setDirty();
                    return true;
                }
                return false;
            }
        }
        if (isInsideAutoExpand(pos)) {
            BlockPos imm = pos.immutable();
            if (!extraBlocks.containsKey(imm) && extraBlocks.size() >= MAX_EXTRA_BLOCKS) {
                return false;
            }
            BlockState prev = extraBlocks.put(imm, st);
            if (!st.equals(prev)) {
                setDirty();
                return true;
            }
        }
        return false;
    }

    public @Nullable BlockState getBlock(BlockPos pos) {
        if (isInsidePrimary(pos)) {
            int idx = indexOf(pos.getX(), pos.getY(), pos.getZ());
            if (idx >= 0 && idx < data.length) {
                int pid = data[idx];
                if (pid >= 0 && pid < palette.size()) return palette.get(pid);
            }
        }
        return extraBlocks.get(pos);
    }

    public static PlayerBaseSavedData load(ServerLevel overworld, CompoundTag tag) {
        PlayerBaseSavedData d = new PlayerBaseSavedData();
        d.exists = tag.getBoolean("exists");
        if (!d.exists) return d;

        ResourceLocation parsed = ResourceLocation.tryParse(tag.getString("dimId"));
        d.dimId = parsed != null ? parsed : Level.OVERWORLD.location();
        d.anchor = BlockPos.of(tag.getLong("anchor"));
        d.minX = tag.getInt("minX");
        d.minY = tag.getInt("minY");
        d.minZ = tag.getInt("minZ");
        d.maxX = tag.getInt("maxX");
        d.maxY = tag.getInt("maxY");
        d.maxZ = tag.getInt("maxZ");
        d.radius = Math.max(12, Math.min(48, tag.contains("radius") ? tag.getInt("radius") : 32));
        d.autoSave = !tag.contains("autoSave") || tag.getBoolean("autoSave");

        HolderGetter<Block> getter = overworld.holderLookup(Registries.BLOCK);
        if (tag.contains("palette", Tag.TAG_LIST)) {
            ListTag pt = tag.getList("palette", Tag.TAG_COMPOUND);
            d.resetPalette();
            for (int i = 0; i < pt.size(); i++) {
                BlockState st = NbtUtils.readBlockState(getter, pt.getCompound(i));
                d.palette.add(st);
                d.paletteIndex.putIfAbsent(st, i);
            }
        }

        if (tag.contains("data", Tag.TAG_INT_ARRAY)) {
            d.data = tag.getIntArray("data");
        }
        int expected = d.sizeX() * d.sizeY() * d.sizeZ();
        if (expected <= 0 || d.data.length != expected || d.palette.isEmpty()) {
            d.exists = false;
            d.data = new int[0];
            return d;
        }

        if (tag.contains("extraPos", Tag.TAG_LONG_ARRAY) && tag.contains("extraIdx", Tag.TAG_INT_ARRAY)) {
            long[] ep = tag.getLongArray("extraPos");
            int[] ei = tag.getIntArray("extraIdx");
            int cnt = Math.min(MAX_EXTRA_BLOCKS, Math.min(ep.length, ei.length));
            for (int i = 0; i < cnt; i++) {
                int pid = ei[i];
                if (pid >= 0 && pid < d.palette.size()) {
                    d.extraBlocks.put(BlockPos.of(ep[i]), d.palette.get(pid));
                }
            }
        }

        if (tag.contains("beList", Tag.TAG_LIST)) {
            ListTag bl = tag.getList("beList", Tag.TAG_COMPOUND);
            for (int i = 0; i < bl.size(); i++) {
                CompoundTag entry = bl.getCompound(i);
                if (entry.contains("p") && entry.contains("nbt", Tag.TAG_COMPOUND)) {
                    d.blockEntities.put(BlockPos.of(entry.getLong("p")), entry.getCompound("nbt").copy());
                }
            }
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("exists", exists);
        if (!exists) return tag;

        tag.putString("dimId", dimId.toString());
        tag.putLong("anchor", anchor.asLong());
        tag.putInt("minX", minX);
        tag.putInt("minY", minY);
        tag.putInt("minZ", minZ);
        tag.putInt("maxX", maxX);
        tag.putInt("maxY", maxY);
        tag.putInt("maxZ", maxZ);
        tag.putInt("radius", radius);
        tag.putBoolean("autoSave", autoSave);

        long[] ep = new long[extraBlocks.size()];
        int[] ei = new int[extraBlocks.size()];
        int idx = 0;
        for (Map.Entry<BlockPos, BlockState> e : extraBlocks.entrySet()) {
            ep[idx] = e.getKey().asLong();
            ei[idx] = paletteId(e.getValue());
            idx++;
        }

        ListTag pt = new ListTag();
        for (BlockState st : palette) {
            pt.add(NbtUtils.writeBlockState(st));
        }
        tag.put("palette", pt);
        tag.putIntArray("data", data);
        if (ep.length > 0) {
            tag.putLongArray("extraPos", ep);
            tag.putIntArray("extraIdx", ei);
        }

        ListTag bl = new ListTag();
        for (Map.Entry<BlockPos, CompoundTag> e : blockEntities.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("p", e.getKey().asLong());
            entry.put("nbt", e.getValue().copy());
            bl.add(entry);
        }
        tag.put("beList", bl);
        return tag;
    }
}
