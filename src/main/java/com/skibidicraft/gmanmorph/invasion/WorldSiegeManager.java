package com.skibidicraft.gmanmorph.invasion;

import com.skibidicraft.gmanmorph.battle.TitanBattleManager;
import com.skibidicraft.gmanmorph.block.AlphaTvBlock;
import com.skibidicraft.gmanmorph.block.CityPortalBlock;
import com.skibidicraft.gmanmorph.block.CommandTerminalBlock;
import com.skibidicraft.gmanmorph.block.NukeConsoleBlock;
import com.skibidicraft.gmanmorph.entity.AstroEntity;
import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.morph.*;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import com.skibidicraft.gmanmorph.network.S2CScreenShakePacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import com.skibidicraft.gmanmorph.network.S2CSyncSiegePacket;
import com.skibidicraft.gmanmorph.portal.CityPortalManager;
import com.skibidicraft.gmanmorph.portal.CityPortalSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public final class WorldSiegeManager {
    public static final String SIEGE_TAG = "gman_siege_unit";
    public static final int TEAM_ASTRO = 10;
    public static final int TEAM_ALLIANCE = 11;
    public static final int TEAM_SKIBIDI = 12;

    private static final int MAX_SNAPSHOT_BLOCKS = 140_000;
    private static final int RESTORE_STEPS = 16;
    private static final int MAX_UNITS_PER_FACTION = 14;
    private static final int MAX_TOTAL_UNITS = 36;

    public enum SiegeFaction {
        ASTRO("astro", "gman_siege_astro", Faction.AllianceSide.ASTRO, TEAM_ASTRO, 0xFF5522, "§6", BossEvent.BossBarColor.RED, 1, 0.0),
        ALLIANCE("alliance", "gman_siege_alliance", Faction.AllianceSide.ALLIANCE, TEAM_ALLIANCE, 0x33CCFF, "§b", BossEvent.BossBarColor.BLUE, 2, 120.0),
        SKIBIDI("skibidi", "gman_siege_skibidi", Faction.AllianceSide.SKIBIDI, TEAM_SKIBIDI, 0x77FF44, "§a", BossEvent.BossBarColor.GREEN, 4, 240.0);

        public final String id;
        public final String entityTag;
        public final Faction.AllianceSide side;
        public final int teamId;
        public final int colorRgb;
        public final String chatColor;
        public final BossEvent.BossBarColor barColor;
        public final int bitMask;
        public final double flankDeg;

        SiegeFaction(String id, String entityTag, Faction.AllianceSide side, int teamId,
                     int colorRgb, String chatColor, BossEvent.BossBarColor barColor, int bitMask, double flankDeg) {
            this.id = id;
            this.entityTag = entityTag;
            this.side = side;
            this.teamId = teamId;
            this.colorRgb = colorRgb;
            this.chatColor = chatColor;
            this.barColor = barColor;
            this.bitMask = bitMask;
            this.flankDeg = flankDeg;
        }

        public String langKey() {
            return "siege.gman_morph.faction." + id;
        }

        public static @Nullable SiegeFaction byId(String id) {
            if (id == null) return null;
            for (SiegeFaction f : values()) {
                if (f.id.equalsIgnoreCase(id)) return f;
            }
            return null;
        }

        public static @Nullable SiegeFaction fromMob(Mob mob) {
            Set<String> tags = mob.getTags();
            if (tags.contains(ASTRO.entityTag)) return ASTRO;
            if (tags.contains(ALLIANCE.entityTag)) return ALLIANCE;
            if (tags.contains(SKIBIDI.entityTag)) return SKIBIDI;
            if (mob instanceof AstroEntity) return ASTRO;
            ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
            if (key == null) return null;
            String ns = key.getNamespace();
            String path = key.getPath().toLowerCase(Locale.ROOT);
            if (AstroEntity.isAllianceMob(key)) return ALLIANCE;
            if (CityPortalManager.SKIBIDI_NAMESPACES.contains(ns)) {
                return path.contains("astro") ? ASTRO : SKIBIDI;
            }
            return null;
        }
    }

    private static final class DimSiege {
        BlockPos anchor;
        final EnumSet<SiegeFaction> active = EnumSet.noneOf(SiegeFaction.class);
        final EnumMap<SiegeFaction, Set<UUID>> units = new EnumMap<>(SiegeFaction.class);
        final ServerBossEvent bossBar;
        int reinforceTimer = 420;
        int bombardTimer = 45;
        int syncTimer = 20;

        DimSiege(BlockPos anchor) {
            this.anchor = anchor;
            for (SiegeFaction f : SiegeFaction.values()) {
                units.put(f, new HashSet<>());
            }
            this.bossBar = new ServerBossEvent(
                    Component.translatable("bossbar.gman_morph.siege_init"),
                    BossEvent.BossBarColor.RED,
                    BossEvent.BossBarOverlay.PROGRESS
            );
        }

        int totalUnits() {
            int sum = 0;
            for (Set<UUID> s : units.values()) sum += s.size();
            return sum;
        }

        int activeMask() {
            int m = 0;
            for (SiegeFaction f : active) m |= f.bitMask;
            return m;
        }
    }

    private static final class RestoreEntry {
        final BlockPos pos;
        final BlockState state;

        RestoreEntry(BlockPos pos, BlockState state) {
            this.pos = pos;
            this.state = state;
        }
    }

    private static final class ActiveRestore {
        final ResourceKey<Level> dim;
        final List<RestoreEntry> entries;
        final UUID requesterId;
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        int step = 0;

        ActiveRestore(ResourceKey<Level> dim, List<RestoreEntry> entries, UUID requesterId) {
            this.dim = dim;
            this.entries = entries;
            this.requesterId = requesterId;
            for (RestoreEntry e : entries) {
                minX = Math.min(minX, e.pos.getX());
                maxX = Math.max(maxX, e.pos.getX());
                minY = Math.min(minY, e.pos.getY());
                maxY = Math.max(maxY, e.pos.getY());
                minZ = Math.min(minZ, e.pos.getZ());
                maxZ = Math.max(maxZ, e.pos.getZ());
            }
        }
    }

    private static final Map<ResourceKey<Level>, DimSiege> SIEGES = new HashMap<>();
    private static final Map<ResourceKey<Level>, LinkedHashMap<BlockPos, BlockState>> SNAPSHOTS = new HashMap<>();
    private static final List<ActiveRestore> RESTORES = new ArrayList<>();

    private static boolean ignorePlayerMode = false;
    private static boolean breakWorldEnabled = true;
    private static boolean reinforcementsEnabled = true;

    private static final Random RND = new Random();

    private WorldSiegeManager() {}

    public static boolean isIgnorePlayerMode() { return ignorePlayerMode; }
    public static boolean isBreakWorldEnabled() { return breakWorldEnabled; }
    public static boolean isReinforcementsEnabled() { return reinforcementsEnabled; }

    public static boolean hasActiveSiege(ServerLevel sl) {
        DimSiege ds = SIEGES.get(sl.dimension());
        return ds != null && !ds.active.isEmpty();
    }

    public static void clearAll() {
        for (DimSiege ds : SIEGES.values()) {
            ds.bossBar.removeAllPlayers();
        }
        SIEGES.clear();
        SNAPSHOTS.clear();
        RESTORES.clear();
    }

    public static void syncTo(ServerPlayer sp) {
        if (sp == null || !(sp.level() instanceof ServerLevel sl)) return;
        DimSiege ds = SIEGES.get(sl.dimension());
        int mask = ds == null ? 0 : ds.activeMask();
        int a = ds == null ? 0 : ds.units.get(SiegeFaction.ASTRO).size();
        int al = ds == null ? 0 : ds.units.get(SiegeFaction.ALLIANCE).size();
        int sk = ds == null ? 0 : ds.units.get(SiegeFaction.SKIBIDI).size();
        LinkedHashMap<BlockPos, BlockState> snap = SNAPSHOTS.get(sl.dimension());
        int saved = snap == null ? 0 : snap.size();
        GManNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new S2CSyncSiegePacket(mask, a, al, sk, saved, ignorePlayerMode, breakWorldEnabled, reinforcementsEnabled));
    }

    public static void syncLevel(ServerLevel sl) {
        for (ServerPlayer p : sl.players()) {
            syncTo(p);
        }
    }

    private static boolean isPlayerTruceActive(ServerLevel sl, SiegeFaction mobFaction, Faction.AllianceSide playerSide) {
        DimSiege ds = SIEGES.get(sl.dimension());
        if (ds == null) return false;
        // Canon Ep.74+ truce: when Astro invades & Alliance and Skibidi are NOT fighting each other, they ally!
        boolean astroActive = ds.active.contains(SiegeFaction.ASTRO);
        boolean bothLocalActive = ds.active.contains(SiegeFaction.ALLIANCE) && ds.active.contains(SiegeFaction.SKIBIDI);
        if (astroActive && !bothLocalActive) {
            return (mobFaction == SiegeFaction.ALLIANCE && playerSide == Faction.AllianceSide.SKIBIDI)
                    || (mobFaction == SiegeFaction.SKIBIDI && playerSide == Faction.AllianceSide.ALLIANCE);
        }
        return false;
    }

    /**
     * Strict player protection + canon faction allegiance + anti-stalking leash!
     * Returns TRUE if this siege unit MUST ignore (and not hurt) the player.
     */
    public static boolean shouldIgnorePlayer(Mob mob, Player player) {
        if (!mob.getTags().contains(SIEGE_TAG)) return false;
        if (player.isCreative() || player.isSpectator()) return true;
        if (ignorePlayerMode) return true;

        SiegeFaction mf = SiegeFaction.fromMob(mob);
        if (mf == null) return false;

        MorphState st = MorphManager.get(player);
        Faction.AllianceSide pSide = st.isMorphed() ? st.def().allianceSide : Faction.AllianceSide.NEUTRAL;
        if (mf.side == pSide) return true;
        if (player.level() instanceof ServerLevel sl && isPlayerTruceActive(sl, mf, pSide)) return true;

        // Anti-stalking combat-zone leash (horizontal so high-flying Astro ships can engage ground players!)
        if (player.level() instanceof ServerLevel sl) {
            DimSiege ds = SIEGES.get(sl.dimension());
            if (ds != null) {
                double adx = player.getX() - (ds.anchor.getX() + 0.5);
                double adz = player.getZ() - (ds.anchor.getZ() + 0.5);
                if (adx * adx + adz * adz > 96.0 * 96.0) return true;
            }
        }
        if (Math.abs(mob.getY() - player.getY()) > 48.0) return true;
        double dx = mob.getX() - player.getX();
        double dz = mob.getZ() - player.getZ();
        double hDistSq = dx * dx + dz * dz;
        boolean engaged = (mob.getTarget() == player || mob.getLastHurtByMob() == player);
        double maxHoriz = engaged ? 52.0 : 42.0;
        if (hDistSq > maxHoriz * maxHoriz) return true;
        return false;
    }

    /** Prevents friendly fire, protects base NPCs, pets, dummy, player squad, and respected players. */
    public static boolean shouldBlockTarget(Mob attacker, @Nullable LivingEntity target) {
        if (target == null) return false;
        if (target instanceof BaseNpcEntity) return true;
        if (!attacker.getTags().contains(SIEGE_TAG)) return false;

        if (target instanceof Player p) return shouldIgnorePlayer(attacker, p);
        if (target instanceof TamableAnimal ta && ta.isTame()) return true;
        if (target.getTags().contains(TitanBattleManager.DUMMY_TAG) || target.getTags().contains(GManAbilities.ALLY_TAG)) {
            return true;
        }
        if (target instanceof Mob tm) {
            SiegeFaction af = SiegeFaction.fromMob(attacker);
            SiegeFaction tf = SiegeFaction.fromMob(tm);
            if (af != null && tf != null) {
                if (af == tf) return true;
                if (attacker.level() instanceof ServerLevel sl && isPlayerTruceActive(sl, af, tf.side)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static void toggleIgnorePlayer(ServerPlayer sp) {
        ignorePlayerMode = !ignorePlayerMode;
        if (sp.level() instanceof ServerLevel sl) {
            if (ignorePlayerMode) {
                DimSiege ds = SIEGES.get(sl.dimension());
                if (ds != null) {
                    for (Set<UUID> set : ds.units.values()) {
                        for (UUID id : set) {
                            Entity e = sl.getEntity(id);
                            if (e instanceof Mob m && m.getTarget() instanceof Player) {
                                m.setTarget(null);
                            }
                        }
                    }
                }
            }
            syncLevel(sl);
        }
        sp.displayClientMessage(Component.translatable(
                ignorePlayerMode ? "msg.gman_morph.siege_player_safe" : "msg.gman_morph.siege_player_faction"), true);
        if (!ignorePlayerMode && sp.isCreative()) {
            sp.sendSystemMessage(Component.translatable("msg.gman_morph.siege_creative_hint"));
        }
    }

    public static void setIgnorePlayer(ServerPlayer sp, boolean safe) {
        if (ignorePlayerMode != safe) {
            toggleIgnorePlayer(sp);
        } else {
            sp.displayClientMessage(Component.translatable(
                    ignorePlayerMode ? "msg.gman_morph.siege_player_safe" : "msg.gman_morph.siege_player_faction"), true);
        }
    }

    public static void toggleBreakWorld(ServerPlayer sp) {
        breakWorldEnabled = !breakWorldEnabled;
        if (sp.level() instanceof ServerLevel sl) syncLevel(sl);
        sp.displayClientMessage(Component.translatable(
                breakWorldEnabled ? "msg.gman_morph.siege_blocks_on" : "msg.gman_morph.siege_blocks_off"), true);
    }

    public static void setBreakWorld(ServerPlayer sp, boolean enabled) {
        breakWorldEnabled = enabled;
        if (sp.level() instanceof ServerLevel sl) syncLevel(sl);
        sp.displayClientMessage(Component.translatable(
                breakWorldEnabled ? "msg.gman_morph.siege_blocks_on" : "msg.gman_morph.siege_blocks_off"), true);
    }

    public static void toggleReinforcements(ServerPlayer sp) {
        reinforcementsEnabled = !reinforcementsEnabled;
        if (sp.level() instanceof ServerLevel sl) syncLevel(sl);
        sp.displayClientMessage(Component.translatable(
                reinforcementsEnabled ? "msg.gman_morph.siege_reinforce_on" : "msg.gman_morph.siege_reinforce_off"), true);
    }

    private static BlockPos computeForwardAnchor(ServerLevel sl, ServerPlayer sp) {
        Vec3 look = sp.getLookAngle();
        double hl = Math.hypot(look.x, look.z);
        double dx = hl < 0.05 ? 0.0 : look.x / hl;
        double dz = hl < 0.05 ? -1.0 : look.z / hl;
        int ax = (int) Math.floor(sp.getX() + dx * 52.0);
        int az = (int) Math.floor(sp.getZ() + dz * 52.0);
        int ay = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ax, az);
        if (ay < sl.getMinBuildHeight() + 4) ay = sp.blockPosition().getY();
        return new BlockPos(ax, ay, az);
    }

    private static DimSiege getOrCreate(ServerLevel sl, ServerPlayer sp) {
        DimSiege ds = SIEGES.get(sl.dimension());
        if (ds == null) {
            ds = new DimSiege(computeForwardAnchor(sl, sp));
            SIEGES.put(sl.dimension(), ds);
        } else if (ds.active.isEmpty()) {
            ds.anchor = computeForwardAnchor(sl, sp);
        }
        return ds;
    }

    public static void moveAnchorNearPlayer(ServerPlayer sp) {
        if (!(sp.level() instanceof ServerLevel sl)) return;
        DimSiege ds = getOrCreate(sl, sp);
        ds.anchor = computeForwardAnchor(sl, sp);
        S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                Vec3.atCenterOf(ds.anchor).add(0, 1.0, 0), sp.getYRot(), 18.0f, 0xFFCC33, 28);
        sp.sendSystemMessage(Component.translatable("msg.gman_morph.siege_anchor_moved",
                ds.anchor.getX(), ds.anchor.getY(), ds.anchor.getZ()));
        syncLevel(sl);
    }

    public static void startFactionSiege(ServerPlayer sp, SiegeFaction faction) {
        if (!(sp.level() instanceof ServerLevel sl)) return;
        DimSiege ds = getOrCreate(sl, sp);
        ds.active.add(faction);
        spawnFactionSquad(sl, ds, faction, 8);
        announceArrival(sl, ds, faction);
        if (!ignorePlayerMode && sp.isCreative()) {
            sp.sendSystemMessage(Component.translatable("msg.gman_morph.siege_creative_hint"));
        }
        syncLevel(sl);
    }

    public static void startTotalWar(ServerPlayer sp) {
        if (!(sp.level() instanceof ServerLevel sl)) return;
        DimSiege ds = getOrCreate(sl, sp);
        for (SiegeFaction f : SiegeFaction.values()) {
            ds.active.add(f);
            spawnFactionSquad(sl, ds, f, 7);
        }
        sl.playSound(null, ds.anchor.getX(), ds.anchor.getY() + 10, ds.anchor.getZ(),
                SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2.5f, 0.7f);
        S2CScreenShakePacket.send(sl, Vec3.atCenterOf(ds.anchor), 160.0f, 2.2f, 26);
        for (ServerPlayer p : sl.players()) {
            if (p.blockPosition().distSqr(ds.anchor) <= 220 * 220) {
                ds.bossBar.addPlayer(p);
                TitleUtil.sendTitle(p,
                        Component.translatable("title.gman_morph.siege_total_war"),
                        Component.translatable("title.gman_morph.siege_total_war_sub"),
                        6, 48, 14);
                p.sendSystemMessage(Component.translatable("msg.gman_morph.siege_total_started",
                        ds.anchor.getX(), ds.anchor.getZ()));
            }
        }
        if (!ignorePlayerMode && sp.isCreative()) {
            sp.sendSystemMessage(Component.translatable("msg.gman_morph.siege_creative_hint"));
        }
        syncLevel(sl);
    }

    private static void announceArrival(ServerLevel sl, DimSiege ds, SiegeFaction f) {
        switch (f) {
            case ASTRO -> GManSounds.playAstroHum(sl, ds.anchor.getX(), ds.anchor.getY() + 8, ds.anchor.getZ(), 0, 1.8f);
            case ALLIANCE -> GManSounds.playCameraHorn(sl, ds.anchor.getX(), ds.anchor.getY() + 6, ds.anchor.getZ(), 1.8f);
            case SKIBIDI -> GManSounds.playSkibidiSong(sl, ds.anchor.getX(), ds.anchor.getY() + 4, ds.anchor.getZ(), 1.8f, 0.85f);
        }
        sl.playSound(null, ds.anchor.getX(), ds.anchor.getY() + 10, ds.anchor.getZ(),
                SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2.2f, 0.8f);
        S2CScreenShakePacket.send(sl, Vec3.atCenterOf(ds.anchor), 150.0f, 1.6f, 22);
        Component fName = Component.translatable(f.langKey());
        for (ServerPlayer p : sl.players()) {
            if (p.blockPosition().distSqr(ds.anchor) <= 220 * 220) {
                ds.bossBar.addPlayer(p);
                TitleUtil.sendTitle(p,
                        Component.translatable("title.gman_morph.siege_arrived", fName),
                        Component.translatable("title.gman_morph.siege_arrived_sub"),
                        6, 44, 12);
                p.sendSystemMessage(Component.translatable("msg.gman_morph.siege_started",
                        fName, ds.anchor.getX(), ds.anchor.getZ()));
            }
        }
    }

    private static String[][] getFactionPools(SiegeFaction f) {
        return switch (f) {
            case ASTRO -> new String[][]{
                    {"gman_morph:astro_mothership", "gman_morph:titan_astro_duchess", "skibidi_craft:astro_juggernaut", "gman_morph:astro_duchess"},
                    {"gman_morph:astro_carrier", "gman_morph:astro_obliterator", "skibidi_craft:astro_detainer"},
                    {"gman_morph:astro_interceptor", "gman_morph:astro_obliterator", "skibidi_toilet_vit:astro_toilet_scorpio"}
            };
            case ALLIANCE -> new String[][]{
                    {"skibidi_craft:titan_cameraman_astro_hand", "skibidi_toilet_vit:tvmantitan_30", "skibidi_toilet_vit:titancammeraman_20", "skibidi_toilet_vit:titanspikerman_20"},
                    {"skibidi_toilet_vit:bigcameraman", "skibidi_toilet_vit:bigspikerman", "skibidi_toilet_vit:bigtvman", "skibidi_toilet_vit:stridercamera"},
                    {"skibidi_toilet_vit:cammeraman", "skibidi_toilet_vit:spikerman", "skibidi_toilet_vit:tvman", "minecraft:iron_golem"}
            };
            case SKIBIDI -> new String[][]{
                    {"skibidi_craft:titan_gman", "skibidi_toilet_vit:scientisttoilet_402", "skibidi_toilet_vit:gman_4"},
                    {"skibidi_toilet_vit:bigskibidi", "skibidi_toilet_vit:stridertoilet", "skibidi_toilet_vit:rocketskibidi"},
                    {"skibidi_toilet_vit:skibidi", "skibidi_toilet_vit:policetoilet", "skibidi_toilet_vit:sawtoilet"}
            };
        };
    }

    private static String fallbackFor(SiegeFaction f, int tier) {
        return switch (f) {
            case ASTRO -> tier == 0 ? "gman_morph:titan_astro_duchess" : (tier == 1 ? "gman_morph:astro_obliterator" : "gman_morph:astro_interceptor");
            case ALLIANCE -> "minecraft:iron_golem";
            case SKIBIDI -> tier == 0 ? "gman_morph:astro_duchess" : "minecraft:ravager";
        };
    }

    private static void spawnFactionSquad(ServerLevel sl, DimSiege ds, SiegeFaction f, int count) {
        Set<UUID> set = ds.units.get(f);
        String[][] pools = getFactionPools(f);
        double baseAng = Math.toRadians(f.flankDeg);

        for (int i = 0; i < count; i++) {
            if (set.size() >= MAX_UNITS_PER_FACTION || ds.totalUnits() >= MAX_TOTAL_UNITS) break;
            int tier = (i == 0) ? 0 : (i <= 2 ? 1 : 2);
            String[] pool = pools[tier];
            String preferred = pool[RND.nextInt(pool.length)];
            String fallback = fallbackFor(f, tier);

            double spreadAng = baseAng + (RND.nextDouble() - 0.5) * 0.85;
            double dist = 24.0 + RND.nextDouble() * 18.0;
            int sx = ds.anchor.getX() + (int) Math.round(Math.cos(spreadAng) * dist);
            int sz = ds.anchor.getZ() + (int) Math.round(Math.sin(spreadAng) * dist);
            int sy = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
            if (sy < sl.getMinBuildHeight() + 4) sy = ds.anchor.getY();
            if (f == SiegeFaction.ASTRO || preferred.contains("mothership") || preferred.contains("carrier")
                    || preferred.contains("interceptor") || preferred.contains("obliterator")) {
                sy += 10 + RND.nextInt(6);
            }

            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(preferred));
            if (type == null) type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(fallback));
            if (type == null) continue;
            Entity ent = type.create(sl);
            if (!(ent instanceof Mob mob)) continue;

            mob.moveTo(sx + 0.5, sy + 0.5, sz + 0.5, (float) Math.toDegrees(Math.atan2(ds.anchor.getZ() - sz, ds.anchor.getX() - sx)) - 90.0f, 0.0f);
            mob.addTag(SIEGE_TAG);
            mob.addTag(f.entityTag);
            mob.getPersistentData().putInt("gman_battle_team", f.teamId);
            mob.setPersistenceRequired();
            sl.addFreshEntity(mob);
            set.add(mob.getUUID());

            S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING, mob.position().add(0, 2.0, 0), mob.getYRot(), tier == 0 ? 5.2f : 3.2f, f.colorRgb, 22);
            S2CSpawnEffectPacket.send(sl, EffectKind.SUMMON_PILLAR, mob.position(), mob.getYRot(), tier == 0 ? 3.2f : 1.8f, f.colorRgb, 26);
        }
    }

    public static int clearAllSieges(ServerPlayer sp) {
        if (!(sp.level() instanceof ServerLevel sl)) return 0;
        DimSiege ds = SIEGES.remove(sl.dimension());
        if (ds != null) {
            ds.bossBar.removeAllPlayers();
        }
        List<Entity> toRemove = new ArrayList<>();
        for (Entity e : sl.getAllEntities()) {
            if (e instanceof Mob && e.getTags().contains(SIEGE_TAG)) {
                toRemove.add(e);
            }
        }
        for (Entity e : toRemove) e.discard();

        sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.2f, 1.2f);
        S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, sp.position().add(0, 0.5, 0), sp.getYRot(), 16.0f, 0x33EEFF, 20);
        syncLevel(sl);
        sp.sendSystemMessage(Component.translatable("msg.gman_morph.siege_cleared", toRemove.size()));
        return toRemove.size();
    }

    public static boolean isProtectedBaseBlock(ServerLevel sl, BlockPos pos) {
        if (sl.getServer() == null) return false;
        BlockState st = sl.getBlockState(pos);
        Block b = st.getBlock();
        if (b == Blocks.BEDROCK || b instanceof CommandTerminalBlock
                || b instanceof AlphaTvBlock || b instanceof NukeConsoleBlock || b instanceof CityPortalBlock) {
            return true;
        }
        if (st.getDestroySpeed(sl, pos) < 0) return true;

        CityPortalSavedData data = CityPortalSavedData.get(sl.getServer().overworld());
        boolean inCity = sl.dimension().equals(CityPortalManager.LOST_CITY_DIM);
        int x = pos.getX(), z = pos.getZ();
        if (inCity) {
            if (data.cityPortal != null && Math.hypot(x - data.cityPortal.getX(), z - data.cityPortal.getZ()) < 26.0) return true;
            if (data.cityHq != null && Math.hypot(x - data.cityHq.getX(), z - data.cityHq.getZ()) < 26.0) return true;
            if (data.alphaBase != null && data.alphaInCity && Math.hypot(x - data.alphaBase.getX(), z - data.alphaBase.getZ()) < 26.0) return true;
        } else {
            if (data.overworldPortal != null && Math.hypot(x - data.overworldPortal.getX(), z - data.overworldPortal.getZ()) < 26.0) return true;
            if (data.overworldHq != null && Math.hypot(x - data.overworldHq.getX(), z - data.overworldHq.getZ()) < 26.0) return true;
            if (data.standaloneHqPos != null && Math.hypot(x - data.standaloneHqPos.getX(), z - data.standaloneHqPos.getZ()) < 26.0) return true;
            if (data.alphaBase != null && !data.alphaInCity && Math.hypot(x - data.alphaBase.getX(), z - data.alphaBase.getZ()) < 26.0) return true;
        }
        for (CityPortalSavedData.LandmarkRecord rec : data.landmarks.values()) {
            if (rec.inCity == inCity && Math.hypot(x - rec.pos.getX(), z - rec.pos.getZ()) < 26.0) return true;
        }
        return false;
    }

    public static void recordSnapshotBlock(ServerLevel sl, BlockPos pos) {
        if (isProtectedBaseBlock(sl, pos)) return;
        LinkedHashMap<BlockPos, BlockState> snap = SNAPSHOTS.computeIfAbsent(sl.dimension(), k -> new LinkedHashMap<>());
        if (snap.size() >= MAX_SNAPSHOT_BLOCKS) return;
        BlockPos imm = pos.immutable();
        if (!snap.containsKey(imm)) {
            snap.put(imm, sl.getBlockState(imm));
        }
    }

    public static void restoreWorld(ServerPlayer sp) {
        if (!(sp.level() instanceof ServerLevel sl)) return;
        LinkedHashMap<BlockPos, BlockState> snap = SNAPSHOTS.remove(sl.dimension());
        if (snap == null || snap.isEmpty()) {
            sp.displayClientMessage(Component.translatable("msg.gman_morph.siege_no_snapshot"), true);
            syncLevel(sl);
            return;
        }
        List<RestoreEntry> solid = new ArrayList<>();
        List<RestoreEntry> fragile = new ArrayList<>();
        for (Map.Entry<BlockPos, BlockState> e : snap.entrySet()) {
            BlockState st = e.getValue();
            if (st.isAir() || st.isSolidRender(sl, e.getKey()) || st.blocksMotion()) {
                solid.add(new RestoreEntry(e.getKey(), st));
            } else {
                fragile.add(new RestoreEntry(e.getKey(), st));
            }
        }
        solid.addAll(fragile);
        RESTORES.add(new ActiveRestore(sl.dimension(), solid, sp.getUUID()));
        sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2f, 1.2f);
        sp.sendSystemMessage(Component.translatable("msg.gman_morph.siege_restoring", solid.size()));
        syncLevel(sl);
    }

    private static void tickRestores(ServerLevel sl) {
        if (RESTORES.isEmpty()) return;
        Iterator<ActiveRestore> it = RESTORES.iterator();
        while (it.hasNext()) {
            ActiveRestore job = it.next();
            if (!job.dim.equals(sl.dimension())) continue;
            int total = job.entries.size();
            int start = total * job.step / RESTORE_STEPS;
            int end = total * (job.step + 1) / RESTORE_STEPS;
            for (int i = start; i < end; i++) {
                RestoreEntry re = job.entries.get(i);
                if (sl.hasChunk(re.pos.getX() >> 4, re.pos.getZ() >> 4)) {
                    sl.setBlock(re.pos, re.state, 2);
                }
            }
            job.step++;
            if (job.step >= RESTORE_STEPS) {
                AABB box = new AABB(job.minX - 2, job.minY - 1, job.minZ - 2, job.maxX + 3, job.maxY + 4, job.maxZ + 3);
                for (Entity e : sl.getEntitiesOfClass(ItemEntity.class, box)) {
                    e.discard();
                }
                // Lift any player trapped inside restored solid blocks
                for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, box)) {
                    BlockPos bp = p.blockPosition();
                    if (!sl.getBlockState(bp).isAir() || !sl.getBlockState(bp.above()).isAir()) {
                        int safeY = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bp.getX(), bp.getZ());
                        p.teleportTo(sl, bp.getX() + 0.5, safeY + 1.1, bp.getZ() + 0.5, p.getYRot(), p.getXRot());
                        p.fallDistance = 0.0f;
                    }
                }
                ServerPlayer req = sl.getServer().getPlayerList().getPlayer(job.requesterId);
                if (req != null) {
                    sl.playSound(null, req.getX(), req.getY(), req.getZ(),
                            SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.25f);
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, req.getX(), req.getY() + 1.5, req.getZ(), 20, 2.0, 1.0, 2.0, 0.15);
                    req.sendSystemMessage(Component.translatable("msg.gman_morph.siege_restored", total));
                }
                it.remove();
            }
        }
    }

    public static void triggerBombardment(ServerPlayer sp) {
        if (!(sp.level() instanceof ServerLevel sl)) return;
        DimSiege ds = SIEGES.get(sl.dimension());
        if (ds == null || ds.active.isEmpty()) {
            sp.displayClientMessage(Component.translatable("msg.gman_morph.siege_no_active"), true);
            return;
        }
        int strikes = 0;
        for (SiegeFaction f : ds.active) {
            if (fireBombardmentForFaction(sl, ds, f)) strikes++;
        }
        if (strikes == 0) {
            // Fire directly on the siege anchor so button always gives juicy spectacle
            fireStrikeAt(sl, ds.anchor.offset(RND.nextInt(25) - 12, 0, RND.nextInt(25) - 12),
                    Vec3.atCenterOf(ds.anchor).add(0, 48, 0), SiegeFaction.ASTRO, 5, true);
        }
        syncLevel(sl);
    }

    private static boolean fireBombardmentForFaction(ServerLevel sl, DimSiege ds, SiegeFaction f) {
        List<Mob> shooters = new ArrayList<>();
        for (UUID id : ds.units.get(f)) {
            Entity e = sl.getEntity(id);
            if (e instanceof Mob m && m.isAlive()) shooters.add(m);
        }
        if (shooters.isEmpty()) return false;
        Mob shooter = shooters.get(RND.nextInt(shooters.size()));

        for (int tries = 0; tries < 6; tries++) {
            double ang = RND.nextDouble() * Math.PI * 2.0;
            double dist = 10.0 + RND.nextDouble() * 34.0;
            int tx = ds.anchor.getX() + (int) Math.round(Math.cos(ang) * dist);
            int tz = ds.anchor.getZ() + (int) Math.round(Math.sin(ang) * dist);
            if (!sl.hasChunk(tx >> 4, tz >> 4)) continue;
            int ty = sl.getHeight(Heightmap.Types.MOTION_BLOCKING, tx, tz) - 1;
            BlockPos target = new BlockPos(tx, Math.max(sl.getMinBuildHeight() + 4, ty), tz);
            if (isProtectedBaseBlock(sl, target)) continue;
            int blastR = (shooter instanceof AstroEntity ae && ae.getKind().bossBarColor != null) ? 6 : 4;
            fireStrikeAt(sl, target, shooter.getEyePosition(1.0f), f, blastR, f == SiegeFaction.ASTRO);
            return true;
        }
        return false;
    }

    private static void fireStrikeAt(ServerLevel sl, BlockPos target, Vec3 shooterEye, SiegeFaction f, int blastR, boolean orbital) {
        Vec3 hit = Vec3.atCenterOf(target);
        if (orbital) {
            S2CSpawnEffectPacket.sendLine(sl, EffectKind.ORBITAL_BEAM, hit.add(0, 56, 0), hit, 0.0f, blastR * 0.65f, f.colorRgb, 28);
        } else {
            S2CSpawnEffectPacket.sendLine(sl, EffectKind.BEAM_WHIP, shooterEye, hit, 0.0f, 1.35f, f.colorRgb, 18);
        }
        S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, hit.add(0, 0.5, 0), 0.0f, blastR * 2.8f, f.colorRgb, 22);
        S2CScreenShakePacket.send(sl, hit, 120.0f, 1.15f, 16);
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, hit.x, hit.y + 1.0, hit.z, 3, 1.6, 1.0, 1.6, 0.0);
        GManSounds.playExplode(sl, hit.x, hit.y, hit.z);

        // Record & carve small scorched destruction crater (100% rollback-able via snapshot!)
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState basalt = Blocks.BASALT.defaultBlockState();
        BlockState blackstone = Blocks.BLACKSTONE.defaultBlockState();
        BlockState fire = Blocks.FIRE.defaultBlockState();
        for (int dx = -blastR; dx <= blastR; dx++) {
            for (int dz = -blastR; dz <= blastR; dz++) {
                double hd = Math.hypot(dx, dz);
                if (hd > blastR) continue;
                int depth = Math.max(1, (int) Math.round(blastR * 0.55 * (1.0 - (hd / blastR) * (hd / blastR))));
                for (int dy = -depth; dy <= blastR + 4; dy++) {
                    BlockPos p = target.offset(dx, dy, dz);
                    if (p.getY() <= sl.getMinBuildHeight() + 2) continue;
                    BlockState st = sl.getBlockState(p);
                    if (st.isAir()) continue;
                    if (isProtectedBaseBlock(sl, p)) continue;
                    recordSnapshotBlock(sl, p);
                    if (dy == -depth) {
                        sl.setBlock(p, RND.nextBoolean() ? basalt : blackstone, 2);
                        if (RND.nextInt(9) == 0 && sl.getBlockState(p.above()).isAir()) {
                            recordSnapshotBlock(sl, p.above());
                            sl.setBlock(p.above(), fire, 2);
                        }
                    } else {
                        sl.setBlock(p, air, 2);
                    }
                }
            }
        }
    }

    private static @Nullable LivingEntity pickSiegeTarget(ServerLevel sl, Mob mob, SiegeFaction mf, boolean priorityOneOnly) {
        // Priority 1 (68m mobs / 40m horiz enemy-morphed players inside warzone)
        AABB factionBox = mob.getBoundingBox().inflate(68.0, 42.0, 68.0);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Mob other : sl.getEntitiesOfClass(Mob.class, factionBox)) {
            if (other == mob || !other.isAlive()) continue;
            if (shouldBlockTarget(mob, other)) continue;
            SiegeFaction of = SiegeFaction.fromMob(other);
            if (of != null && of != mf) {
                double d = other.distanceToSqr(mob);
                if (d < bestScore) { bestScore = d; best = other; }
            }
        }
        for (ServerPlayer p : sl.players()) {
            if (!p.isAlive() || shouldIgnorePlayer(mob, p)) continue;
            double dx = mob.getX() - p.getX();
            double dz = mob.getZ() - p.getZ();
            double hDistSq = dx * dx + dz * dz;
            if (hDistSq > 40.0 * 40.0) continue;
            double score = hDistSq * 0.65;
            if (score < bestScore) { bestScore = score; best = p; }
        }
        if (best != null || priorityOneOnly) return best;

        // Priority 2 (56m): World inhabitants (villagers, golems, animals, monsters — NEVER player/NPC/pets!)
        AABB worldBox = mob.getBoundingBox().inflate(56.0, 32.0, 56.0);
        for (Mob other : sl.getEntitiesOfClass(Mob.class, worldBox)) {
            if (other == mob || !other.isAlive()) continue;
            if (shouldBlockTarget(mob, other)) continue;
            boolean validWorldMob;
            if (mf == SiegeFaction.ALLIANCE) {
                validWorldMob = other instanceof Monster;
            } else {
                validWorldMob = other instanceof AbstractVillager || other instanceof IronGolem
                        || other instanceof Animal || other instanceof Monster;
            }
            if (!validWorldMob) continue;
            double d = other.distanceToSqr(mob);
            if (d < bestScore) { bestScore = d; best = other; }
        }
        return best;
    }

    public static void tickServerLevel(ServerLevel sl) {
        tickRestores(sl);
        DimSiege ds = SIEGES.get(sl.dimension());
        if (ds == null || ds.active.isEmpty()) return;

        long gt = sl.getGameTime();
        if (gt % 20 == 0) {
            for (ServerPlayer p : sl.players()) {
                if (p.blockPosition().distSqr(ds.anchor) <= 220 * 220) {
                    ds.bossBar.addPlayer(p);
                } else {
                    ds.bossBar.removePlayer(p);
                }
            }
        }

        // Maintain each active faction's raiders, targeting & patrolling
        for (SiegeFaction f : new ArrayList<>(ds.active)) {
            Set<UUID> set = ds.units.get(f);
            Iterator<UUID> it = set.iterator();
            while (it.hasNext()) {
                Entity e = sl.getEntity(it.next());
                if (!(e instanceof Mob m) || !m.isAlive()) {
                    it.remove();
                    continue;
                }
                // Pull stragglers back toward siege zone (never chasing player off into the horizon!)
                double dx = m.getX() - ds.anchor.getX();
                double dz = m.getZ() - ds.anchor.getZ();
                if (dx * dx + dz * dz > 108.0 * 108.0) {
                    double ang = Math.toRadians(f.flankDeg + (RND.nextDouble() - 0.5) * 40.0);
                    int rx = ds.anchor.getX() + (int) Math.round(Math.cos(ang) * 28.0);
                    int rz = ds.anchor.getZ() + (int) Math.round(Math.sin(ang) * 28.0);
                    int ry = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, rx, rz) + (f == SiegeFaction.ASTRO ? 10 : 1);
                    m.teleportTo(rx + 0.5, ry, rz + 0.5);
                    S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING, m.position(), m.getYRot(), 3.6f, f.colorRgb, 14);
                }

                // Clear disallowed targets immediately (e.g. player switched morph or left warzone!)
                LivingEntity cur = m.getTarget();
                if (cur != null && shouldBlockTarget(m, cur)) {
                    m.setTarget(null);
                    cur = null;
                }

                boolean needsTarget = (cur == null || !cur.isAlive());
                boolean isLowPriorityTarget = !needsTarget
                        && !(cur instanceof Player)
                        && !(cur instanceof Mob cm && SiegeFaction.fromMob(cm) != null);
                if (gt % 10 == 0 && (needsTarget || isLowPriorityTarget)) {
                    LivingEntity next = pickSiegeTarget(sl, m, f, !needsTarget);
                    if (next != null) {
                        m.setTarget(next);
                    } else if (needsTarget && RND.nextInt(3) == 0) {
                        // Patrol toward siege zone anchor
                        double ang = RND.nextDouble() * Math.PI * 2.0;
                        double dist = 8.0 + RND.nextDouble() * 34.0;
                        double gx = ds.anchor.getX() + Math.cos(ang) * dist;
                        double gz = ds.anchor.getZ() + Math.sin(ang) * dist;
                        double gy = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) gx, (int) gz);
                        if (f == SiegeFaction.ASTRO) {
                            m.getMoveControl().setWantedPosition(gx, gy + 10.0, gz, 1.0);
                        } else {
                            m.getNavigation().moveTo(gx, gy, gz, 1.05);
                        }
                    }
                }

                // Ground raider breach demolition when world breaking is enabled
                if (breakWorldEnabled && gt % 20 == 0 && !(m instanceof AstroEntity)) {
                    Vec3 fwd = Vec3.directionFromRotation(0.0f, m.getYRot());
                    BlockPos front = BlockPos.containing(m.getX() + fwd.x * 1.8, m.getY() + 1.0, m.getZ() + fwd.z * 1.8);
                    for (int dy = 0; dy <= 1; dy++) {
                        BlockPos bp = front.above(dy);
                        BlockState st = sl.getBlockState(bp);
                        if (!st.isAir() && !isProtectedBaseBlock(sl, bp) && st.getDestroySpeed(sl, bp) >= 0 && st.getDestroySpeed(sl, bp) <= 6.0f) {
                            recordSnapshotBlock(sl, bp);
                            sl.setBlock(bp, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }

        // Automatic periodic destructive bombardment!
        if (breakWorldEnabled) {
            ds.bombardTimer--;
            if (ds.bombardTimer <= 0) {
                ds.bombardTimer = 45 + RND.nextInt(25);
                List<SiegeFaction> list = new ArrayList<>(ds.active);
                if (!list.isEmpty()) {
                    fireBombardmentForFaction(sl, ds, list.get(RND.nextInt(list.size())));
                }
            }
        }

        // Periodic sky warp-drop reinforcements!
        if (reinforcementsEnabled) {
            ds.reinforceTimer--;
            if (ds.reinforceTimer <= 0) {
                ds.reinforceTimer = 420;
                for (SiegeFaction f : ds.active) {
                    if (ds.units.get(f).size() < MAX_UNITS_PER_FACTION && ds.totalUnits() < MAX_TOTAL_UNITS) {
                        spawnFactionSquad(sl, ds, f, 3);
                    }
                }
            }
        }

        // Refresh BossBar & client sync every second
        ds.syncTimer--;
        if (ds.syncTimer <= 0) {
            ds.syncTimer = 20;
            LinkedHashMap<BlockPos, BlockState> snap = SNAPSHOTS.get(sl.dimension());
            int saved = snap == null ? 0 : snap.size();
            StringBuilder title = new StringBuilder();
            for (SiegeFaction f : ds.active) {
                if (title.length() > 0) title.append(" §7| ");
                title.append(f.chatColor).append(Component.translatable(f.langKey()).getString())
                        .append(": ").append(ds.units.get(f).size());
            }
            if (saved > 0) {
                title.append(" §7[⟲ ").append(saved).append("]");
            }
            ds.bossBar.setName(Component.literal(title.toString()));
            ds.bossBar.setProgress(Math.min(1.0f, Math.max(0.05f, (float) ds.totalUnits() / Math.max(1, ds.active.size() * 8))));
            syncLevel(sl);
        }
    }
}
