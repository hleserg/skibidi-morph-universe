package com.skibidicraft.gmanmorph.battle;

import com.skibidicraft.gmanmorph.morph.GManSounds;
import com.skibidicraft.gmanmorph.morph.TitleUtil;
import com.skibidicraft.gmanmorph.network.S2CScreenShakePacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

public final class TitanBattleManager {
    public static final String BATTLE_TAG = "gman_battle_unit";
    public static final String DUMMY_TAG = "gman_dps_dummy";
    public static final float DUMMY_MAX_HP = 2000.0f;

    private static final String[] RANDOM_TITAN_POOL = new String[]{
            "skibidi_toilet_vit:titancammeraman_20",
            "skibidi_toilet_vit:titanspikerman_20",
            "skibidi_toilet_vit:tvmantitan_30",
            "skibidi_craft:titan_cameraman_astro_hand",
            "skibidi_craft:titan_gman",
            "skibidi_toilet_vit:scientisttoilet_402",
            "gman_morph:astro_duchess",
            "gman_morph:titan_astro_duchess",
            "gman_morph:astro_mothership",
            "gman_morph:astro_carrier",
            "skibidi_craft:astro_juggernaut",
            "skibidi_craft:astro_detainer"
    };

    public record Preset(String nameKey, int color, String[] teamA, String[] teamB) {}

    public static final Preset[] PRESETS = new Preset[]{
            new Preset("gui.gman_morph.preset_0", 0x44BBFF,
                    new String[]{"skibidi_toilet_vit:titancammeraman_20", "skibidi_toilet_vit:titanspikerman_20", "skibidi_toilet_vit:tvmantitan_30"},
                    new String[]{"gman_morph:astro_duchess", "skibidi_craft:astro_juggernaut", "skibidi_craft:astro_detainer"}),
            new Preset("gui.gman_morph.preset_1", 0xFFD93D,
                    new String[]{"skibidi_craft:titan_gman"},
                    new String[]{"skibidi_craft:astro_juggernaut"}),
            new Preset("gui.gman_morph.preset_2", 0x66FF44,
                    new String[]{"skibidi_toilet_vit:scientisttoilet_402"},
                    new String[]{"skibidi_toilet_vit:tvmantitan_30"}),
            new Preset("gui.gman_morph.preset_3", 0xFF8822,
                    new String[]{"gman_morph:astro_mothership", "gman_morph:astro_carrier"},
                    new String[]{"skibidi_craft:titan_cameraman_astro_hand", "skibidi_craft:titan_gman", "skibidi_toilet_vit:tvmantitan_30"}),
            new Preset("gui.gman_morph.preset_4", 0xFF2255,
                    new String[]{"gman_morph:titan_astro_duchess"},
                    new String[]{"skibidi_craft:titan_cameraman_astro_hand"}),
            // Clean Alliance+Rebel G-Man vs Astro+Scientist showdown (zero internal friendly-fire conflicts!)
            new Preset("gui.gman_morph.preset_5", 0xAA66FF,
                    new String[]{"skibidi_craft:titan_cameraman_astro_hand", "skibidi_toilet_vit:tvmantitan_30", "skibidi_craft:titan_gman"},
                    new String[]{"gman_morph:titan_astro_duchess", "skibidi_craft:astro_juggernaut", "skibidi_toilet_vit:scientisttoilet_402"})
    };

    private static final String[] CUSTOM_ASTRO_FALLBACKS = new String[]{
            "gman_morph:astro_interceptor",
            "gman_morph:astro_obliterator",
            "gman_morph:astro_carrier",
            "gman_morph:astro_duchess",
            "gman_morph:titan_astro_duchess",
            "gman_morph:astro_mothership"
    };

    private static final class ActiveBattle {
        final String nameKey;
        final Vec3 center;
        final ServerBossEvent bossBar;
        final Set<UUID> teamA = new HashSet<>();
        final Set<UUID> teamB = new HashSet<>();

        ActiveBattle(String nameKey, Vec3 center) {
            this.nameKey = nameKey;
            this.center = center;
            this.bossBar = new ServerBossEvent(
                    Component.translatable("bossbar.gman_morph.battle_init"),
                    BossEvent.BossBarColor.PURPLE,
                    BossEvent.BossBarOverlay.NOTCHED_6
            );
        }
    }

