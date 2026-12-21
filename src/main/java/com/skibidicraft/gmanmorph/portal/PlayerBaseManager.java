package com.skibidicraft.gmanmorph.portal;

import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class PlayerBaseManager {
    private static final int RESTORE_STEPS = 20;
    private static final int BLOCK_STEPS = RESTORE_STEPS - 1;
    private static final long AUTOSAVE_TOAST_MS = 6000L;

    private static final class RestoreEntry {
        final BlockPos pos;
        final BlockState state;

        RestoreEntry(BlockPos pos, BlockState state) {
            this.pos = pos;
            this.state = state;
        }
    }

    private static final class ActiveBaseRestore {
        final ResourceKey<Level> dim;
        final List<RestoreEntry> entries;
        final Map<BlockPos, CompoundTag> blockEntities;
        final UUID requesterId;
        final int minX, minY, minZ, maxX, maxY, maxZ;
        int step = 0;

        ActiveBaseRestore(ResourceKey<Level> dim, List<RestoreEntry> entries,
                          Map<BlockPos, CompoundTag> blockEntities, UUID requesterId,
                          int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            this.dim = dim;
            this.entries = entries;
            this.blockEntities = blockEntities;
            this.requesterId = requesterId;
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
        }
    }

    private static final List<ActiveBaseRestore> RESTORES = new ArrayList<>();
    private static final Map<UUID, Long> LAST_AUTOSAVE_TOAST_MS = new HashMap<>();

    private PlayerBaseManager() {}

    public static void clearAll() {
        RESTORES.clear();
        LAST_AUTOSAVE_TOAST_MS.clear();
    }

    private static boolean isRestoringDim(ResourceKey<Level> dim) {
        for (ActiveBaseRestore r : RESTORES) {
            if (r.dim.equals(dim)) return true;
        }
        return false;
    }

    private static void syncAll(MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            CityPortalManager.syncLocations(p);
        }
    }

    public static void saveBase(ServerPlayer sp, int rawRadius) {
        if (sp == null || !(sp.level() instanceof ServerLevel sl) || sp.server == null) return;
        int radius = Math.max(12, Math.min(48, rawRadius));
        BlockPos anchor = sp.blockPosition().immutable();

        int minX = anchor.getX() - radius;
        int maxX = anchor.getX() + radius;
        int minZ = anchor.getZ() - radius;
        int maxZ = anchor.getZ() + radius;
        int minY = Math.max(sl.getMinBuildHeight() + 1, anchor.getY() - 16);
        int maxY = Math.min(sl.getMaxBuildHeight() - 1, anchor.getY() + 40);

        // Preload chunks inside capture area
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                sl.getChunk(cx, cz);
            }
        }

        PlayerBaseSavedData d = PlayerBaseSavedData.get(sp.server.overworld());
        d.exists = true;
        d.dimId = sl.dimension().location();
        d.anchor = anchor;
        d.minX = minX;
        d.maxX = maxX;
        d.minY = minY;
        d.maxY = maxY;
        d.minZ = minZ;
        d.maxZ = maxZ;
        d.radius = radius;
        d.extraBlocks.clear();
        d.blockEntities.clear();
        d.resetPalette();

        int sx = d.sizeX();
        int sy = d.sizeY();
        int sz = d.sizeZ();
        int[] arr = new int[sx * sy * sz];
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        int idx = 0;
        for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int x = minX; x <= maxX; x++) {
                    mp.set(x, y, z);
                    BlockState st = sl.getBlockState(mp);
                    arr[idx++] = d.paletteId(st);
                    if (st.hasBlockEntity()) {
                        BlockEntity be = sl.getBlockEntity(mp);
                        if (be != null) {
                            d.blockEntities.put(mp.immutable(), be.saveWithFullMetadata());
                        }
                    }
                }
            }
        }
        d.data = arr;
        d.setDirty();

        sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.15f, 1.25f);
        S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                Vec3.atCenterOf(anchor).add(0, 0.5, 0), sp.getYRot(), Math.min(28.0f, radius * 0.7f), 0xFFCC33, 24);
        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, sp.getX(), sp.getY() + 1.2, sp.getZ(), 24, 2.5, 1.2, 2.5, 0.15);
        sp.sendSystemMessage(Component.translatable("msg.gman_morph.mybase_saved",
                anchor.getX(), anchor.getY(), anchor.getZ(), sx, sy, sz, d.blockEntities.size()));
        syncAll(sp.server);
    }

    public static void teleportToBase(ServerPlayer sp) {
        if (sp == null || sp.server == null) return;
        PlayerBaseSavedData d = PlayerBaseSavedData.get(sp.server.overworld());
        if (!d.exists) {
            sp.displayClientMessage(Component.translatable("msg.gman_morph.mybase_none"), true);
            sp.sendSystemMessage(Component.translatable("msg.gman_morph.mybase_none"));
            return;
        }
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, d.dimId);
        ServerLevel target = sp.server.getLevel(key);
        if (target == null) target = sp.server.overworld();

        target.getChunk(d.anchor.getX() >> 4, d.anchor.getZ() >> 4);
        int safeY = d.anchor.getY();
        BlockPos stand = new BlockPos(d.anchor.getX(), safeY, d.anchor.getZ());
        if (target.getBlockState(stand).blocksMotion() || target.getBlockState(stand.above()).blocksMotion()) {
            boolean found = false;
            for (int dy = 1; dy <= 12; dy++) {
                BlockPos cand = stand.above(dy);
                if (!target.getBlockState(cand).blocksMotion() && !target.getBlockState(cand.above()).blocksMotion()) {
                    safeY = cand.getY();
                    found = true;
                    break;
                }
            }
            if (!found) {
                safeY = target.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, d.anchor.getX(), d.anchor.getZ()) + 1;
            }
        }
        sp.teleportTo(target, d.anchor.getX() + 0.5, safeY + 0.05, d.anchor.getZ() + 0.5, sp.getYRot(), sp.getXRot());
        sp.fallDistance = 0.0f;
        target.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.15f);
        S2CSpawnEffectPacket.send(target, EffectKind.WARP_RING, sp.position().add(0, 1.0, 0), sp.getYRot(), 3.6f, 0xFFCC33, 18);
        sp.sendSystemMessage(Component.translatable("msg.gman_morph.mybase_tp",
                d.anchor.getX(), safeY, d.anchor.getZ()));
    }

    public static void restoreBase(ServerPlayer sp) {
        if (sp == null || sp.server == null) return;
        PlayerBaseSavedData d = PlayerBaseSavedData.get(sp.server.overworld());
        if (!d.exists) {
            sp.displayClientMessage(Component.translatable("msg.gman_morph.mybase_none"), true);
            sp.sendSystemMessage(Component.translatable("msg.gman_morph.mybase_none"));
            return;
        }
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, d.dimId);
        ServerLevel target = sp.server.getLevel(key);
        if (target == null) target = sp.server.overworld();

        for (int cx = d.minX >> 4; cx <= d.maxX >> 4; cx++) {
            for (int cz = d.minZ >> 4; cz <= d.maxZ >> 4; cz++) {
                target.getChunk(cx, cz);
            }
        }

        List<RestoreEntry> solid = new ArrayList<>();
        List<RestoreEntry> fragile = new ArrayList<>();
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        int idx = 0;
        for (int y = d.minY; y <= d.maxY; y++) {
            for (int z = d.minZ; z <= d.maxZ; z++) {
                for (int x = d.minX; x <= d.maxX; x++) {
                    int pid = d.data[idx++];
                    if (pid < 0 || pid >= d.palette.size()) continue;
                    BlockState saved = d.palette.get(pid);
                    mp.set(x, y, z);
                    BlockState cur = target.getBlockState(mp);
                    if (!cur.equals(saved)) {
                        RestoreEntry re = new RestoreEntry(mp.immutable(), saved);
                        if (saved.isAir() || saved.isSolidRender(target, mp) || saved.blocksMotion()) {
                            solid.add(re);
                        } else {
                            fragile.add(re);
                        }
                    }
                }
            }
        }

        int bMinX = d.minX, bMinY = d.minY, bMinZ = d.minZ;
        int bMaxX = d.maxX, bMaxY = d.maxY, bMaxZ = d.maxZ;
        for (Map.Entry<BlockPos, BlockState> e : d.extraBlocks.entrySet()) {
            BlockPos pos = e.getKey();
            BlockState saved = e.getValue();
            bMinX = Math.min(bMinX, pos.getX());
            bMaxX = Math.max(bMaxX, pos.getX());
            bMinY = Math.min(bMinY, pos.getY());
            bMaxY = Math.max(bMaxY, pos.getY());
            bMinZ = Math.min(bMinZ, pos.getZ());
            bMaxZ = Math.max(bMaxZ, pos.getZ());
            target.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
            BlockState cur = target.getBlockState(pos);
            if (!cur.equals(saved)) {
                RestoreEntry re = new RestoreEntry(pos, saved);
                if (saved.isAir() || saved.isSolidRender(target, pos) || saved.blocksMotion()) {
                    solid.add(re);
                } else {
                    fragile.add(re);
                }
            }
        }

        solid.addAll(fragile);
        Map<BlockPos, CompoundTag> beCopy = new HashMap<>(d.blockEntities.size());
        for (Map.Entry<BlockPos, CompoundTag> e : d.blockEntities.entrySet()) {
            beCopy.put(e.getKey(), e.getValue().copy());
        }

        RESTORES.add(new ActiveBaseRestore(target.dimension(), solid, beCopy, sp.getUUID(),
                bMinX, bMinY, bMinZ, bMaxX, bMaxY, bMaxZ));
        target.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2f, 1.2f);
        sp.sendSystemMessage(Component.translatable("msg.gman_morph.mybase_restoring", solid.size(), beCopy.size()));
    }

    public static void tickServerLevel(ServerLevel sl) {
        if (RESTORES.isEmpty()) return;
        Iterator<ActiveBaseRestore> it = RESTORES.iterator();
        while (it.hasNext()) {
            ActiveBaseRestore job = it.next();
            if (!job.dim.equals(sl.dimension())) continue;

            if (job.step < BLOCK_STEPS) {
                int total = job.entries.size();
                int start = total * job.step / BLOCK_STEPS;
                int end = total * (job.step + 1) / BLOCK_STEPS;
                for (int i = start; i < end; i++) {
                    RestoreEntry re = job.entries.get(i);
                    if (!sl.isInWorldBounds(re.pos)) continue;
                    sl.getChunk(re.pos.getX() >> 4, re.pos.getZ() >> 4);
                    if (sl.getBlockEntity(re.pos) != null) {
                        sl.removeBlockEntity(re.pos);
                    }
                    sl.setBlock(re.pos, re.state, 2);
                }
                job.step++;
            } else {
                // Final step: restore full BlockEntity NBT (chests, barrels, signs, furnaces, banners)
                for (Map.Entry<BlockPos, CompoundTag> e : job.blockEntities.entrySet()) {
                    BlockPos pos = e.getKey();
                    if (!sl.isInWorldBounds(pos)) continue;
                    sl.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
                    BlockEntity be = sl.getBlockEntity(pos);
                    if (be != null) {
                        be.load(e.getValue());
                        be.setChanged();
                        BlockState st = sl.getBlockState(pos);
                        sl.sendBlockUpdated(pos, st, st, 3);
                    }
                }
                AABB box = new AABB(job.minX - 2, job.minY - 1, job.minZ - 2,
                        job.maxX + 3, job.maxY + 4, job.maxZ + 3);
                for (Entity e : sl.getEntitiesOfClass(ItemEntity.class, box)) {
                    e.discard();
                }
                for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, box)) {
                    BlockPos bp = p.blockPosition();
                    if (sl.getBlockState(bp).blocksMotion() || sl.getBlockState(bp.above()).blocksMotion()) {
                        int safeY = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bp.getX(), bp.getZ());
                        p.teleportTo(sl, bp.getX() + 0.5, safeY + 1.05, bp.getZ() + 0.5, p.getYRot(), p.getXRot());
                        p.fallDistance = 0.0f;
                    }
                }
                ServerPlayer req = sl.getServer().getPlayerList().getPlayer(job.requesterId);
                if (req != null) {
                    sl.playSound(null, req.getX(), req.getY(), req.getZ(),
                            SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.25f);
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, req.getX(), req.getY() + 1.5, req.getZ(),
                            24, 2.5, 1.2, 2.5, 0.15);
                    req.sendSystemMessage(Component.translatable("msg.gman_morph.mybase_restored"));
                }
                it.remove();
            }
        }
    }

    private static void notifyAutoSaved(ServerPlayer sp) {
        long now = System.currentTimeMillis();
        Long last = LAST_AUTOSAVE_TOAST_MS.get(sp.getUUID());
        if (last == null || now - last >= AUTOSAVE_TOAST_MS) {
            LAST_AUTOSAVE_TOAST_MS.put(sp.getUUID(), now);
            sp.displayClientMessage(Component.translatable("msg.gman_morph.mybase_autosaved"), true);
        }
    }

    public static void onPlayerPlaceBlock(ServerLevel sl, ServerPlayer sp, BlockPos pos, BlockState placed) {
        if (sl.getServer() == null || isRestoringDim(sl.dimension())) return;
        PlayerBaseSavedData d = PlayerBaseSavedData.get(sl.getServer().overworld());
        if (!d.exists || !d.autoSave || !sl.dimension().location().equals(d.dimId)) return;
        if (!d.isInsideAutoExpand(pos)) return;
        boolean changed = d.putBlock(pos, placed);
        if (placed.hasBlockEntity()) {
            BlockEntity be = sl.getBlockEntity(pos);
            if (be != null) {
                d.blockEntities.put(pos.immutable(), be.saveWithFullMetadata());
                d.setDirty();
                changed = true;
            }
        } else if (d.blockEntities.remove(pos) != null) {
            d.setDirty();
            changed = true;
        }
        if (changed) notifyAutoSaved(sp);
    }

    public static void onPlayerBreakBlock(ServerLevel sl, ServerPlayer sp, BlockPos pos) {
        if (sl.getServer() == null || isRestoringDim(sl.dimension())) return;
        PlayerBaseSavedData d = PlayerBaseSavedData.get(sl.getServer().overworld());
        if (!d.exists || !d.autoSave || !sl.dimension().location().equals(d.dimId)) return;
        if (!d.isInsidePrimary(pos) && !d.extraBlocks.containsKey(pos)) return;
        boolean changed = d.putBlock(pos, Blocks.AIR.defaultBlockState());
        if (d.blockEntities.remove(pos) != null) {
            d.setDirty();
            changed = true;
        }
        if (changed) notifyAutoSaved(sp);
    }

    public static void refreshNearbyBlockEntities(ServerLevel sl, BlockPos center, int range) {
        if (sl.getServer() == null || isRestoringDim(sl.dimension())) return;
        PlayerBaseSavedData d = PlayerBaseSavedData.get(sl.getServer().overworld());
        if (!d.exists || !d.autoSave || !sl.dimension().location().equals(d.dimId)) return;
        if (!d.isInsideAutoExpand(center)) return;
        boolean dirty = false;
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int dx = -range; dx <= range; dx++) {
            for (int dy = -range; dy <= range; dy++) {
                for (int dz = -range; dz <= range; dz++) {
                    mp.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!d.isInsidePrimary(mp) && !d.extraBlocks.containsKey(mp)) continue;
                    BlockEntity be = sl.getBlockEntity(mp);
                    if (be != null) {
                        d.blockEntities.put(mp.immutable(), be.saveWithFullMetadata());
                        dirty = true;
                    }
                }
            }
        }
        if (dirty) d.setDirty();
    }

    public static boolean isInsideSavedBase(ServerLevel sl, int wx, int wz) {
        if (sl.getServer() == null) return false;
        PlayerBaseSavedData d = PlayerBaseSavedData.get(sl.getServer().overworld());
        if (!d.exists || !sl.dimension().location().equals(d.dimId)) return false;
        return wx >= d.minX - 2 && wx <= d.maxX + 2 && wz >= d.minZ - 2 && wz <= d.maxZ + 2;
    }

    public static void toggleAutoSave(ServerPlayer sp) {
        if (sp == null || sp.server == null) return;
        PlayerBaseSavedData d = PlayerBaseSavedData.get(sp.server.overworld());
        d.autoSave = !d.autoSave;
        d.setDirty();
        syncAll(sp.server);
        sp.sendSystemMessage(Component.translatable(
                d.autoSave ? "msg.gman_morph.mybase_autosave_on" : "msg.gman_morph.mybase_autosave_off"));
    }
}
