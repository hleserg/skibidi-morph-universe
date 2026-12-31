package com.skibidicraft.gmanmorph.portal;

import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.battle.BattleSetup;
import com.skibidicraft.gmanmorph.battle.TitanBattleManager;
import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.invasion.WorldSiegeManager;
import com.skibidicraft.gmanmorph.morph.GManAbilities;
import com.skibidicraft.gmanmorph.morph.GManSounds;
import com.skibidicraft.gmanmorph.morph.MorphManager;
import com.skibidicraft.gmanmorph.morph.TitleUtil;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import com.skibidicraft.gmanmorph.network.S2CSyncLocationsPacket;
import com.skibidicraft.gmanmorph.network.S2CSyncLocationsPacket.LandmarkSync;
import net.minecraftforge.network.PacketDistributor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public final class CityPortalManager {
    public static final ResourceKey<Level> LOST_CITY_DIM =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation("lostcities", "lostcity"));

    public static final Set<String> SKIBIDI_NAMESPACES = Set.of(
            "skibidi_toilet_vit", "dnz_skibiditoiletmod", "skibidi_craft", "fun_mod", "gman_morph"
    );

    private static final long COOLDOWN_MS = 4500L;

    private CityPortalManager() {}

    public static void syncLocations(ServerPlayer sp) {
        if (sp == null || sp.server == null) return;
        ServerLevel overworld = sp.server.overworld();
        CityPortalSavedData data = CityPortalSavedData.get(overworld);
        boolean hasCity = sp.server.getLevel(LOST_CITY_DIM) != null;
        BlockPos owHq = data.overworldHq != null ? data.overworldHq : data.standaloneHqPos;
        BlockPos cHq = data.cityHq != null ? data.cityHq : (data.cityPortal != null ? data.cityPortal.offset(18, 0, 0) : null);
        Map<String, LandmarkSync> lms = new LinkedHashMap<>();
        for (Map.Entry<String, CityPortalSavedData.LandmarkRecord> e : data.landmarks.entrySet()) {
            lms.put(e.getKey(), new LandmarkSync(e.getValue().pos, e.getValue().inCity));
        }
        PlayerBaseSavedData pbase = PlayerBaseSavedData.get(overworld);
        GManNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new S2CSyncLocationsPacket(hasCity, data.overworldPortal, owHq, data.cityPortal, cHq,
                        data.alphaBase, data.alphaInCity, lms, data.disableWildSpawns,
                        pbase.exists ? pbase.anchor : null,
                        pbase.exists ? pbase.dimId.toString() : "",
                        pbase.autoSave, pbase.radius));
    }

    public static int clearWildSkibidiMobs(ServerPlayer sp) {
        if (sp == null || sp.server == null) return 0;
        int removed = 0;
        for (ServerLevel sl : sp.server.getAllLevels()) {
            List<Mob> toDiscard = new ArrayList<>();
            for (Entity e : sl.getAllEntities()) {
                if (!(e instanceof Mob m)) continue;
                if (m instanceof BaseNpcEntity || BattleSetup.isPiece(m)) continue;
                if (m.getTags().contains(TitanBattleManager.DUMMY_TAG)) continue;
                if (m.getTags().contains(GManAbilities.ALLY_TAG)) continue;
                if (m.getTags().contains(TitanBattleManager.BATTLE_TAG)) continue;
                if (m.getTags().contains(WorldSiegeManager.SIEGE_TAG)) continue;
                if (m instanceof TamableAnimal ta && ta.isTame()) continue;
                ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(m.getType());
                if (key != null && SKIBIDI_NAMESPACES.contains(key.getNamespace())) {
                    toDiscard.add(m);
                }
            }
            for (Mob m : toDiscard) {
                m.discard();
                removed++;
            }
        }
        if (sp.level() instanceof ServerLevel sl) {
            sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.1f, 1.25f);
            S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                    sp.position().add(0, 0.5, 0), sp.getYRot(), 14.0f, 0x33EEFF, 20);
        }
        Component msg = Component.translatable("msg.gman_morph.wild_cleared", removed);
        sp.sendSystemMessage(msg);
        sp.displayClientMessage(msg, true);
        return removed;
    }

    public static void setWildSpawnsDisabled(ServerPlayer sp, boolean disabled) {
        if (sp == null || sp.server == null) return;
        CityPortalSavedData data = CityPortalSavedData.get(sp.server.overworld());
        data.disableWildSpawns = disabled;
        data.setDirty();
        syncLocationsToAll(sp.server);
        if (sp.level() instanceof ServerLevel sl) {
            sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 1.0f, disabled ? 0.85f : 1.25f);
        }
        Component msg = Component.translatable(disabled ? "msg.gman_morph.wild_spawns_off" : "msg.gman_morph.wild_spawns_on");
        sp.sendSystemMessage(msg);
        sp.displayClientMessage(msg, true);
    }

    public static void toggleWildSpawns(ServerPlayer sp) {
        if (sp == null || sp.server == null) return;
        CityPortalSavedData data = CityPortalSavedData.get(sp.server.overworld());
        setWildSpawnsDisabled(sp, !data.disableWildSpawns);
    }

    public static void syncLocationsToAll(MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            syncLocations(sp);
        }
    }

    public static BlockPos ensureOverworldPortal(ServerLevel overworld, @Nullable ServerPlayer announceTarget) {
        return ensureOverworldPortal(overworld, null, announceTarget);
    }

    public static BlockPos ensureOverworldPortal(ServerLevel overworld, @Nullable BlockPos avoidPlayerPos,
                                                 @Nullable ServerPlayer announceTarget) {
        CityPortalSavedData data = CityPortalSavedData.get(overworld);
        boolean hasCity = overworld.getServer().getLevel(LOST_CITY_DIM) != null;

        // Standalone mode (no Lost Cities mod): build the Alliance Command HQ v2 on-demand in a spaced district!
        if (!hasCity) {
            if (!data.standaloneHqBuilt || data.standaloneHqPos == null) {
                BlockPos spawn = overworld.getSharedSpawnPos();
                BlockPos chosen = findSpacedOverworldSpot(overworld, spawn, 140, -140, data, null, avoidPlayerPos);
                CityHQBuilder.buildHQ(overworld, chosen);
                data.standaloneHqPos = chosen;
                data.overworldHq = chosen;
                data.standaloneHqBuilt = true;
                data.hqVersion = 2;
                data.setDirty();
                GManMorphMod.LOGGER.info("Built Standalone Alliance Command HQ v2 at X={} Y={} Z={}",
                        chosen.getX(), chosen.getY(), chosen.getZ());
                syncLocationsToAll(overworld.getServer());
            }
            if (announceTarget != null && !data.announcedToPlayer) {
                BlockPos p = data.standaloneHqPos;
                MutableComponent msg = Component.translatable(
                        "msg.gman_morph.standalone_hq_spawn", p.getX(), p.getY(), p.getZ()).copy();
                MutableComponent tpBtn = Component.translatable("msg.gman_morph.hq_click_tp").copy()
                        .withStyle(style -> style
                                .withColor(ChatFormatting.GREEN)
                                .withBold(true)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/morph portal tp"))
                                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("/morph portal tp"))));
                announceTarget.sendSystemMessage(msg.append(Component.literal(" ")).append(tpBtn));
                data.announcedToPlayer = true;
                data.setDirty();
            }
            return data.standaloneHqPos;
        }

        if (data.overworldPortal == null) {
            BlockPos spawn = overworld.getSharedSpawnPos();
            BlockPos chosen = findSpacedOverworldSpot(overworld, spawn, 140, -140, data, null, avoidPlayerPos);
            CityPortalBuilder.buildArch(overworld, chosen, false);
            data.overworldPortal = chosen;
            data.overworldTerminalBuilt = true;
            data.setDirty();
            GManMorphMod.LOGGER.info("Built Giant Lost City Arch Portal at X={} Y={} Z={}",
                    chosen.getX(), chosen.getY(), chosen.getZ());
            syncLocationsToAll(overworld.getServer());
        } else if (!data.overworldTerminalBuilt) {
            // Upgrade existing v2.1/v2.2 saves with the Battle Director Command Terminal on the plaza!
            BlockPos termPos = data.overworldPortal.offset(7, 1, 6);
            overworld.setBlock(termPos.below(), net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 2);
            overworld.setBlock(termPos, com.skibidicraft.gmanmorph.registry.ModBlocks.COMMAND_TERMINAL.get().defaultBlockState()
                    .setValue(com.skibidicraft.gmanmorph.block.CommandTerminalBlock.FACING, net.minecraft.core.Direction.SOUTH)
                    .setValue(com.skibidicraft.gmanmorph.block.CommandTerminalBlock.ROLE, com.skibidicraft.gmanmorph.block.CommandTerminalBlock.TerminalRole.BATTLE), 2);
            data.overworldTerminalBuilt = true;
            data.setDirty();
        }
        if (announceTarget != null && !data.announcedToPlayer) {
            BlockPos p = data.overworldPortal;
            MutableComponent msg = Component.translatable(
                    "msg.gman_morph.portal_built_spawn", p.getX(), p.getY(), p.getZ()).copy();
            MutableComponent tpBtn = Component.translatable("msg.gman_morph.portal_click_tp").copy()
                    .withStyle(style -> style
                            .withColor(ChatFormatting.GREEN)
                            .withBold(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/morph portal tp"))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("/morph portal tp"))));
            announceTarget.sendSystemMessage(msg.append(Component.literal(" ")).append(tpBtn));
            data.announcedToPlayer = true;
            data.setDirty();
        }
        return data.overworldPortal;
    }

    public static BlockPos ensureCityPortal(ServerLevel cityLevel) {
        ServerLevel overworld = cityLevel.getServer().overworld();
        CityPortalSavedData data = CityPortalSavedData.get(overworld);
        if (data.cityPortal == null) {
            BlockPos chosen = findCityStreetSpot(cityLevel);
            CityPortalBuilder.buildArch(cityLevel, chosen, true);
            buildCityHqAndBridge(cityLevel, chosen);
            data.cityPortal = chosen;
            data.cityHq = chosen.offset(18, 0, 0);
            data.cityHqBuilt = true;
            data.hqVersion = 2;
            data.setDirty();
            GManMorphMod.LOGGER.info("Built Giant Return Arch Portal + Alliance HQ v2 in Lost City at X={} Y={} Z={}",
                    chosen.getX(), chosen.getY(), chosen.getZ());
            syncLocationsToAll(overworld.getServer());
        } else if (!data.cityHqBuilt || data.hqVersion < 2) {
            // Upgrade existing saves seamlessly to HQ v2 (5 terminals + cyan beacon + guards)!
            buildCityHqAndBridge(cityLevel, data.cityPortal);
            data.cityHq = data.cityPortal.offset(18, 0, 0);
            data.cityHqBuilt = true;
            data.hqVersion = 2;
            data.setDirty();
            GManMorphMod.LOGGER.info("Upgraded Lost City return arch with Alliance HQ v2 at X={} Y={} Z={}",
                    data.cityPortal.getX(), data.cityPortal.getY(), data.cityPortal.getZ());
            syncLocationsToAll(overworld.getServer());
        }
        return data.cityPortal;
    }

    private static void buildCityHqAndBridge(ServerLevel cityLevel, BlockPos archBase) {
        CityHQBuilder.buildHQ(cityLevel, archBase.offset(18, 0, 0));
        restoreCityBridge(cityLevel, archBase);
    }

    private static void restoreCityBridge(ServerLevel cityLevel, BlockPos archBase) {
        for (int wx = 9; wx <= 11; wx++) {
            for (int wz = -1; wz <= 1; wz++) {
                cityLevel.setBlock(archBase.offset(wx, 0, wz),
                        wz == 0 ? net.minecraft.world.level.block.Blocks.SEA_LANTERN.defaultBlockState()
                                : net.minecraft.world.level.block.Blocks.CYAN_CONCRETE.defaultBlockState(), 2);
            }
        }
    }

    private static void cleanupAftermath(ServerLevel level, AABB box, boolean sweepHostileMobs) {
        for (Entity e : level.getEntitiesOfClass(Entity.class, box, ent ->
                ent instanceof ItemEntity
                        || ent instanceof ExperienceOrb
                        || ent instanceof Projectile
                        || ent instanceof PrimedTnt
                        || ent instanceof FallingBlockEntity
                        || (sweepHostileMobs && ent instanceof Mob m
                                && !(m instanceof BaseNpcEntity) && !BattleSetup.isPiece(m)
                                && !(m instanceof TamableAnimal ta && ta.isTame())))) {
            e.discard();
        }
    }

    private static void rescueStuckPlayers(ServerLevel level, AABB box, Vec3 safeSpot, float yaw) {
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            BlockPos bp = p.blockPosition();
            if (!level.getBlockState(bp).isAir() || !level.getBlockState(bp.above()).isAir()) {
                p.teleportTo(level, safeSpot.x, safeSpot.y, safeSpot.z, yaw, 0.0f);
                p.fallDistance = 0.0f;
            }
        }
    }

    private static boolean isNaturalTerrain(Block b) {
        return b == Blocks.GRASS_BLOCK || b == Blocks.DIRT || b == Blocks.COARSE_DIRT
                || b == Blocks.PODZOL || b == Blocks.SAND || b == Blocks.RED_SAND
                || b == Blocks.STONE || b == Blocks.SNOW_BLOCK || b == Blocks.GRAVEL
                || b == Blocks.MYCELIUM || b == Blocks.TERRACOTTA;
    }

    private static BlockPos findCleanOverworldSpot(ServerLevel level, BlockPos spawn) {
        int[][] offsets = {
                {0, -24}, {22, -16}, {-22, -16}, {26, 0}, {-26, 0},
                {0, 26}, {24, 24}, {-24, 24}, {34, -18}, {-34, -18},
                {40, 0}, {-40, 0}, {0, -40}
        };
        BlockPos dryFallback = null;
        BlockPos anyFallback = null;
        for (int[] off : offsets) {
            int x = spawn.getX() + off[0];
            int z = spawn.getZ() + off[1];
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y < level.getMinBuildHeight() + 4) y = spawn.getY();
            BlockPos cand = new BlockPos(x, y, z);
            if (anyFallback == null) anyFallback = cand;
            BlockState below = level.getBlockState(cand.below());
            if (below.getFluidState().isEmpty() && y >= 62 && y <= 140) {
                if (dryFallback == null) dryFallback = cand;
                if (isNaturalTerrain(below.getBlock())) {
                    return cand;
                }
            }
        }
        if (dryFallback != null) return dryFallback;
        return anyFallback != null ? anyFallback : spawn.offset(0, 0, -24);
    }

    private static BlockPos findCityStreetSpot(ServerLevel cityLevel) {
        // Prefer Lost City street elevation (~71..78) rather than rooftop of a tall skyscraper
        int[] coords = {0, 16, -16, 32, -32, 48, -48, 64, -64};
        BlockPos best = null;
        int bestScore = Integer.MAX_VALUE;
        for (int x : coords) {
            for (int z : coords) {
                int y = cityLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockState below = cityLevel.getBlockState(new BlockPos(x, Math.max(1, y - 1), z));
                int penalty = below.getFluidState().isEmpty() ? 0 : 120;
                int distPenalty = (Math.abs(x) + Math.abs(z)) / 8;
                int elevDiff = Math.abs(y - 72);
                int score = elevDiff * 4 + distPenalty + penalty;
                if (score < bestScore) {
                    bestScore = score;
                    best = new BlockPos(x, Math.max(71, Math.min(y, 110)), z);
                }
            }
        }
        return best != null ? best : new BlockPos(0, 72, 0);
    }

    public static BlockPos buildPortalNearPlayer(ServerPlayer sp) {
        ServerLevel sl = (ServerLevel) sp.level();
        Vec3 lookH = new Vec3(sp.getLookAngle().x, 0, sp.getLookAngle().z);
        if (lookH.lengthSqr() < 0.01) lookH = new Vec3(0, 0, -1);
        Vec3 ahead = sp.position().add(lookH.normalize().scale(18.0));
        int x = (int) Math.floor(ahead.x);
        int z = (int) Math.floor(ahead.z);
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y < sl.getMinBuildHeight() + 4) y = (int) Math.floor(sp.getY());
        BlockPos base = new BlockPos(x, y, z);

        boolean isCity = sl.dimension().equals(LOST_CITY_DIM);
        CityPortalBuilder.buildArch(sl, base, isCity);

        CityPortalSavedData data = CityPortalSavedData.get(sp.server.overworld());
        if (isCity) {
            data.cityPortal = base;
        } else if (sl.dimension().equals(Level.OVERWORLD)) {
            data.overworldPortal = base;
        }
        data.setDirty();
        syncLocationsToAll(sp.server);

        sl.playSound(null, base.getX() + 0.5, base.getY() + 4.0, base.getZ() + 0.5,
                SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.4f, 0.9f);
        S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                new Vec3(base.getX() + 0.5, base.getY() + 3.0, base.getZ() + 0.5),
                sp.getYRot(), 16.0f, isCity ? 0x33FF88 : 0x22DDFF, 28);
        sp.sendSystemMessage(Component.translatable(
                "msg.gman_morph.portal_built_here", base.getX(), base.getY(), base.getZ()));
        return base;
    }

    public static void teleportToOverworldArch(ServerPlayer sp) {
        ServerLevel overworld = sp.server.overworld();
        boolean hasCity = sp.server.getLevel(LOST_CITY_DIM) != null;
        BlockPos avoid = sp.level().dimension().equals(Level.OVERWORLD) ? sp.blockPosition() : null;
        BlockPos arch = ensureOverworldPortal(overworld, avoid, null);
        double zOff = hasCity ? 6.5 : 9.5;
        Vec3 dst = new Vec3(arch.getX() + 0.5, arch.getY() + 1.1, arch.getZ() + zOff);
        sp.getPersistentData().putLong("gman_city_portal_cd_ms", System.currentTimeMillis() + COOLDOWN_MS);
        if (!sp.level().dimension().equals(Level.OVERWORLD)) {
            sp.changeDimension(overworld, new CityTeleporter(dst, 180.0f));
        } else {
            sp.teleportTo(overworld, dst.x, dst.y, dst.z, 180.0f, 0.0f);
        }
        sp.fallDistance = 0.0f;
        MorphManager.loadFromPersistent(sp);
        sp.refreshDimensions();
        sp.displayClientMessage(Component.translatable(
                "msg.gman_morph.portal_tp_spawn", arch.getX(), arch.getY(), arch.getZ()), false);
        GManSounds.playTeleport(sp);
        syncLocations(sp);
    }

    public static void teleportToAllianceHQ(ServerPlayer sp) {
        ServerLevel overworld = sp.server.overworld();
        CityPortalSavedData data = CityPortalSavedData.get(overworld);
        ServerLevel cityLevel = sp.server.getLevel(LOST_CITY_DIM);
        ServerLevel targetLevel;
        BlockPos hqPos;
        if (cityLevel != null) {
            BlockPos cityArch = ensureCityPortal(cityLevel);
            hqPos = data.cityHq != null ? data.cityHq : cityArch.offset(18, 0, 0);
            targetLevel = cityLevel;
        } else {
            BlockPos avoid = sp.level().dimension().equals(Level.OVERWORLD) ? sp.blockPosition() : null;
            BlockPos fallback = ensureOverworldPortal(overworld, avoid, null);
            hqPos = data.overworldHq != null ? data.overworldHq : fallback;
            targetLevel = overworld;
        }
        Vec3 dst = new Vec3(hqPos.getX() + 0.5, hqPos.getY() + 1.1, hqPos.getZ() + 9.5);
        sp.getPersistentData().putLong("gman_city_portal_cd_ms", System.currentTimeMillis() + COOLDOWN_MS);
        if (!sp.level().dimension().equals(targetLevel.dimension())) {
            sp.changeDimension(targetLevel, new CityTeleporter(dst, 180.0f));
        } else {
            sp.teleportTo(targetLevel, dst.x, dst.y, dst.z, 180.0f, 0.0f);
        }
        sp.fallDistance = 0.0f;
        MorphManager.loadFromPersistent(sp);
        sp.refreshDimensions();
        S2CSpawnEffectPacket.send(targetLevel, EffectKind.WARP_RING, dst.add(0, 1.5, -2.0), 180.0f, 4.0f, 0xFFD93D, 18);
        sp.displayClientMessage(Component.translatable("msg.gman_morph.tp_hq", hqPos.getX(), hqPos.getY(), hqPos.getZ()), false);
        GManSounds.playTeleport(sp);
        syncLocations(sp);
    }

    public static BlockPos ensureAlphaHillsBase(ServerLevel overworld, @Nullable ServerPlayer announceTarget) {
        return ensureAlphaHillsBase(overworld, null, announceTarget);
    }

    public static BlockPos ensureAlphaHillsBase(ServerLevel overworld, @Nullable BlockPos avoidPlayerPos,
                                                @Nullable ServerPlayer announceTarget) {
        CityPortalSavedData data = CityPortalSavedData.get(overworld);
        if (data.alphaBase == null || data.alphaVersion < AlphaHillsBaseBuilder.ALPHA_VERSION) {
            BlockPos spawn = overworld.getSharedSpawnPos();
            BlockPos chosen = (data.alphaBase != null && !data.alphaInCity)
                    ? data.alphaBase
                    : findSpacedOverworldSpot(overworld, spawn, -160, -140, data, null, avoidPlayerPos);
            ServerLevel buildLevel = (data.alphaInCity && overworld.getServer().getLevel(LOST_CITY_DIM) != null)
                    ? overworld.getServer().getLevel(LOST_CITY_DIM)
                    : overworld;
            if (buildLevel != overworld && data.alphaBase != null) {
                chosen = data.alphaBase;
            }
            data.alphaResetGen++;
            AlphaHillsBaseBuilder.buildBase(buildLevel, chosen, data.alphaResetGen);
            data.alphaBase = chosen;
            data.alphaInCity = (buildLevel != overworld);
            data.alphaVersion = AlphaHillsBaseBuilder.ALPHA_VERSION;
            data.setDirty();
            GManMorphMod.LOGGER.info("Built Alpha Hills Base (TV & G-Man) at X={} Y={} Z={}",
                    chosen.getX(), chosen.getY(), chosen.getZ());
            syncLocationsToAll(overworld.getServer());
        }
        if (announceTarget != null && !data.announcedAlpha && data.alphaBase != null) {
            BlockPos p = data.alphaBase;
            MutableComponent msg = Component.translatable(
                    "msg.gman_morph.alpha_spawn_announce", p.getX(), p.getY(), p.getZ()).copy();
            MutableComponent tpBtn = Component.translatable("msg.gman_morph.alpha_click_tp").copy()
                    .withStyle(style -> style
                            .withColor(ChatFormatting.GREEN)
                            .withBold(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/morph alpha tp"))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("/morph alpha tp"))));
            announceTarget.sendSystemMessage(msg.append(Component.literal(" ")).append(tpBtn));
            data.announcedAlpha = true;
            data.setDirty();
        }
        return data.alphaBase;
    }

    private static BlockPos findAlphaBaseSpot(ServerLevel level, BlockPos spawn,
                                              @Nullable BlockPos avoid1, @Nullable BlockPos avoid2) {
        int[][] offsets = {
                {54, -42}, {-54, -42}, {58, 36}, {-58, 36}, {0, -68},
                {72, 0}, {-72, 0}, {0, 68}, {76, -56}, {-76, -56},
                {84, 48}, {-84, 48}, {0, -88}, {96, 0}, {-96, 0}
        };
        BlockPos dryFallback = null;
        BlockPos anyFallback = null;
        for (int[] off : offsets) {
            int x = spawn.getX() + off[0];
            int z = spawn.getZ() + off[1];
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y < level.getMinBuildHeight() + 4) y = spawn.getY();
            BlockPos cand = new BlockPos(x, y, z);
            if (avoid1 != null && Math.hypot(x - avoid1.getX(), z - avoid1.getZ()) < 42.0) continue;
            if (avoid2 != null && Math.hypot(x - avoid2.getX(), z - avoid2.getZ()) < 42.0) continue;
            if (anyFallback == null) anyFallback = cand;
            BlockState below = level.getBlockState(cand.below());
            if (below.getFluidState().isEmpty() && y >= 62 && y <= 140) {
                if (dryFallback == null) dryFallback = cand;
                if (isNaturalTerrain(below.getBlock())) {
                    return cand;
                }
            }
        }
        if (dryFallback != null) return dryFallback;
        return anyFallback != null ? anyFallback : spawn.offset(56, 0, -44);
    }

    public static void teleportToAlphaHills(ServerPlayer sp) {
        ServerLevel overworld = sp.server.overworld();
        CityPortalSavedData data = CityPortalSavedData.get(overworld);
        BlockPos avoid = sp.level().dimension().equals(Level.OVERWORLD) ? sp.blockPosition() : null;
        BlockPos alphaPos = ensureAlphaHillsBase(overworld, avoid, null);
        ServerLevel targetLevel = (data.alphaInCity && sp.server.getLevel(LOST_CITY_DIM) != null)
                ? sp.server.getLevel(LOST_CITY_DIM)
                : overworld;
        Vec3 dst = new Vec3(alphaPos.getX() + 0.5, alphaPos.getY() + 1.1, alphaPos.getZ() + 10.5);
        sp.getPersistentData().putLong("gman_city_portal_cd_ms", System.currentTimeMillis() + COOLDOWN_MS);
        if (!sp.level().dimension().equals(targetLevel.dimension())) {
            sp.changeDimension(targetLevel, new CityTeleporter(dst, 180.0f));
        } else {
            sp.teleportTo(targetLevel, dst.x, dst.y, dst.z, 180.0f, 0.0f);
        }
        sp.fallDistance = 0.0f;
        MorphManager.loadFromPersistent(sp);
        sp.refreshDimensions();
        S2CSpawnEffectPacket.send(targetLevel, EffectKind.WARP_RING, dst.add(0, 1.5, -2.0), 180.0f, 4.5f, 0x55FF66, 20);
        sp.displayClientMessage(Component.translatable("msg.gman_morph.tp_alpha",
                alphaPos.getX(), alphaPos.getY(), alphaPos.getZ()), false);
        GManSounds.playTeleport(sp);
        syncLocations(sp);
    }

    public static void resetAlphaHillsBase(ServerPlayer sp) {
        ServerLevel overworld = sp.server.overworld();
        CityPortalSavedData data = CityPortalSavedData.get(overworld);
        BlockPos avoid = sp.level().dimension().equals(Level.OVERWORLD) ? sp.blockPosition() : null;
        BlockPos pos = ensureAlphaHillsBase(overworld, avoid, null);
        ServerLevel targetLevel = (data.alphaInCity && sp.server.getLevel(LOST_CITY_DIM) != null)
                ? sp.server.getLevel(LOST_CITY_DIM)
                : overworld;
        data.alphaResetGen++;
        data.setDirty();

        int bx = pos.getX(), by = pos.getY(), bz = pos.getZ();
        AABB box = new AABB(bx - 17, by - 2, bz - 22, bx + 17, by + 24, bz + 19);
        cleanupAftermath(targetLevel, box, true);
        AlphaHillsBaseBuilder.buildBase(targetLevel, pos, data.alphaResetGen);
        rescueStuckPlayers(targetLevel, box, new Vec3(bx + 0.5, by + 1.1, bz + 10.5), 180.0f);

        targetLevel.playSound(null, bx + 0.5, by + 2.0, bz + 0.5,
                SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.4f, 1.1f);
        S2CSpawnEffectPacket.send(targetLevel, EffectKind.SHOCKWAVE_RING,
                new Vec3(bx + 0.5, by + 2.5, bz + 0.5), 180.0f, 20.0f, 0x55FF66, 26);
        syncLocationsToAll(sp.server);
        sp.displayClientMessage(Component.translatable("msg.gman_morph.alpha_reset", bx, by, bz), false);
    }

    public static void resetAllianceHQ(ServerPlayer sp) {
        ServerLevel overworld = sp.server.overworld();
        CityPortalSavedData data = CityPortalSavedData.get(overworld);
        ServerLevel cityLevel = sp.server.getLevel(LOST_CITY_DIM);
        ServerLevel targetLevel;
        BlockPos hqPos;
        if ((sp.level().dimension().equals(Level.OVERWORLD) && data.overworldHq != null) || cityLevel == null) {
            targetLevel = overworld;
            if (data.overworldHq != null) {
                hqPos = data.overworldHq;
            } else {
                BlockPos avoid = sp.level().dimension().equals(Level.OVERWORLD) ? sp.blockPosition() : null;
                hqPos = ensureOverworldPortal(overworld, avoid, null);
            }
        } else {
            targetLevel = cityLevel;
            BlockPos cityArch = ensureCityPortal(cityLevel);
            hqPos = data.cityHq != null ? data.cityHq : cityArch.offset(18, 0, 0);
        }

        int hx = hqPos.getX(), hy = hqPos.getY(), hz = hqPos.getZ();
        AABB box = new AABB(hx - 9, hy - 2, hz - 9, hx + 9, hy + 14, hz + 9);
        cleanupAftermath(targetLevel, box, true);
        CityHQBuilder.buildHQ(targetLevel, hqPos);
        if (targetLevel == cityLevel && data.cityPortal != null && hqPos.equals(data.cityPortal.offset(18, 0, 0))) {
            restoreCityBridge(cityLevel, data.cityPortal);
        }
        rescueStuckPlayers(targetLevel, box, new Vec3(hx + 0.5, hy + 1.1, hz + 4.5), 180.0f);

        targetLevel.playSound(null, hx + 0.5, hy + 2.0, hz + 0.5,
                SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.4f, 1.15f);
        S2CSpawnEffectPacket.send(targetLevel, EffectKind.SHOCKWAVE_RING,
                new Vec3(hx + 0.5, hy + 2.0, hz + 0.5), 180.0f, 14.0f, 0x22DDFF, 24);
        syncLocationsToAll(sp.server);
        sp.displayClientMessage(Component.translatable("msg.gman_morph.hq_reset", hx, hy, hz), false);
    }

    public static void resetOverworldPortal(ServerPlayer sp) {
        ServerLevel overworld = sp.server.overworld();
        boolean hasCity = sp.server.getLevel(LOST_CITY_DIM) != null;
        if (!hasCity) {
            resetAllianceHQ(sp);
            return;
        }
        BlockPos avoid = sp.level().dimension().equals(Level.OVERWORLD) ? sp.blockPosition() : null;
        BlockPos pos = ensureOverworldPortal(overworld, avoid, null);
        int px = pos.getX(), py = pos.getY(), pz = pos.getZ();
        AABB box = new AABB(px - 10, py - 2, pz - 8, px + 10, py + 23, pz + 10);
        cleanupAftermath(overworld, box, false);
        CityPortalBuilder.buildArch(overworld, pos, false);
        rescueStuckPlayers(overworld, box, new Vec3(px + 0.5, py + 1.1, pz + 6.5), 180.0f);

        overworld.playSound(null, px + 0.5, py + 3.0, pz + 0.5,
                SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.4f, 1.0f);
        S2CSpawnEffectPacket.send(overworld, EffectKind.SHOCKWAVE_RING,
                new Vec3(px + 0.5, py + 3.0, pz + 0.5), 180.0f, 16.0f, 0x22DDFF, 24);
        syncLocationsToAll(sp.server);
        sp.displayClientMessage(Component.translatable("msg.gman_morph.portal_reset", px, py, pz), false);
    }

    public static void resetCityPortal(ServerPlayer sp) {
        ServerLevel cityLevel = sp.server.getLevel(LOST_CITY_DIM);
        if (cityLevel == null) {
            sp.displayClientMessage(Component.translatable("msg.gman_morph.portal_no_city_dim"), false);
            return;
        }
        CityPortalSavedData data = CityPortalSavedData.get(sp.server.overworld());
        BlockPos pos = ensureCityPortal(cityLevel);
        int px = pos.getX(), py = pos.getY(), pz = pos.getZ();
        AABB box = new AABB(px - 10, py - 2, pz - 8, px + 10, py + 23, pz + 10);
        cleanupAftermath(cityLevel, box, false);
        CityPortalBuilder.buildArch(cityLevel, pos, true);
        if (data.cityHq != null && data.cityHq.equals(pos.offset(18, 0, 0))) {
            restoreCityBridge(cityLevel, pos);
        }
        rescueStuckPlayers(cityLevel, box, new Vec3(px + 0.5, py + 1.1, pz + 6.5), 180.0f);

        cityLevel.playSound(null, px + 0.5, py + 3.0, pz + 0.5,
                SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.4f, 1.0f);
        S2CSpawnEffectPacket.send(cityLevel, EffectKind.SHOCKWAVE_RING,
                new Vec3(px + 0.5, py + 3.0, pz + 0.5), 180.0f, 16.0f, 0x44FF88, 24);
        syncLocationsToAll(sp.server);
        sp.displayClientMessage(Component.translatable("msg.gman_morph.city_reset", px, py, pz), false);
    }

    private static void dispatchBuildLandmark(ServerLevel level, BlockPos pos, LandmarkKind kind, int buildGen) {
        switch (kind) {
            case CAMERA_BASE -> SkibidiFactionBasesBuilder.buildCameraBase(level, pos, buildGen);
            case TV_BASE -> SkibidiFactionBasesBuilder.buildTvBase(level, pos, buildGen);
            case SPEAKER_BASE -> SkibidiFactionBasesBuilder.buildSpeakerBase(level, pos, buildGen);
            case ASTRO_CITADEL -> SkibidiFactionBasesBuilder.buildAstroCitadel(level, pos, buildGen);
            case SKIBIDI_CATHEDRAL -> SkibidiMemeLandmarksBuilder.buildCathedral(level, pos, buildGen);
            case EP1_BATHROOM -> SkibidiMemeLandmarksBuilder.buildEp1Bathroom(level, pos, buildGen);
            case SOVIET_SILO -> SovietMissileBaseBuilder.buildSovietBase(level, pos, buildGen);
            case PALACE -> new PalaceBuilder(level, pos, buildGen).build();
            case RED_CANYON, SKY_CITY, FIRE_CRATER, TITAN_VALLEY -> ExpeditionBuilder.build(level, pos, kind, buildGen);
        }
    }

    private static boolean farFromAllExisting(ServerLevel overworld, CityPortalSavedData data, int x, int z,
                                              @Nullable String skipId, @Nullable BlockPos playerPos) {
        BlockPos[] fixed = {
                data.overworldPortal,
                data.overworldHq,
                data.standaloneHqPos,
                data.alphaInCity ? null : data.alphaBase
        };
        for (BlockPos p : fixed) {
            if (p != null && Math.hypot(x - p.getX(), z - p.getZ()) < 140.0) return false;
        }
        for (Map.Entry<String, CityPortalSavedData.LandmarkRecord> e : data.landmarks.entrySet()) {
            if (e.getKey().equals(skipId) || e.getValue().inCity) continue;
            BlockPos p = e.getValue().pos;
            if (Math.hypot(x - p.getX(), z - p.getZ()) < 140.0) return false;
        }
        PlayerBaseSavedData pb = PlayerBaseSavedData.get(overworld);
        if (pb.exists && pb.dimId.equals(Level.OVERWORLD.location())
                && Math.hypot(x - pb.anchor.getX(), z - pb.anchor.getZ()) < 160.0) {
            return false;
        }
        if (playerPos != null && Math.hypot(x - playerPos.getX(), z - playerPos.getZ()) < 120.0) {
            return false;
        }
        return true;
    }

    private static BlockPos findSpacedOverworldSpot(ServerLevel level, BlockPos center,
                                                    int prefOffX, int prefOffZ,
                                                    CityPortalSavedData data,
                                                    @Nullable String skipId,
                                                    @Nullable BlockPos playerPos) {
        int[] rings = {0, 64, 128, 192, 256, 320};
        int[][] dirs = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};
        BlockPos dryFallback = null;
        BlockPos anyFallback = null;
        for (int r : rings) {
            int[][] ringDirs = (r == 0) ? new int[][]{{0, 0}} : dirs;
            for (int[] d : ringDirs) {
                int x = center.getX() + prefOffX + d[0] * r;
                int z = center.getZ() + prefOffZ + d[1] * r;
                if (!farFromAllExisting(level, data, x, z, skipId, playerPos)) continue;
                level.getChunk(x >> 4, z >> 4);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (y < level.getMinBuildHeight() + 4) y = center.getY();
                BlockPos cand = new BlockPos(x, y, z);
                if (anyFallback == null) anyFallback = cand;
                BlockState below = level.getBlockState(cand.below());
                if (below.getFluidState().isEmpty() && y >= 62 && y <= 135) {
                    if (dryFallback == null) dryFallback = cand;
                    if (isNaturalTerrain(below.getBlock())) {
                        return cand;
                    }
                }
            }
        }
        if (dryFallback != null) return dryFallback;
        if (anyFallback != null) return anyFallback;
        int fx = center.getX() + prefOffX;
        int fz = center.getZ() + prefOffZ;
        for (int step = 0; step < 6 && !farFromAllExisting(level, data, fx, fz, skipId, playerPos); step++) {
            fx += 160;
            fz += 160;
        }
        level.getChunk(fx >> 4, fz >> 4);
        int fy = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fx, fz);
        if (fy < level.getMinBuildHeight() + 4) fy = center.getY();
        return new BlockPos(fx, fy, fz);
    }

    @Nullable
    private static CityPortalSavedData.LandmarkRecord ensureLandmark(ServerLevel overworld, LandmarkKind kind,
                                                                     @Nullable BlockPos avoidPlayerPos,
                                                                     boolean[] freshlyBuiltOut) {
        CityPortalSavedData data = CityPortalSavedData.get(overworld);
        CityPortalSavedData.LandmarkRecord existing = data.landmarks.get(kind.id);
        if (existing != null) {
            freshlyBuiltOut[0] = false;
            return existing;
        }
        BlockPos chosen = findSpacedOverworldSpot(overworld, overworld.getSharedSpawnPos(),
                kind.defaultOffX, kind.defaultOffZ, data, kind.id, avoidPlayerPos);
        if (kind.isExpedition()) {
            chosen = ExpeditionBuilder.findFloor(overworld, chosen, kind);
            if (chosen == null) return null;
        }
        dispatchBuildLandmark(overworld, chosen, kind, 1);
        CityPortalSavedData.LandmarkRecord rec = new CityPortalSavedData.LandmarkRecord(chosen, false, 1);
        data.landmarks.put(kind.id, rec);
        data.setDirty();
        freshlyBuiltOut[0] = true;
        GManMorphMod.LOGGER.info("Built Skibidi Landmark {} at X={} Y={} Z={}",
                kind.id, chosen.getX(), chosen.getY(), chosen.getZ());
        syncLocationsToAll(overworld.getServer());
        return rec;
    }

    public static void teleportToLandmark(ServerPlayer sp, LandmarkKind kind) {
        ServerLevel overworld = sp.server.overworld();
        BlockPos avoid = sp.level().dimension().equals(Level.OVERWORLD) ? sp.blockPosition() : null;
        boolean[] fresh = {false};
        CityPortalSavedData.LandmarkRecord rec = ensureLandmark(overworld, kind, avoid, fresh);
        if (rec == null) {
            sp.displayClientMessage(Component.translatable("msg.gman_morph.no_space"), false);
            return;
        }
        ServerLevel targetLevel = (rec.inCity && sp.server.getLevel(LOST_CITY_DIM) != null)
                ? sp.server.getLevel(LOST_CITY_DIM)
                : overworld;
        BlockPos pos = rec.pos;
        Vec3 dst = new Vec3(pos.getX() + kind.tpOffsetX, pos.getY() + 1.1, pos.getZ() + kind.tpOffsetZ);
        sp.getPersistentData().putLong("gman_city_portal_cd_ms", System.currentTimeMillis() + COOLDOWN_MS);
        if (!sp.level().dimension().equals(targetLevel.dimension())) {
            sp.changeDimension(targetLevel, new CityTeleporter(dst, kind.tpYaw));
        } else {
            sp.teleportTo(targetLevel, dst.x, dst.y, dst.z, kind.tpYaw, 0.0f);
        }
        sp.fallDistance = 0.0f;
        MorphManager.loadFromPersistent(sp);
        sp.refreshDimensions();
        S2CSpawnEffectPacket.send(targetLevel, EffectKind.WARP_RING, dst.add(0, 1.5, -2.0),
                kind.tpYaw, 4.5f, kind.colorRgb, 20);
        GManSounds.playTeleport(sp);
        Component name = Component.translatable(kind.langBase());
        sp.displayClientMessage(Component.translatable("msg.gman_morph.landmark_tp", name, pos.getX(), pos.getY(), pos.getZ()), false);
        if (kind == LandmarkKind.PALACE) sp.sendSystemMessage(Component.translatable("palace.gman_morph.welcome"));
        if (fresh[0]) {
            TitleUtil.sendTitle(sp,
                    Component.literal(kind.chatColor + "★ ").append(name),
                    Component.translatable(kind.langBase() + ".sub"),
                    6, 48, 12);
        }
        syncLocations(sp);
    }

    public static void resetLandmark(ServerPlayer sp, LandmarkKind kind) {
        ServerLevel overworld = sp.server.overworld();
        CityPortalSavedData data = CityPortalSavedData.get(overworld);
        BlockPos avoid = sp.level().dimension().equals(Level.OVERWORLD) ? sp.blockPosition() : null;
        boolean[] fresh = {false};
        CityPortalSavedData.LandmarkRecord rec = ensureLandmark(overworld, kind, avoid, fresh);
        if (rec == null) {
            sp.displayClientMessage(Component.translatable("msg.gman_morph.no_space"), false);
            return;
        }
        ServerLevel targetLevel = (rec.inCity && sp.server.getLevel(LOST_CITY_DIM) != null)
                ? sp.server.getLevel(LOST_CITY_DIM)
                : overworld;
        if (!fresh[0]) rec.resetGen++;
        data.setDirty();

        BlockPos pos = rec.pos;
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        AABB box = new AABB(x - kind.halfX, y - 2, z - kind.halfZ,
                x + kind.halfX, y + kind.maxHeight, z + kind.halfZ);
        if (!fresh[0]) {
            if (!kind.isExpedition()) cleanupAftermath(targetLevel, box, true);
            dispatchBuildLandmark(targetLevel, pos, kind, rec.resetGen);
        }
        rescueStuckPlayers(targetLevel, box,
                new Vec3(x + kind.tpOffsetX, y + 1.1, z + kind.tpOffsetZ), kind.tpYaw);

        targetLevel.playSound(null, x + 0.5, y + 2.0, z + 0.5,
                SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.4f, 1.1f);
        S2CSpawnEffectPacket.send(targetLevel, EffectKind.SHOCKWAVE_RING,
                new Vec3(x + 0.5, y + 2.2, z + 0.5), kind.tpYaw, 18.0f, kind.colorRgb, 26);
        syncLocationsToAll(sp.server);
        sp.displayClientMessage(Component.translatable("msg.gman_morph.landmark_reset",
                Component.translatable(kind.langBase()), x, y, z), false);
    }

    public static BlockPos buildLandmarkNearPlayer(ServerPlayer sp, LandmarkKind kind) {
        ServerLevel sl = (ServerLevel) sp.level();
        Vec3 lookH = new Vec3(sp.getLookAngle().x, 0, sp.getLookAngle().z);
        if (lookH.lengthSqr() < 0.01) lookH = new Vec3(0, 0, -1);
        Vec3 ahead = sp.position().add(lookH.normalize().scale(kind.buildDistance));
        int x = (int) Math.floor(ahead.x);
        int z = (int) Math.floor(ahead.z);
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y < sl.getMinBuildHeight() + 4) y = (int) Math.floor(sp.getY());
        BlockPos pos = new BlockPos(x, y, z);
        if (kind.isExpedition()) {
            BlockPos floor = ExpeditionBuilder.findFloor(sl, pos, kind);
            if (floor == null || (!sl.dimension().equals(Level.OVERWORLD) && !sl.dimension().equals(LOST_CITY_DIM))) {
                sp.displayClientMessage(Component.translatable("msg.gman_morph.no_space"), false);
                return pos;
            }
            pos = floor;
            y = floor.getY();
        }

        CityPortalSavedData data = CityPortalSavedData.get(sp.server.overworld());
        CityPortalSavedData.LandmarkRecord prev = data.landmarks.get(kind.id);
        int nextGen = (prev == null ? 0 : prev.resetGen) + 1;
        dispatchBuildLandmark(sl, pos, kind, nextGen);
        data.landmarks.put(kind.id, new CityPortalSavedData.LandmarkRecord(pos, sl.dimension().equals(LOST_CITY_DIM), nextGen));
        data.setDirty();
        syncLocationsToAll(sp.server);

        S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                new Vec3(x + 0.5, y + 2.5, z + 0.5), sp.getYRot(), 18.0f, kind.colorRgb, 26);
        GManSounds.playMorph(sp, MorphManager.get(sp).def());
        sp.sendSystemMessage(Component.translatable("msg.gman_morph.landmark_built",
                Component.translatable(kind.langBase()), x, y, z));
        return pos;
    }

    public static void teleportToCityArch(ServerPlayer sp) {
        ServerLevel cityLevel = sp.server.getLevel(LOST_CITY_DIM);
        if (cityLevel == null) {
            sp.displayClientMessage(Component.translatable("msg.gman_morph.portal_no_city_dim"), false);
            return;
        }
        BlockPos cityArch = ensureCityPortal(cityLevel);
        Vec3 dst = new Vec3(cityArch.getX() + 0.5, cityArch.getY() + 1.1, cityArch.getZ() + 6.5);
        sp.getPersistentData().putLong("gman_city_portal_cd_ms", System.currentTimeMillis() + COOLDOWN_MS);
        if (!sp.level().dimension().equals(LOST_CITY_DIM)) {
            sp.changeDimension(cityLevel, new CityTeleporter(dst, 180.0f));
        } else {
            sp.teleportTo(cityLevel, dst.x, dst.y, dst.z, 180.0f, 0.0f);
        }
        sp.fallDistance = 0.0f;
        MorphManager.loadFromPersistent(sp);
        sp.refreshDimensions();
        S2CSpawnEffectPacket.send(cityLevel, EffectKind.WARP_RING, dst.add(0, 2.0, -2.0), 180.0f, 6.0f, 0x33FF88, 20);
        sp.displayClientMessage(Component.translatable("msg.gman_morph.portal_arrived_city"), false);
        GManSounds.playTeleport(sp);
        syncLocations(sp);
    }

    public static void teleportThroughPortal(ServerPlayer sp, BlockPos enteredPos) {
        MinecraftServer server = sp.server;
        boolean currentlyInCity = sp.level().dimension().equals(LOST_CITY_DIM);
        ServerLevel targetLevel = currentlyInCity ? server.overworld() : server.getLevel(LOST_CITY_DIM);
        if (targetLevel == null) {
            sp.getPersistentData().putLong("gman_city_portal_cd_ms", System.currentTimeMillis() + 3000L);
            sp.displayClientMessage(Component.translatable("msg.gman_morph.portal_no_city_dim"), false);
            return;
        }

        BlockPos destArch = currentlyInCity
                ? ensureOverworldPortal(targetLevel, null)
                : ensureCityPortal(targetLevel);

        // Land 6 blocks in front of the arch curtain so even Titans clear the portal completely
        Vec3 destVec = new Vec3(destArch.getX() + 0.5, destArch.getY() + 1.1, destArch.getZ() + 6.0);
        long cdUntil = System.currentTimeMillis() + COOLDOWN_MS;
        sp.getPersistentData().putLong("gman_city_portal_cd_ms", cdUntil);

        sp.changeDimension(targetLevel, new CityTeleporter(destVec, 0.0f));
        sp.fallDistance = 0.0f;
        sp.getPersistentData().putLong("gman_city_portal_cd_ms", cdUntil);
        MorphManager.loadFromPersistent(sp);
        sp.refreshDimensions();

        targetLevel.playSound(null, destVec.x, destVec.y + 1.0, destVec.z,
                SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.9f, 1.0f);
        S2CSpawnEffectPacket.send(targetLevel, EffectKind.WARP_RING,
                destVec.add(0, 2.0, -2.0), 0.0f, 6.0f, currentlyInCity ? 0x33FF88 : 0x22DDFF, 20);
        sp.displayClientMessage(Component.translatable(
                currentlyInCity ? "msg.gman_morph.portal_arrived_overworld" : "msg.gman_morph.portal_arrived_city"), false);
    }

    private static final class CityTeleporter implements ITeleporter {
        private final Vec3 dest;
        private final float yaw;

        CityTeleporter(Vec3 dest, float yaw) {
            this.dest = dest;
            this.yaw = yaw;
        }

        @Override
        public boolean isVanilla() {
            return false;
        }

        @Override
        public @Nullable PortalInfo getPortalInfo(Entity entity, ServerLevel destWorld,
                                                  Function<ServerLevel, PortalInfo> defaultPortalInfo) {
            return new PortalInfo(dest, Vec3.ZERO, yaw, 0.0f);
        }
    }
}