    private static final Map<ResourceKey<Level>, ActiveBattle> ACTIVE = new HashMap<>();

    private TitanBattleManager() {}

    public static void clearAll() {
        for (ActiveBattle ab : ACTIVE.values()) {
            ab.bossBar.removeAllPlayers();
        }
        ACTIVE.clear();
    }

    public static void startPreset(ServerPlayer sp, int presetIdx) {
        if (presetIdx < 0 || presetIdx >= PRESETS.length) presetIdx = 0;
        Preset p = PRESETS[presetIdx];
        launchBattle(sp, p.nameKey, p.teamA, p.teamB, Component.translatable("title.gman_morph.battle_started"));
    }

    public static void startRandomBattle(ServerPlayer sp) {
        ServerLevel sl = (ServerLevel) sp.level();
        List<String> pool = new ArrayList<>();
        for (String id : RANDOM_TITAN_POOL) {
            if (ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id)) != null) {
                pool.add(id);
            }
        }
        if (pool.size() < 6) {
            for (String astroId : CUSTOM_ASTRO_FALLBACKS) {
                if (!pool.contains(astroId)) pool.add(astroId);
            }
        }
        Collections.shuffle(pool, new Random(sl.random.nextLong()));
        int perTeam = Math.min(pool.size() / 2, sl.random.nextBoolean() ? 2 : 3);
        String[] teamA = pool.subList(0, perTeam).toArray(new String[0]);
        String[] teamB = pool.subList(perTeam, perTeam * 2).toArray(new String[0]);
        launchBattle(sp, "gui.gman_morph.random_battle", teamA, teamB, Component.translatable("title.gman_morph.battle_random"));
    }

    private static void launchBattle(ServerPlayer sp, String nameKey, String[] teamAIds, String[] teamBIds, Component title) {
        ServerLevel sl = (ServerLevel) sp.level();
        ActiveBattle prev = ACTIVE.remove(sl.dimension());
        if (prev != null) prev.bossBar.removeAllPlayers();

        Vec3 lookH = new Vec3(sp.getLookAngle().x, 0, sp.getLookAngle().z);
        if (lookH.lengthSqr() < 0.01) lookH = new Vec3(0, 0, -1);
        lookH = lookH.normalize();
        Vec3 rightH = new Vec3(-lookH.z, 0, lookH.x);
        Vec3 center = sp.position().add(lookH.scale(26.0));

        List<Mob> spawnedA = spawnTeam(sl, teamAIds, center.add(rightH.scale(-12.0)), rightH, 0x44BBFF, 1);
        List<Mob> spawnedB = spawnTeam(sl, teamBIds, center.add(rightH.scale(12.0)), rightH.scale(-1.0), 0xFF3344, 2);

        for (int i = 0; i < spawnedA.size(); i++) {
            if (!spawnedB.isEmpty()) spawnedA.get(i).setTarget(spawnedB.get(i % spawnedB.size()));
        }
        for (int i = 0; i < spawnedB.size(); i++) {
            if (!spawnedA.isEmpty()) spawnedB.get(i).setTarget(spawnedA.get(i % spawnedA.size()));
        }

        ActiveBattle ab = new ActiveBattle(nameKey, center);
        for (Mob m : spawnedA) ab.teamA.add(m.getUUID());
        for (Mob m : spawnedB) ab.teamB.add(m.getUUID());
        updateBossBar(sl, ab, spawnedA, spawnedB);
        ACTIVE.put(sl.dimension(), ab);

        S2CScreenShakePacket.send(sl, center, 96.0f, 2.8f, 18);
        Component battleName = Component.translatable(nameKey);
        sp.sendSystemMessage(Component.translatable("msg.gman_morph.battle_started", battleName));
        TitleUtil.broadcastTitle(sl, center, 180.0, title, battleName, 6, 44, 12);
    }

    private static void updateBossBar(ServerLevel sl, ActiveBattle ab, List<Mob> liveA, List<Mob> liveB) {
        double hpA = 0.0, hpB = 0.0;
        for (Mob m : liveA) hpA += Math.max(0.0f, m.getHealth());
        for (Mob m : liveB) hpB += Math.max(0.0f, m.getHealth());
        double total = hpA + hpB;
        float progress = total > 0.01 ? (float) Math.max(0.02, Math.min(0.98, hpA / total)) : 0.5f;
        ab.bossBar.setProgress(progress);
        ab.bossBar.setName(Component.translatable("bossbar.gman_morph.battle_live", liveA.size(), liveB.size()));
        for (ServerPlayer p : sl.players()) {
            if (p.position().distanceToSqr(ab.center) < 180 * 180) {
                ab.bossBar.addPlayer(p);
            } else {
                ab.bossBar.removePlayer(p);
            }
        }
    }

    public static void tickServerLevel(ServerLevel sl) {
        if (sl.getGameTime() % 20 != 0) return;
        ActiveBattle ab = ACTIVE.get(sl.dimension());
        if (ab == null) return;

        List<Mob> liveA = pruneAndCollect(sl, ab.teamA);
        List<Mob> liveB = pruneAndCollect(sl, ab.teamB);

        if (liveA.isEmpty() || liveB.isEmpty()) {
            ab.bossBar.removeAllPlayers();
            ACTIVE.remove(sl.dimension());
            if (!liveA.isEmpty() || !liveB.isEmpty()) {
                boolean aWon = liveB.isEmpty();
                String winKey = aWon ? "msg.gman_morph.battle_win_a" : "msg.gman_morph.battle_win_b";
                String winTitleKey = aWon ? "title.gman_morph.battle_win_a" : "title.gman_morph.battle_win_b";
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, ab.center.add(0, 1.0, 0), 0, 24.0f, aWon ? 0xFFD93D : 0xFF3344, 30);
                Component battleName = Component.translatable(ab.nameKey);
                for (ServerPlayer p : sl.players()) {
                    if (p.position().distanceToSqr(ab.center) < 180 * 180) {
                        p.sendSystemMessage(Component.translatable(winKey, battleName));
                        TitleUtil.sendTitle(p, Component.translatable(winTitleKey), battleName, 8, 52, 16);
                        GManSounds.playHeal(p);
                    }
                }
            }
            return;
        }

        updateBossBar(sl, ab, liveA, liveB);

        // Keep idle Titans locked onto surviving opponents!
        for (int i = 0; i < liveA.size(); i++) {
            Mob m = liveA.get(i);
            if (m.getTarget() == null || !m.getTarget().isAlive()) m.setTarget(liveB.get(i % liveB.size()));
        }
        for (int i = 0; i < liveB.size(); i++) {
            Mob m = liveB.get(i);
            if (m.getTarget() == null || !m.getTarget().isAlive()) m.setTarget(liveA.get(i % liveA.size()));
        }
    }

    private static List<Mob> pruneAndCollect(ServerLevel sl, Set<UUID> set) {
        List<Mob> live = new ArrayList<>();
        Iterator<UUID> it = set.iterator();
        while (it.hasNext()) {
            Entity e = sl.getEntity(it.next());
            if (e instanceof Mob m && m.isAlive()) {
                live.add(m);
            } else {
                it.remove();
            }
        }
        return live;
    }

    private static List<Mob> spawnTeam(ServerLevel sl, String[] ids, Vec3 origin, Vec3 towardEnemy, int color, int teamNum) {
        List<Mob> out = new ArrayList<>();
        Vec3 line = new Vec3(-towardEnemy.z, 0, towardEnemy.x);
        float faceYaw = (float) Math.toDegrees(Math.atan2(-towardEnemy.x, towardEnemy.z));
        for (int i = 0; i < ids.length; i++) {
            String chosenId = ids[i];
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(chosenId));
            if (type == null) {
                chosenId = CUSTOM_ASTRO_FALLBACKS[(teamNum * 3 + i) % CUSTOM_ASTRO_FALLBACKS.length];
                type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(chosenId));
            }
            if (type == null) continue;
            Entity e = type.create(sl);
            if (!(e instanceof Mob mob)) continue;
            double offset = (i - (ids.length - 1) * 0.5) * 7.0;
            int sx = (int) Math.floor(origin.x + line.x * offset);
            int sz = (int) Math.floor(origin.z + line.z * offset);
            int sy = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
            if (sy < sl.getMinBuildHeight() + 4) sy = (int) Math.floor(origin.y);
            if (chosenId.contains("mothership") || chosenId.contains("carrier")) sy += 10;
            mob.moveTo(sx + 0.5, sy + 0.5, sz + 0.5, faceYaw, 0.0f);
            mob.yBodyRot = faceYaw;
            mob.yHeadRot = faceYaw;
            mob.addTag(BATTLE_TAG);
            mob.getPersistentData().putInt("gman_battle_team", teamNum);
            sl.addFreshEntity(mob);
            out.add(mob);
            S2CSpawnEffectPacket.send(sl, EffectKind.SUMMON_PILLAR, mob.position(), faceYaw, 3.2f, color, 34);
        }
        return out;
    }

    public static void spawnTrainingDummy(ServerPlayer sp, BlockPos origin) {
        ServerLevel sl = (ServerLevel) sp.level();
        List<Entity> existing = sl.getEntitiesOfClass(Entity.class, AABB.ofSize(Vec3.atCenterOf(origin), 64, 48, 64),
                e -> e.getTags().contains(DUMMY_TAG));
        while (existing.size() >= 2) {
            existing.remove(0).discard();
        }
        Vec3 lookH = new Vec3(sp.getLookAngle().x, 0, sp.getLookAngle().z);
        if (lookH.lengthSqr() < 0.01) lookH = new Vec3(0, 0, 1);
        lookH = lookH.normalize();
        double dx = origin.getX() + 0.5 + lookH.x * 5.0;
        double dz = origin.getZ() + 0.5 + lookH.z * 5.0;
        double dy = origin.getY() + 0.1;
        // Try staying on the same floor when spawned inside HQ, otherwise sample surface
        if (!sl.getBlockState(BlockPos.containing(dx, dy, dz)).isAir()) {
            dy = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(dx), (int) Math.floor(dz));
        }

        IronGolem dummy = EntityType.IRON_GOLEM.create(sl);
        if (dummy == null) return;
        dummy.moveTo(dx, dy, dz, sp.getYRot() + 180.0f, 0.0f);
        dummy.setNoAi(true);
        dummy.setPersistenceRequired();
        dummy.setGlowingTag(true);
        dummy.addTag(DUMMY_TAG);
        dummy.addTag(BATTLE_TAG);
        AttributeInstance maxHpAttr = dummy.getAttribute(Attributes.MAX_HEALTH);
        if (maxHpAttr != null) maxHpAttr.setBaseValue(DUMMY_MAX_HP);
        dummy.setHealth(DUMMY_MAX_HP);
        dummy.setCustomName(Component.translatable("entity.gman_morph.dps_dummy",
                (int) DUMMY_MAX_HP, (int) DUMMY_MAX_HP));
        dummy.setCustomNameVisible(true);
        sl.addFreshEntity(dummy);
        S2CSpawnEffectPacket.send(sl, EffectKind.HOLO_BEACON, new Vec3(dx, dy + 0.2, dz), sp.getYRot(), 1.6f, 0xCC55FF, 28);
        GManSounds.playShield(sp);
        sp.displayClientMessage(Component.translatable("msg.gman_morph.dummy_spawned"), true);
    }

    public static int clearBattleUnits(ServerLevel sl, Vec3 center, double radius, ServerPlayer notifier) {
        ActiveBattle ab = ACTIVE.remove(sl.dimension());
        if (ab != null) ab.bossBar.removeAllPlayers();
        List<Entity> list = sl.getEntitiesOfClass(Entity.class, AABB.ofSize(center, radius * 2, 200, radius * 2),
                e -> e.getTags().contains(BATTLE_TAG) || e.getTags().contains("gman_invasion_unit") || e.getTags().contains(DUMMY_TAG));
        for (Entity e : list) {
            e.discard();
        }
        if (notifier != null) {
            notifier.sendSystemMessage(Component.translatable("msg.gman_morph.battle_cleared", list.size()));
        }
        return list.size();
    }
}
