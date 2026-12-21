package com.skibidicraft.gmanmorph.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

public class CityPortalSavedData extends SavedData {
    private static final String NAME = "gman_morph_city_portals";

    public static final class LandmarkRecord {
        public BlockPos pos;
        public boolean inCity;
        public int resetGen;

        public LandmarkRecord(BlockPos pos, boolean inCity, int resetGen) {
            this.pos = pos;
            this.inCity = inCity;
            this.resetGen = resetGen;
        }
    }

    @Nullable public BlockPos overworldPortal;
    @Nullable public BlockPos overworldHq;
    @Nullable public BlockPos cityPortal;
    @Nullable public BlockPos cityHq;
    @Nullable public BlockPos standaloneHqPos;
    @Nullable public BlockPos alphaBase;
    public boolean alphaInCity;
    public boolean announcedAlpha;
    public int alphaVersion;
    public int alphaResetGen;
    public boolean announcedToPlayer;
    public boolean overworldTerminalBuilt;
    public boolean cityHqBuilt;
    public boolean standaloneHqBuilt;
    public int hqVersion;
    public boolean disableWildSpawns;
    public final Map<String, LandmarkRecord> landmarks = new LinkedHashMap<>();

    public static CityPortalSavedData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(
                CityPortalSavedData::load,
                CityPortalSavedData::new,
                NAME
        );
    }

    public static CityPortalSavedData load(CompoundTag tag) {
        CityPortalSavedData d = new CityPortalSavedData();
        if (tag.contains("overworldPortal")) {
            d.overworldPortal = BlockPos.of(tag.getLong("overworldPortal"));
        }
        if (tag.contains("overworldHq")) {
            d.overworldHq = BlockPos.of(tag.getLong("overworldHq"));
        }
        if (tag.contains("cityPortal")) {
            d.cityPortal = BlockPos.of(tag.getLong("cityPortal"));
        }
        if (tag.contains("cityHq")) {
            d.cityHq = BlockPos.of(tag.getLong("cityHq"));
        }
        if (tag.contains("standaloneHqPos")) {
            d.standaloneHqPos = BlockPos.of(tag.getLong("standaloneHqPos"));
        }
        if (tag.contains("alphaBase")) {
            d.alphaBase = BlockPos.of(tag.getLong("alphaBase"));
        }
        d.alphaInCity = tag.getBoolean("alphaInCity");
        d.announcedAlpha = tag.getBoolean("announcedAlpha");
        d.alphaVersion = tag.getInt("alphaVersion");
        d.alphaResetGen = tag.getInt("alphaResetGen");
        d.announcedToPlayer = tag.getBoolean("announcedToPlayer");
        d.overworldTerminalBuilt = tag.getBoolean("overworldTerminalBuilt");
        d.cityHqBuilt = tag.getBoolean("cityHqBuilt");
        d.standaloneHqBuilt = tag.getBoolean("standaloneHqBuilt");
        d.hqVersion = tag.getInt("hqVersion");
        d.disableWildSpawns = tag.getBoolean("disableWildSpawns");
        if (tag.contains("landmarks")) {
            CompoundTag ltag = tag.getCompound("landmarks");
            for (String key : ltag.getAllKeys()) {
                CompoundTag entry = ltag.getCompound(key);
                if (entry.contains("pos")) {
                    d.landmarks.put(key, new LandmarkRecord(
                            BlockPos.of(entry.getLong("pos")),
                            entry.getBoolean("inCity"),
                            entry.getInt("resetGen")
                    ));
                }
            }
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (overworldPortal != null) {
            tag.putLong("overworldPortal", overworldPortal.asLong());
        }
        if (overworldHq != null) {
            tag.putLong("overworldHq", overworldHq.asLong());
        }
        if (cityPortal != null) {
            tag.putLong("cityPortal", cityPortal.asLong());
        }
        if (cityHq != null) {
            tag.putLong("cityHq", cityHq.asLong());
        }
        if (standaloneHqPos != null) {
            tag.putLong("standaloneHqPos", standaloneHqPos.asLong());
        }
        if (alphaBase != null) {
            tag.putLong("alphaBase", alphaBase.asLong());
        }
        tag.putBoolean("alphaInCity", alphaInCity);
        tag.putBoolean("announcedAlpha", announcedAlpha);
        tag.putInt("alphaVersion", alphaVersion);
        tag.putInt("alphaResetGen", alphaResetGen);
        tag.putBoolean("announcedToPlayer", announcedToPlayer);
        tag.putBoolean("overworldTerminalBuilt", overworldTerminalBuilt);
        tag.putBoolean("cityHqBuilt", cityHqBuilt);
        tag.putBoolean("standaloneHqBuilt", standaloneHqBuilt);
        tag.putInt("hqVersion", hqVersion);
        tag.putBoolean("disableWildSpawns", disableWildSpawns);
        if (!landmarks.isEmpty()) {
            CompoundTag ltag = new CompoundTag();
            for (Map.Entry<String, LandmarkRecord> e : landmarks.entrySet()) {
                CompoundTag entry = new CompoundTag();
                entry.putLong("pos", e.getValue().pos.asLong());
                entry.putBoolean("inCity", e.getValue().inCity);
                entry.putInt("resetGen", e.getValue().resetGen);
                ltag.put(e.getKey(), entry);
            }
            tag.put("landmarks", ltag);
        }
        return tag;
    }
}
