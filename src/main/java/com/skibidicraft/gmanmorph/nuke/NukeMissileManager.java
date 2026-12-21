package com.skibidicraft.gmanmorph.nuke;

import com.skibidicraft.gmanmorph.battle.TitanBattleManager;
import com.skibidicraft.gmanmorph.block.AlphaTvBlock;
import com.skibidicraft.gmanmorph.block.CommandTerminalBlock;
import com.skibidicraft.gmanmorph.block.NukeConsoleBlock;
import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.morph.GManAbilities;
import com.skibidicraft.gmanmorph.morph.GManSounds;
import com.skibidicraft.gmanmorph.morph.TitleUtil;
import com.skibidicraft.gmanmorph.network.S2CScreenShakePacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import com.skibidicraft.gmanmorph.portal.CityPortalManager;
import com.skibidicraft.gmanmorph.portal.CityPortalSavedData;
import com.skibidicraft.gmanmorph.portal.LandmarkKind;
import com.skibidicraft.gmanmorph.portal.SovietMissileBaseBuilder;
import com.skibidicraft.gmanmorph.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractGlassBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public final class NukeMissileManager {
    public enum Warhead {
        TACTICAL(0, 46.0f, 20, 30, 44.0, 220.0f, 2.2f, 280, 0xFF7722, "nuke.gman_morph.warhead.tactical", false, 1),
        TSAR_BOMBA(1, 92.0f, 42, 60, 78.0, 999.0f, 4.8f, 340, 0xFFCC33, "nuke.gman_morph.warhead.tsar", false, 1),
        PLASMA(2, 68.0f, 28, 42, 58.0, 420.0f, 3.2f, 300, 0x33CCFF, "nuke.gman_morph.warhead.plasma", true, 1),
        SALVO_3(3, 52.0f, 22, 32, 46.0, 240.0f, 2.6f, 290, 0xFF4422, "nuke.gman_morph.warhead.salvo", false, 3);

        public final int idx;
        public final float visualRadius;
        public final int craterRadius;
        public final int scorchRadius;
        public final double damageRadius;
        public final float coreDamage;
        public final float shake;
        public final int durationTicks;
        public final int colorRgb;
        public final String langKey;
        public final boolean plasma;
        public final int salvoCount;

        Warhead(int idx, float visualRadius, int craterRadius, int scorchRadius,
                double damageRadius, float coreDamage, float shake, int durationTicks,
                int colorRgb, String langKey, boolean plasma, int salvoCount) {
            this.idx = idx;
            this.visualRadius = visualRadius;
            this.craterRadius = craterRadius;
            this.scorchRadius = scorchRadius;
            this.damageRadius = damageRadius;
            this.coreDamage = coreDamage;
            this.shake = shake;
            this.durationTicks = durationTicks;
            this.colorRgb = colorRgb;
            this.langKey = langKey;
            this.plasma = plasma;
            this.salvoCount = salvoCount;
        }

        public static Warhead byIndex(int idx) {
            for (Warhead w : values()) {
                if (w.idx == idx) return w;
            }
            return TACTICAL;
        }
    }

    private static final class ActiveLaunch {
        final ResourceKey<Level> dim;
        @Nullable final BlockPos baseCenter;
        final Vec3 siloStart;
        final Vec3 target;
        final Warhead warhead;
        final boolean craterMode;
        final boolean hasPhysicalSilo;
        final boolean isSalvoFollowup;
        final int delayTicks;
        int age;

        ActiveLaunch(ResourceKey<Level> dim, @Nullable BlockPos baseCenter, Vec3 siloStart, Vec3 target,
                     Warhead warhead, boolean craterMode, boolean hasPhysicalSilo, boolean isSalvoFollowup, int delayTicks) {
            this.dim = dim;
            this.baseCenter = baseCenter;
            this.siloStart = siloStart;
            this.target = target;
            this.warhead = warhead;
            this.craterMode = craterMode;
            this.hasPhysicalSilo = hasPhysicalSilo;
            this.isSalvoFollowup = isSalvoFollowup;
            this.delayTicks = delayTicks;
            this.age = -delayTicks;
        }
    }

    private static final int CRATER_STEPS = 12;
    private static final int SCORCH_STEPS = 4;
    private static final int HEAL_STEPS = 12;

    private static final double[] SPREAD_ANGLES_DEG = {-34, 34, -18, 18, -44, 44, -8, 8, 0};
    private static final int[] SPREAD_DIST_OFFSETS = {0, 22, -8, 34, 12};

    private static final class HealCol {
        final int wx, wz, curY, fillY;
        final boolean useSand;
        HealCol(int wx, int wz, int curY, int fillY, boolean useSand) {
            this.wx = wx;
            this.wz = wz;
            this.curY = curY;
            this.fillY = fillY;
            this.useSand = useSand;
        }
    }

    private static final class ActiveHeal {
        final ResourceKey<Level> dim;
        final BlockPos center;
        final List<HealCol> cols;
        final UUID requesterId;
        int step = 0;

        ActiveHeal(ResourceKey<Level> dim, BlockPos center, List<HealCol> cols, UUID requesterId) {
            this.dim = dim;
            this.center = center;
            this.cols = cols;
            this.requesterId = requesterId;
        }
    }

    private static final List<ActiveLaunch> LAUNCHES = new ArrayList<>();
    private static final List<ActiveHeal> HEALS = new ArrayList<>();
    private static final Deque<BlockPos> RECENT_HITS = new ArrayDeque<>();
    private static int shotCounter = 0;
    private static final int MAX_ACTIVE = 6;

    private NukeMissileManager() {}

    public static void clearAll() {
        LAUNCHES.clear();
        HEALS.clear();
        RECENT_HITS.clear();
        shotCounter = 0;
    }

    private static void rememberHit(BlockPos bp) {
        RECENT_HITS.addLast(bp);
        while (RECENT_HITS.size() > 12) {
            RECENT_HITS.pollFirst();
        }
    }

    private static boolean isScorchedMarker(Block b) {
        return b == Blocks.BLACKSTONE || b == Blocks.BASALT || b == Blocks.MAGMA_BLOCK
                || b == Blocks.OBSIDIAN || b == Blocks.CRYING_OBSIDIAN || b == Blocks.AMETHYST_BLOCK
                || b == Blocks.SOUL_SAND || b == Blocks.COARSE_DIRT
                || b == Blocks.GREEN_STAINED_GLASS || b == Blocks.BLACK_STAINED_GLASS
                || b == Blocks.LAVA || b == Blocks.FIRE || b == Blocks.SOUL_FIRE;
    }

    public static boolean launchFromSilo(ServerPlayer sp, BlockPos consoleOrOrigin,
                                         Warhead warhead, int distanceBlocks, int dirMode, boolean craterMode) {
        if (!(sp.level() instanceof ServerLevel sl) || sp.server == null) return false;
        long now = System.currentTimeMillis();
        if (now < sp.getPersistentData().getLong("gman_nuke_cd_ms")) {
            sp.displayClientMessage(Component.translatable("msg.gman_morph.nuke_cooldown"), true);
            return false;
        }
        if (LAUNCHES.size() >= MAX_ACTIVE) {
            sp.displayClientMessage(Component.translatable("msg.gman_morph.nuke_busy"), true);
            return false;
        }
        sp.getPersistentData().putLong("gman_nuke_cd_ms", now + 3000L);

        int dist = Math.max(75, Math.min(165, distanceBlocks));
        CityPortalSavedData data = CityPortalSavedData.get(sp.server.overworld());
        boolean inCity = sl.dimension().equals(CityPortalManager.LOST_CITY_DIM);
        CityPortalSavedData.LandmarkRecord sov = data.landmarks.get(LandmarkKind.SOVIET_SILO.id);
        boolean hasSilo = sov != null && (sov.inCity == inCity) && sov.pos.distSqr(consoleOrOrigin) <= 40.0 * 40.0;
        BlockPos baseCenter = hasSilo ? sov.pos : null;
        BlockPos siloOrigin = hasSilo ? sov.pos.offset(0, 0, -7) : consoleOrOrigin.offset(0, 0, -10);
        Vec3 siloStart = new Vec3(siloOrigin.getX() + 0.5, siloOrigin.getY() - 1.5, siloOrigin.getZ() + 0.5);

        double dx, dz;
        switch (dirMode) {
            case 1 -> { dx = 1.0; dz = 0.0; }   // East
            case 2 -> { dx = -1.0; dz = 0.0; }  // West
            case 3 -> {                          // Player look horizontal
                Vec3 look = sp.getLookAngle();
                double hl = Math.hypot(look.x, look.z);
                if (hl < 0.05) { dx = 0.0; dz = -1.0; }
                else { dx = look.x / hl; dz = look.z / hl; }
            }
            default -> { dx = 0.0; dz = -1.0; } // North straight ahead of panoramic bunker window!
        }

        // Smart panoramic spread so repeated launches strike fresh terrain across the horizon!
        double baseRad = Math.atan2(dz, dx);
        int startShot = shotCounter++;
        int bestTx = (int) Math.floor(siloStart.x + dx * Math.max(80, dist));
        int bestTz = (int) Math.floor(siloStart.z + dz * Math.max(80, dist));
        int bestTy = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bestTx, bestTz);
        if (bestTy < sl.getMinBuildHeight() + 4) bestTy = siloOrigin.getY();
        double bestScore = -1e9;

        for (int c = 0; c < 12; c++) {
            int angIdx = (startShot + c) % SPREAD_ANGLES_DEG.length;
            int offIdx = (startShot + c * 2) % SPREAD_DIST_OFFSETS.length;
            double ang = baseRad + Math.toRadians(SPREAD_ANGLES_DEG[angIdx]);
            int candDist = Math.max(80, Math.min(180, dist + SPREAD_DIST_OFFSETS[offIdx]));
            int ctx = (int) Math.floor(siloStart.x + Math.cos(ang) * candDist);
            int ctz = (int) Math.floor(siloStart.z + Math.sin(ang) * candDist);
            if (isNearProtectedBaseCustom(data, inCity, ctx, ctz, 48.0)) continue;

            int cty = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ctx, ctz);
            if (cty < sl.getMinBuildHeight() + 4) cty = siloOrigin.getY();
            double minRecent = 220.0;
            for (BlockPos rh : RECENT_HITS) {
                double d = Math.hypot(ctx - rh.getX(), ctz - rh.getZ());
                if (d < minRecent) minRecent = d;
            }
            double score = Math.min(minRecent, 90.0);
            if (minRecent < 42.0) score -= (42.0 - minRecent) * 3.0;
            if (sl.hasChunk(ctx >> 4, ctz >> 4)) {
                Block surf = sl.getBlockState(new BlockPos(ctx, cty - 1, ctz)).getBlock();
                Block above = sl.getBlockState(new BlockPos(ctx, cty, ctz)).getBlock();
                if (isScorchedMarker(surf) || isScorchedMarker(above)) {
                    score -= 120.0;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                bestTx = ctx;
                bestTz = ctz;
                bestTy = cty;
            }
        }

        int tx = bestTx;
        int tz = bestTz;
        int ty = bestTy;
        Vec3 target = new Vec3(tx + 0.5, ty + 0.5, tz + 0.5);

        if (warhead.salvoCount > 1) {
            // Wide lateral spread so all 3 mega craters & mushroom clouds fill the horizon!
            double px = -dz, pz = dx;
            int[][] spread = {{0, 0}, {-38, -18}, {38, -18}};
            for (int i = 0; i < spread.length; i++) {
                int stx = (int) Math.floor(target.x + px * spread[i][0] + dx * spread[i][1]);
                int stz = (int) Math.floor(target.z + pz * spread[i][0] + dz * spread[i][1]);
                int sty = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, stx, stz);
                if (sty < sl.getMinBuildHeight() + 4) sty = ty;
                rememberHit(new BlockPos(stx, sty, stz));
                LAUNCHES.add(new ActiveLaunch(sl.dimension(), baseCenter, siloStart,
                        new Vec3(stx + 0.5, sty + 0.5, stz + 0.5),
                        warhead, craterMode, hasSilo, i > 0, i * 24));
            }
        } else {
            rememberHit(new BlockPos(tx, ty, tz));
            LAUNCHES.add(new ActiveLaunch(sl.dimension(), baseCenter, siloStart, target,
                    warhead, craterMode, hasSilo, false, 0));
        }

        Component wName = Component.translatable(warhead.langKey);
        sp.sendSystemMessage(Component.translatable("msg.gman_morph.nuke_armed", wName, tx, ty, tz, dist));
        return true;
    }

    public static void launchRemoteStrike(ServerPlayer sp) {
        if (!(sp.level() instanceof ServerLevel sl)) return;
        Vec3 look = sp.getLookAngle();
        double hl = Math.hypot(look.x, look.z);
        double dx = hl < 0.05 ? 0.0 : look.x / hl;
        double dz = hl < 0.05 ? -1.0 : look.z / hl;
        int tx = (int) Math.floor(sp.getX() + dx * 95.0);
        int tz = (int) Math.floor(sp.getZ() + dz * 95.0);
        int ty = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, tx, tz);
        if (ty < sl.getMinBuildHeight() + 4) ty = sp.blockPosition().getY();
        Vec3 skyStart = new Vec3(sp.getX() + dx * 16.0, Math.min(sl.getMaxBuildHeight() - 10, sp.getY() + 72.0), sp.getZ() + dz * 16.0);
        Vec3 target = new Vec3(tx + 0.5, ty + 0.5, tz + 0.5);
        long now = System.currentTimeMillis();
        if (now < sp.getPersistentData().getLong("gman_nuke_cd_ms") || LAUNCHES.size() >= MAX_ACTIVE) {
            sp.displayClientMessage(Component.translatable("msg.gman_morph.nuke_cooldown"), true);
            return;
        }
        sp.getPersistentData().putLong("gman_nuke_cd_ms", now + 3000L);
        ActiveLaunch al = new ActiveLaunch(sl.dimension(), null, skyStart, target, Warhead.TACTICAL, true, false, false, 0);
        al.age = 115; // Quick dramatic 5s remote tactical countdown -> reentry -> detonation!
        LAUNCHES.add(al);
        GManSounds.playSovietSiren(sl, sp.position(), 0);
        sp.sendSystemMessage(Component.translatable("msg.gman_morph.nuke_remote", tx, ty, tz));
    }

    public static void giveObserverKit(ServerPlayer sp) {
        Inventory inv = sp.getInventory();
        boolean hasCase = false;
        boolean hasSpy = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(ModItems.NUKE_BRIEFCASE.get())) hasCase = true;
            if (st.is(Items.SPYGLASS)) hasSpy = true;
        }
        if (!hasCase) {
            ItemStack bc = new ItemStack(ModItems.NUKE_BRIEFCASE.get());
            if (!inv.add(bc)) sp.drop(bc, false);
        }
        if (!hasSpy) {
            ItemStack spy = new ItemStack(Items.SPYGLASS);
            spy.setHoverName(Component.translatable("item.gman_morph.soviet_spyglass"));
            if (!inv.add(spy)) sp.drop(spy, false);
        }
        sp.inventoryMenu.broadcastChanges();
        sp.containerMenu.broadcastChanges();
        sp.level().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.15f);
        sp.displayClientMessage(Component.translatable("msg.gman_morph.nuke_kit_given"), true);
    }

    public static void healCraters(ServerPlayer sp, BlockPos origin) {
        if (!(sp.level() instanceof ServerLevel sl) || sp.server == null) return;
        if (HEALS.size() >= 2) {
            sp.displayClientMessage(Component.translatable("msg.gman_morph.nuke_busy"), true);
            return;
        }
        CityPortalSavedData data = CityPortalSavedData.get(sp.server.overworld());
        boolean inCity = sl.dimension().equals(CityPortalManager.LOST_CITY_DIM);
        CityPortalSavedData.LandmarkRecord sov = data.landmarks.get(LandmarkKind.SOVIET_SILO.id);

        BlockPos center;
        int radius;
        if (sov != null && sov.inCity == inCity
                && (sov.pos.distSqr(origin) <= 55.0 * 55.0 || sov.pos.distSqr(sp.blockPosition()) <= 55.0 * 55.0)) {
            center = sov.pos.offset(0, 0, -118);
            radius = 94;
        } else {
            Vec3 look = sp.getLookAngle();
            double hl = Math.hypot(look.x, look.z);
            double lx = hl < 0.05 ? 0.0 : look.x / hl;
            double lz = hl < 0.05 ? -1.0 : look.z / hl;
            center = new BlockPos(
                    (int) Math.floor(sp.getX() + lx * 28.0),
                    sp.blockPosition().getY(),
                    (int) Math.floor(sp.getZ() + lz * 28.0));
            radius = 76;
        }

        int size = radius * 2 + 1;
        int[][] surfH = new int[size][size];
        boolean[][] loaded = new boolean[size][size];
        boolean[][] scorched = new boolean[size][size];
        boolean[][] damaged = new boolean[size][size];
        List<Integer> rimHeights = new ArrayList<>();
        int sandCount = 0;
        int healthyCount = 0;

        for (int ix = 0; ix < size; ix++) {
            int wx = center.getX() - radius + ix;
            for (int iz = 0; iz < size; iz++) {
                int wz = center.getZ() - radius + iz;
                if (Math.hypot(ix - radius, iz - radius) > radius) continue;
                if (!sl.hasChunk(wx >> 4, wz >> 4)) continue;
                if (isNearProtectedBase(data, inCity, wx, wz)) continue;
                if (com.skibidicraft.gmanmorph.portal.PlayerBaseManager.isInsideSavedBase(sl, wx, wz)) continue;
                loaded[ix][iz] = true;
                int topY = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, wz) - 1;
                if (topY < sl.getMinBuildHeight() + 2) topY = sl.getMinBuildHeight() + 2;
                surfH[ix][iz] = topY;

                Block surfB = sl.getBlockState(new BlockPos(wx, topY, wz)).getBlock();
                Block aboveB = sl.getBlockState(new BlockPos(wx, topY + 1, wz)).getBlock();
                boolean isSc = isScorchedMarker(surfB) || isScorchedMarker(aboveB);
                scorched[ix][iz] = isSc;
                if (!isSc && surfB != Blocks.WATER) {
                    rimHeights.add(topY);
                    healthyCount++;
                    if (surfB == Blocks.SAND || surfB == Blocks.RED_SAND || surfB == Blocks.SANDSTONE) {
                        sandCount++;
                    }
                }
            }
        }

        int rimY;
        if (rimHeights.isEmpty()) {
            rimY = sp.blockPosition().getY();
        } else {
            Collections.sort(rimHeights);
            rimY = rimHeights.get(rimHeights.size() / 2);
        }
        boolean useSand = healthyCount > 0 && (sandCount * 2 > healthyCount);

        // Mark scorched columns, super-deep pits, and depressed craters near scorched ground
        int damagedCount = 0;
        for (int ix = 0; ix < size; ix++) {
            for (int iz = 0; iz < size; iz++) {
                if (!loaded[ix][iz]) continue;
                if (scorched[ix][iz] || surfH[ix][iz] <= rimY - 10) {
                    damaged[ix][iz] = true;
                    damagedCount++;
                } else if (surfH[ix][iz] <= rimY - 5) {
                    boolean nearSc = false;
                    outer:
                    for (int dx = -16; dx <= 16; dx += 4) {
                        int nx = ix + dx;
                        if (nx < 0 || nx >= size) continue;
                        for (int dz = -16; dz <= 16; dz += 4) {
                            int nz = iz + dz;
                            if (nz < 0 || nz >= size) continue;
                            if (scorched[nx][nz]) { nearSc = true; break outer; }
                        }
                    }
                    if (nearSc) {
                        damaged[ix][iz] = true;
                        damagedCount++;
                    }
                }
            }
        }

        if (damagedCount == 0) {
            sp.displayClientMessage(Component.translatable("msg.gman_morph.nuke_no_craters"), true);
            return;
        }

        // Smooth 30-iteration Laplacian height relaxation anchored on healthy surrounding terrain!
        double[][] targetY = new double[size][size];
        double[][] nextY = new double[size][size];
        for (int ix = 0; ix < size; ix++) {
            for (int iz = 0; iz < size; iz++) {
                targetY[ix][iz] = damaged[ix][iz] ? rimY : (loaded[ix][iz] ? surfH[ix][iz] : rimY);
            }
        }
        for (int it = 0; it < 30; it++) {
            for (int ix = 0; ix < size; ix++) {
                for (int iz = 0; iz < size; iz++) {
                    if (!damaged[ix][iz]) {
                        nextY[ix][iz] = targetY[ix][iz];
                        continue;
                    }
                    double sum = 0.0;
                    int cnt = 0;
                    if (ix > 0 && loaded[ix - 1][iz]) { sum += targetY[ix - 1][iz]; cnt++; }
                    if (ix < size - 1 && loaded[ix + 1][iz]) { sum += targetY[ix + 1][iz]; cnt++; }
                    if (iz > 0 && loaded[ix][iz - 1]) { sum += targetY[ix][iz - 1]; cnt++; }
                    if (iz < size - 1 && loaded[ix][iz + 1]) { sum += targetY[ix][iz + 1]; cnt++; }
                    nextY[ix][iz] = (cnt > 0) ? (sum / cnt) : rimY;
                }
            }
            double[][] tmp = targetY;
            targetY = nextY;
            nextY = tmp;
        }

        List<HealCol> cols = new ArrayList<>(damagedCount);
        for (int ix = 0; ix < size; ix++) {
            int wx = center.getX() - radius + ix;
            for (int iz = 0; iz < size; iz++) {
                if (!damaged[ix][iz]) continue;
                int wz = center.getZ() - radius + iz;
                int fillY = Math.max(sl.getMinBuildHeight() + 4, Math.min(sl.getMaxBuildHeight() - 10, (int) Math.round(targetY[ix][iz])));
                cols.add(new HealCol(wx, wz, surfH[ix][iz], fillY, useSand));
            }
        }

        HEALS.add(new ActiveHeal(sl.dimension(), center, cols, sp.getUUID()));
        S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                new Vec3(center.getX() + 0.5, rimY + 1.0, center.getZ() + 0.5), 0.0f, 68.0f, 0x44FF88, 36);
        sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.15f, 1.15f);
        sp.sendSystemMessage(Component.translatable("msg.gman_morph.nuke_healing", cols.size()));
    }

    private static void tickHeals(ServerLevel sl) {
        if (HEALS.isEmpty()) return;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState deepslate = Blocks.DEEPSLATE.defaultBlockState();
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        BlockState grassBlock = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockState sandstone = Blocks.SANDSTONE.defaultBlockState();
        BlockState sand = Blocks.SAND.defaultBlockState();
        BlockState grass = Blocks.GRASS.defaultBlockState();
        BlockState dandelion = Blocks.DANDELION.defaultBlockState();
        BlockState poppy = Blocks.POPPY.defaultBlockState();
        BlockState sapling = Blocks.OAK_SAPLING.defaultBlockState();

        Iterator<ActiveHeal> it = HEALS.iterator();
        while (it.hasNext()) {
            ActiveHeal job = it.next();
            if (!job.dim.equals(sl.dimension())) continue;
            int total = job.cols.size();
            int start = total * job.step / HEAL_STEPS;
            int end = total * (job.step + 1) / HEAL_STEPS;
            Random rnd = new Random(job.center.asLong() ^ (job.step * 1777L));

            for (int i = start; i < end; i++) {
                HealCol hc = job.cols.get(i);
                int fillY = hc.fillY;
                // Clear residual scorch/fire/lava/glass above new surface
                for (int y = fillY + 1; y <= Math.min(sl.getMaxBuildHeight() - 1, fillY + 18); y++) {
                    BlockPos p = new BlockPos(hc.wx, y, hc.wz);
                    Block b = sl.getBlockState(p).getBlock();
                    if (isScorchedMarker(b) || b == Blocks.SOUL_FIRE) {
                        sl.setBlock(p, air, 2);
                    }
                }
                // Fill crater column smoothly from current floor up to healed surface
                int bottomY = Math.max(sl.getMinBuildHeight() + 2, Math.min(hc.curY, fillY));
                for (int y = bottomY; y < fillY; y++) {
                    BlockPos p = new BlockPos(hc.wx, y, hc.wz);
                    BlockState fill;
                    if (y >= fillY - 3) {
                        fill = hc.useSand ? sandstone : dirt;
                    } else {
                        fill = (y < 0) ? deepslate : stone;
                    }
                    sl.setBlock(p, fill, 2);
                }
                BlockPos topPos = new BlockPos(hc.wx, fillY, hc.wz);
                sl.setBlock(topPos, hc.useSand ? sand : grassBlock, 2);
                if (!hc.useSand && sl.getBlockState(topPos.above()).isAir()) {
                    int roll = rnd.nextInt(250);
                    if (roll == 0) {
                        sl.setBlock(topPos.above(), sapling, 2);
                    } else if (roll < 30) {
                        sl.setBlock(topPos.above(), grass, 2);
                    } else if (roll == 31) {
                        sl.setBlock(topPos.above(), dandelion, 2);
                    } else if (roll == 32) {
                        sl.setBlock(topPos.above(), poppy, 2);
                    }
                }
                // Rescue any player who would otherwise get entombed inside the restored pit!
                for (ServerPlayer p : sl.players()) {
                    if (p.blockPosition().getX() == hc.wx && p.blockPosition().getZ() == hc.wz && p.getY() < fillY + 0.9) {
                        p.teleportTo(sl, hc.wx + 0.5, fillY + 1.2, hc.wz + 0.5, p.getYRot(), p.getXRot());
                        p.fallDistance = 0.0f;
                    }
                }
            }

            job.step++;
            if (job.step >= HEAL_STEPS) {
                RECENT_HITS.clear();
                ServerPlayer req = sl.getServer().getPlayerList().getPlayer(job.requesterId);
                if (req != null) {
                    sl.playSound(null, req.getX(), req.getY(), req.getZ(),
                            SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.25f);
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, req.getX(), req.getY() + 1.5, req.getZ(),
                            22, 2.0, 1.0, 2.0, 0.15);
                    req.sendSystemMessage(Component.translatable("msg.gman_morph.nuke_healed", total));
                }
                it.remove();
            }
        }
    }

    public static void tickServerLevel(ServerLevel sl) {
        tickHeals(sl);
        if (LAUNCHES.isEmpty()) return;
        Iterator<ActiveLaunch> it = LAUNCHES.iterator();
        while (it.hasNext()) {
            ActiveLaunch al = it.next();
            if (!al.dim.equals(sl.dimension())) continue;
            al.age++;
            if (al.age < 0) continue;

            // Countdown phase (age 0..99)
            if (al.age == 0 && !al.isSalvoFollowup) {
                if (al.hasPhysicalSilo && al.baseCenter != null) {
                    SovietMissileBaseBuilder.setSiloHatch(sl, al.baseCenter, true);
                }
            }
            if (al.age >= 0 && al.age <= 80 && al.age % 20 == 0 && !al.isSalvoFollowup) {
                int step = al.age / 20;
                int secLeft = 5 - step;
                GManSounds.playSovietSiren(sl, al.siloStart, step);
                for (ServerPlayer p : sl.players()) {
                    if (p.position().distanceToSqr(al.siloStart) <= 210.0 * 210.0) {
                        TitleUtil.sendTitle(p,
                                Component.translatable("title.gman_morph.nuke_countdown", secLeft),
                                Component.translatable(al.warhead.langKey),
                                2, 16, 4);
                    }
                }
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        al.siloStart.x, al.siloStart.y + 3.0, al.siloStart.z, 26, 1.4, 0.9, 1.4, 0.08);
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                        al.target.add(0, 0.4, 0), 0.0f, Math.min(28.0f, al.warhead.craterRadius * 0.7f), al.warhead.colorRgb, 18);
            }

            // Liftoff & Ascent (age == 100)
            if (al.age == 100) {
                if (al.hasPhysicalSilo && al.baseCenter != null && !al.isSalvoFollowup) {
                    SovietMissileBaseBuilder.clearSiloRocket(sl, al.baseCenter);
                }
                GManSounds.playMissileLiftoff(sl, al.siloStart);
                S2CScreenShakePacket.send(sl, al.siloStart, 130.0f, 0.75f, 34);
                Vec3 apex = new Vec3(al.siloStart.x + (al.target.x - al.siloStart.x) * 0.25,
                        Math.min(sl.getMaxBuildHeight() + 95.0, al.siloStart.y + 155.0),
                        al.siloStart.z + (al.target.z - al.siloStart.z) * 0.25);
                S2CSpawnEffectPacket.sendLine(sl, EffectKind.NUKE_MISSILE,
                        al.siloStart, apex, 0.0f, 2.8f, al.warhead.colorRgb, 65);
                if (!al.isSalvoFollowup) {
                    for (ServerPlayer p : sl.players()) {
                        if (p.position().distanceToSqr(al.siloStart) <= 220.0 * 220.0) {
                            TitleUtil.sendTitle(p,
                                    Component.translatable("title.gman_morph.nuke_launch"),
                                    Component.translatable("title.gman_morph.nuke_launch_sub"),
                                    3, 30, 10);
                        }
                    }
                }
            }
            if (al.age >= 100 && al.age <= 155 && al.age % 3 == 0) {
                sl.sendParticles(ParticleTypes.FLAME, al.siloStart.x, al.siloStart.y + 2.2, al.siloStart.z, 18, 1.1, 0.7, 1.1, 0.16);
                sl.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, al.siloStart.x, al.siloStart.y + 2.5, al.siloStart.z, 12, 1.3, 1.0, 1.3, 0.10);
            }

            // Reentry Descent (age == 165)
            if (al.age == 165) {
                Vec3 reentry = new Vec3(al.target.x - (al.target.x - al.siloStart.x) * 0.28,
                        Math.min(sl.getMaxBuildHeight() + 80.0, al.target.y + 145.0),
                        al.target.z - (al.target.z - al.siloStart.z) * 0.28);
                S2CSpawnEffectPacket.sendLine(sl, EffectKind.NUKE_MISSILE,
                        reentry, al.target, 0.0f, 3.0f, al.warhead.colorRgb, 48);
                if (al.hasPhysicalSilo && al.baseCenter != null && !al.isSalvoFollowup) {
                    SovietMissileBaseBuilder.setSiloHatch(sl, al.baseCenter, false);
                }
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                        al.target.add(0, 0.4, 0), 0.0f, Math.min(34.0f, al.warhead.craterRadius * 0.85f), 0xFF3333, 24);
            }

            // Nuclear Detonation! (age == 213)
            if (al.age == 213) {
                detonate(sl, al);
            }

            // Progressive shockwave-synced crater carving (12 rings, zero server lag spike!)
            if (al.craterMode && al.age >= 213 && al.age < 213 + CRATER_STEPS) {
                carveCraterRing(sl, BlockPos.containing(al.target), al.warhead, al.age - 213, CRATER_STEPS);
            }

            // Progressive outer blast-scorch / trinitite ring (4 rings)
            if (al.craterMode && al.age >= 225 && al.age < 225 + SCORCH_STEPS) {
                scorchOuterRing(sl, BlockPos.containing(al.target), al.warhead, al.age - 225, SCORCH_STEPS);
            }

            // Delayed Supersonic Shockwave Slam arriving at the observation bunker (~0.9s after flash!)
            if (al.age == 231) {
                GManSounds.playNukeAftershock(sl, al.target);
                S2CScreenShakePacket.send(sl, al.target, 380.0f, al.warhead.shake * 0.78f, 55);
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, al.target.x, al.target.y + 6.0, al.target.z, 14, 12.0, 8.0, 12.0, 0.0);
                sl.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, al.target.x, al.target.y + 10.0, al.target.z, 45, 10.0, 14.0, 10.0, 0.16);
            }

            // Auto-reload physical rocket inside silo (age == 290)
            if (al.age == 290) {
                if (al.hasPhysicalSilo && al.baseCenter != null && !al.isSalvoFollowup) {
                    SovietMissileBaseBuilder.buildSiloRocket(sl, al.baseCenter);
                }
                it.remove();
            }
        }
    }

    private static void detonate(ServerLevel sl, ActiveLaunch al) {
        Vec3 c = al.target;
        Warhead w = al.warhead;

        // Monumental 3D glowing mushroom cloud + blinding orbital flash + triple shockwaves!
        S2CSpawnEffectPacket.send(sl, EffectKind.NUKE_MUSHROOM, c, 0.0f, w.visualRadius, w.colorRgb, w.durationTicks);
        S2CSpawnEffectPacket.send(sl, EffectKind.ORBITAL_BEAM, c, 0.0f, w.visualRadius * 0.85f, 0xFFF4D6, 28);
        S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, c.add(0, 0.8, 0), 0.0f, w.visualRadius * 1.10f, w.colorRgb, 40);
        S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, c.add(0, 2.8, 0), 0.0f, w.visualRadius * 1.55f, 0xFFEEDD, 52);
        S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, c.add(0, 5.2, 0), 0.0f, w.visualRadius * 2.00f, 0xFFFFFF, 64);
        S2CScreenShakePacket.send(sl, c, 380.0f, w.shake, 95);
        GManSounds.playNukeDetonation(sl, c);

        // Massive vanilla particle eruption
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 3.0, c.z, 24, 12.0, 7.0, 12.0, 0.0);
        sl.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, c.x, c.y + 6.0, c.z, 60, 9.0, 14.0, 9.0, 0.16);
        sl.sendParticles(ParticleTypes.FLAME, c.x, c.y + 3.0, c.z, 65, 13.0, 6.0, 13.0, 0.30);
        sl.sendParticles(ParticleTypes.LAVA, c.x, c.y + 2.0, c.z, 36, 9.0, 4.0, 9.0, 0.25);

        if (w.plasma) {
            for (int k = 0; k < 12; k++) {
                double ang = k * (Math.PI * 2.0 / 12.0);
                double rad = (k % 2 == 0) ? 14.0 : 24.0;
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
                if (bolt != null) {
                    bolt.setVisualOnly(true);
                    bolt.moveTo(c.x + Math.cos(ang) * rad, c.y, c.z + Math.sin(ang) * rad);
                    sl.addFreshEntity(bolt);
                }
            }
        }

        // Blast wave damage to mobs (NEVER kills base NPCs, pets, dummy, allies, or distant players in bunker!)
        double dmgRadius = w.damageRadius;
        AABB blastBox = AABB.ofSize(c, dmgRadius * 2.0, dmgRadius * 1.6, dmgRadius * 2.0);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, blastBox)) {
            if (e instanceof BaseNpcEntity) continue;
            if (e.getTags().contains(TitanBattleManager.DUMMY_TAG)) continue;
            if (e.getTags().contains(GManAbilities.ALLY_TAG)) continue;
            if (e instanceof TamableAnimal ta && ta.isTame()) continue;
            double d = e.position().distanceTo(c);
            if (d > dmgRadius) continue;
            if (e instanceof Player && d > 36.0) continue; // Safe observation distance!
            float falloff = Math.max(0.28f, 1.0f - (float) (d / dmgRadius));
            e.hurt(sl.damageSources().magic(), w.coreDamage * falloff);
            Vec3 push = e.position().subtract(c);
            if (push.lengthSqr() > 0.01) {
                Vec3 n = push.normalize();
                e.push(n.x * 2.6 * falloff, 1.25 * falloff, n.z * 2.6 * falloff);
                e.hurtMarked = true;
            }
        }

        if (!al.isSalvoFollowup) {
            Component msg = Component.translatable("msg.gman_morph.nuke_detonated",
                    Component.translatable(w.langKey),
                    (int) Math.floor(c.x), (int) Math.floor(c.z));
            for (ServerPlayer p : sl.players()) {
                if (p.position().distanceToSqr(c) <= 420.0 * 420.0) {
                    p.displayClientMessage(msg, true);
                }
            }
        }
    }

    private static boolean isNearProtectedBase(CityPortalSavedData data, boolean inCity, int x, int z) {
        return isNearProtectedBaseCustom(data, inCity, x, z, 28.0);
    }

    private static boolean isNearProtectedBaseCustom(CityPortalSavedData data, boolean inCity, int x, int z, double minDist) {
        List<BlockPos> guards = new ArrayList<>();
        if (inCity) {
            if (data.cityPortal != null) guards.add(data.cityPortal);
            if (data.cityHq != null) guards.add(data.cityHq);
            if (data.alphaBase != null && data.alphaInCity) guards.add(data.alphaBase);
        } else {
            if (data.overworldPortal != null) guards.add(data.overworldPortal);
            if (data.overworldHq != null) guards.add(data.overworldHq);
            if (data.standaloneHqPos != null) guards.add(data.standaloneHqPos);
            if (data.alphaBase != null && !data.alphaInCity) guards.add(data.alphaBase);
        }
        for (CityPortalSavedData.LandmarkRecord rec : data.landmarks.values()) {
            if (rec.inCity == inCity) guards.add(rec.pos);
        }
        for (BlockPos bp : guards) {
            if (Math.hypot(x - bp.getX(), z - bp.getZ()) < minDist) {
                return true;
            }
        }
        return false;
    }

    private static void carveCraterRing(ServerLevel sl, BlockPos center, Warhead w, int step, int totalSteps) {
        CityPortalSavedData data = CityPortalSavedData.get(sl.getServer().overworld());
        boolean inCity = sl.dimension().equals(CityPortalManager.LOST_CITY_DIM);
        int r = w.craterRadius;
        int depth = Math.max(8, (int) Math.round(r * 0.57));
        int maxAbove = r + 14;
        double rMin = (double) r * step / totalSteps;
        double rMax = (double) r * (step + 1) / totalSteps;

        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState blackstone = Blocks.BLACKSTONE.defaultBlockState();
        BlockState basalt = Blocks.BASALT.defaultBlockState();
        BlockState magma = Blocks.MAGMA_BLOCK.defaultBlockState();
        BlockState obs = Blocks.OBSIDIAN.defaultBlockState();
        BlockState cryObs = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState();
        BlockState soulSand = Blocks.SOUL_SAND.defaultBlockState();
        BlockState soulFire = Blocks.SOUL_FIRE.defaultBlockState();
        BlockState fire = Blocks.FIRE.defaultBlockState();
        Random rnd = new Random(center.asLong() ^ (step * 997L));

        int minYLimit = sl.getMinBuildHeight() + 2;
        int maxYLimit = sl.getMaxBuildHeight() - 1;
        // Clamp reference elevation so overlapping strikes never drill endlessly down toward bedrock
        int refY = Math.max(center.getY(), sl.getSeaLevel() - 6);

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double hd = Math.hypot(dx, dz);
                if (hd < rMin || hd > rMax) continue;
                int wx = center.getX() + dx;
                int wz = center.getZ() + dz;
                if (isNearProtectedBase(data, inCity, wx, wz)) continue;
                if (com.skibidicraft.gmanmorph.portal.PlayerBaseManager.isInsideSavedBase(sl, wx, wz)) continue;

                double norm = hd / r;
                int bowlD = (int) Math.round(depth * (1.0 - norm * norm));
                int topY = Math.min(maxYLimit, refY + maxAbove);
                int bottomY = Math.max(minYLimit, refY - bowlD);

                for (int y = bottomY; y <= topY; y++) {
                    BlockPos p = new BlockPos(wx, y, wz);
                    BlockState st = sl.getBlockState(p);
                    if (st.isAir()) continue;
                    Block b = st.getBlock();
                    if (b == Blocks.BEDROCK || b == Blocks.OBSIDIAN
                            || b instanceof NukeConsoleBlock || b instanceof CommandTerminalBlock || b instanceof AlphaTvBlock) {
                        continue;
                    }
                    if (st.getDestroySpeed(sl, p) < 0) continue;

                    if (y == bottomY) {
                        BlockState floor;
                        int pick = rnd.nextInt(12);
                        if (w == Warhead.TSAR_BOMBA && hd <= 11.0) {
                            // Dry scorched obsidian, magma & blackstone core (no liquid lava!)
                            floor = (pick < 4) ? obs : (pick < 7 ? magma : (pick < 10 ? blackstone : basalt));
                        } else if (w.plasma) {
                            floor = (pick < 3) ? cryObs : (pick < 5 ? amethyst : (pick < 8 ? soulSand : blackstone));
                        } else {
                            floor = (pick < 2) ? magma : (pick < 6 ? basalt : blackstone);
                        }
                        sl.setBlock(p, floor, 2);
                        if (pick == 0 && norm < 0.78 && sl.getBlockState(p.above()).isAir()) {
                            sl.setBlock(p.above(), w.plasma ? soulFire : fire, 2);
                        }
                    } else {
                        sl.setBlock(p, air, 2);
                    }
                }
            }
        }
    }

    private static void scorchOuterRing(ServerLevel sl, BlockPos center, Warhead w, int step, int totalSteps) {
        CityPortalSavedData data = CityPortalSavedData.get(sl.getServer().overworld());
        boolean inCity = sl.dimension().equals(CityPortalManager.LOST_CITY_DIM);
        int innerR = w.craterRadius;
        int outerR = w.scorchRadius;
        double span = outerR - innerR;
        double rMin = innerR + span * step / totalSteps;
        double rMax = innerR + span * (step + 1) / totalSteps;

        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState coarseDirt = Blocks.COARSE_DIRT.defaultBlockState();
        BlockState basalt = Blocks.BASALT.defaultBlockState();
        BlockState blackstone = Blocks.BLACKSTONE.defaultBlockState();
        BlockState greenGlass = Blocks.GREEN_STAINED_GLASS.defaultBlockState();
        BlockState blackGlass = Blocks.BLACK_STAINED_GLASS.defaultBlockState();
        BlockState fire = Blocks.FIRE.defaultBlockState();
        BlockState soulFire = Blocks.SOUL_FIRE.defaultBlockState();
        Random rnd = new Random((center.asLong() ^ 0x5A5AL) + step * 313L);

        for (int dx = -outerR; dx <= outerR; dx++) {
            for (int dz = -outerR; dz <= outerR; dz++) {
                double hd = Math.hypot(dx, dz);
                if (hd < rMin || hd > rMax) continue;
                int wx = center.getX() + dx;
                int wz = center.getZ() + dz;
                if (isNearProtectedBase(data, inCity, wx, wz)) continue;
                if (com.skibidicraft.gmanmorph.portal.PlayerBaseManager.isInsideSavedBase(sl, wx, wz)) continue;

                double t = (hd - innerR) / Math.max(1.0, span); // 0 near crater rim, 1 at outer edge
                int topH = sl.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz);
                int minScan = Math.max(sl.getMinBuildHeight() + 2, Math.min(topH - 8, center.getY() - 10));
                int maxScan = Math.min(sl.getMaxBuildHeight() - 1, Math.max(topH + 2, center.getY() + 24));
                boolean scorchedSurface = false;

                for (int y = maxScan; y >= minScan; y--) {
                    BlockPos p = new BlockPos(wx, y, wz);
                    BlockState st = sl.getBlockState(p);
                    if (st.isAir()) continue;
                    Block b = st.getBlock();
                    if (b == Blocks.BEDROCK || b == Blocks.OBSIDIAN
                            || b instanceof NukeConsoleBlock || b instanceof CommandTerminalBlock || b instanceof AlphaTvBlock) {
                        continue;
                    }
                    if (st.getDestroySpeed(sl, p) < 0) continue;

                    // Vaporize foliage, snow, grass, flowers & shatter glass across the shockwave ring!
                    if (st.is(BlockTags.LEAVES) || st.is(BlockTags.FLOWERS) || st.is(BlockTags.SNOW)
                            || st.canBeReplaced() || b instanceof AbstractGlassBlock) {
                        sl.setBlock(p, air, 2);
                        continue;
                    }
                    if (st.is(BlockTags.LOGS)) {
                        if (t < 0.65) {
                            sl.setBlock(p, rnd.nextInt(3) == 0 ? basalt : air, 2);
                        }
                        continue;
                    }
                    if (!scorchedSurface) {
                        scorchedSurface = true;
                        int pick = rnd.nextInt(14);
                        if (t < 0.40 && pick == 0) {
                            sl.setBlock(p, w.plasma ? blackGlass : greenGlass, 2); // Vitrified trinitite!
                        } else if (t < 0.55) {
                            sl.setBlock(p, pick < 5 ? blackstone : (pick < 10 ? basalt : coarseDirt), 2);
                        } else if (b == Blocks.GRASS_BLOCK || b == Blocks.DIRT || b == Blocks.SAND || b == Blocks.RED_SAND) {
                            sl.setBlock(p, pick < 9 ? coarseDirt : basalt, 2);
                        }
                        if (t < 0.65 && rnd.nextInt(12) == 0 && sl.getBlockState(p.above()).isAir()) {
                            sl.setBlock(p.above(), w.plasma ? soulFire : fire, 2);
                        }
                        break;
                    }
                }
            }
        }
    }
}
