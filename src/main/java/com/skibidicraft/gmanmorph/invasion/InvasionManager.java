package com.skibidicraft.gmanmorph.invasion;

import com.skibidicraft.gmanmorph.morph.EvolutionManager;
import com.skibidicraft.gmanmorph.morph.GManAbilities;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

public final class InvasionManager {
    public enum Side {
        DEFEND_ALLIANCE("alliance", "gui.gman_morph.inv_alliance"),
        LEAD_ASTRO("astro", "gui.gman_morph.inv_astro"),
        LEAD_GMAN("gman", "gui.gman_morph.inv_gman");

        public final String id;
        public final String langKey;

        Side(String id, String langKey) {
            this.id = id;
            this.langKey = langKey;
        }

        public static Side byId(String id) {
            for (Side s : values()) {
                if (s.id.equalsIgnoreCase(id)) return s;
            }
            return DEFEND_ALLIANCE;
        }
    }

    private static final class ActiveInvasion {
        final BlockPos anchor;
        final Side side;
        final ServerBossEvent bossBar;
        int wave = 0; // 1..5
        int nextWaveDelay = 0;
        int waveInitialCount = 1;
        final Set<UUID> enemies = new HashSet<>();
        final Set<UUID> allies = new HashSet<>();

        ActiveInvasion(BlockPos anchor, Side side) {
            this.anchor = anchor;
            this.side = side;
            this.bossBar = new ServerBossEvent(
                    Component.translatable("bossbar.gman_morph.inv_init"),
                    BossEvent.BossBarColor.RED,
                    BossEvent.BossBarOverlay.PROGRESS
            );
        }
    }

    private static final Map<ResourceKey<Level>, ActiveInvasion> ACTIVE = new HashMap<>();

    private InvasionManager() {}

    public static void clearAll() {
        for (ActiveInvasion inv : ACTIVE.values()) {
            inv.bossBar.removeAllPlayers();
        }
        ACTIVE.clear();
    }

    public static void startInvasion(ServerPlayer sp, Side side) {
        ServerLevel sl = (ServerLevel) sp.level();
        stopInvasion(sl, null);

        ActiveInvasion inv = new ActiveInvasion(sp.blockPosition(), side);
        ACTIVE.put(sl.dimension(), inv);

        for (ServerPlayer p : sl.players()) {
            if (p.blockPosition().distSqr(inv.anchor) < 220 * 220) {
                inv.bossBar.addPlayer(p);
                p.sendSystemMessage(Component.translatable("msg.gman_morph.inv_started", Component.translatable(side.langKey)));
            }
        }
        sl.playSound(null, inv.anchor.getX(), inv.anchor.getY() + 10, inv.anchor.getZ(),
                SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2.5f, 0.8f);
        S2CScreenShakePacket.send(sl, Vec3.atCenterOf(inv.anchor), 120.0f, 2.4f, 18);

        // Spawn reinforcing Titan ally for player's chosen side!
        spawnReinforcement(sl, inv, side, sp.getUUID());
        spawnNextWave(sl, inv);
    }

    public static void stopInvasion(ServerLevel sl, ServerPlayer notifier) {
        ActiveInvasion inv = ACTIVE.remove(sl.dimension());
        if (inv != null) {
            inv.bossBar.removeAllPlayers();
            for (UUID id : inv.enemies) {
                Entity e = sl.getEntity(id);
                if (e != null) e.discard();
            }
            for (UUID id : inv.allies) {
                Entity e = sl.getEntity(id);
                if (e != null) e.discard();
            }
            if (notifier != null) {
                notifier.sendSystemMessage(Component.translatable("msg.gman_morph.inv_stopped"));
            }
        }
    }

    private static void spawnReinforcement(ServerLevel sl, ActiveInvasion inv, Side side, UUID ownerId) {
        String[] pool = switch (side) {
            case LEAD_ASTRO -> new String[]{"gman_morph:astro_duchess", "gman_morph:astro_obliterator"};
            case LEAD_GMAN -> new String[]{"skibidi_craft:titan_gman", "skibidi_toilet_vit:gman_4"};
            default -> new String[]{"skibidi_toilet_vit:titancammeraman_20", "skibidi_toilet_vit:titanspikerman_20", "skibidi_toilet_vit:tvmantitan_30"};
        };
        for (int i = 0; i < 2; i++) {
            String chosen = pool[i % pool.length];
            String fallback = i == 0 ? "gman_morph:astro_duchess" : "gman_morph:astro_obliterator";
            Mob m = spawnWithFallback(sl, chosen, fallback, inv.anchor, 10 + i * 4, i * 180.0);
            if (m != null) {
                m.addTag(GManAbilities.ALLY_TAG);
                m.addTag("gman_invasion_unit");
                m.getPersistentData().putInt("gman_battle_team", 1);
                m.getPersistentData().putUUID("gman_owner", ownerId);
                inv.allies.add(m.getUUID());
                S2CSpawnEffectPacket.send(sl, EffectKind.SUMMON_PILLAR, m.position(), 0, 2.8f, 0x22DDFF, 32);
            }
        }
    }

    private static void spawnNextWave(ServerLevel sl, ActiveInvasion inv) {
        inv.wave++;
        inv.enemies.clear();
        String[] waveIds = getWavePool(inv.side, inv.wave);
        int count = waveIds.length;

        for (int i = 0; i < count; i++) {
            double ang = (360.0 * i) / count;
            double dist = 26.0 + (i % 2) * 8.0;
            String waveFallback = switch (inv.wave) {
                case 1 -> "gman_morph:astro_interceptor";
                case 2 -> (i % 2 == 0 ? "gman_morph:astro_obliterator" : "gman_morph:astro_interceptor");
                case 3 -> (i == 0 ? "gman_morph:astro_carrier" : "gman_morph:astro_obliterator");
                case 4 -> (i == 0 ? "gman_morph:astro_duchess" : "gman_morph:astro_carrier");
                default -> (i == 0 ? "gman_morph:titan_astro_duchess" : "gman_morph:astro_mothership");
            };
            Mob m = spawnWithFallback(sl, waveIds[i], waveFallback, inv.anchor, dist, ang);
            if (m != null) {
                m.addTag("gman_invasion_unit");
                m.getPersistentData().putInt("gman_battle_team", 2);
                inv.enemies.add(m.getUUID());
                S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING, m.position().add(0, 6, 0), (float) ang, 4.5f, 0xFF3344, 24);
                S2CSpawnEffectPacket.send(sl, EffectKind.SUMMON_PILLAR, m.position(), (float) ang, 2.6f, 0xFF2244, 30);
            }
        }

        inv.waveInitialCount = Math.max(1, inv.enemies.size());
        inv.bossBar.setName(Component.translatable("bossbar.gman_morph.inv_wave", inv.wave, inv.enemies.size()));
        inv.bossBar.setProgress(1.0f);
        sl.playSound(null, inv.anchor.getX(), inv.anchor.getY() + 10, inv.anchor.getZ(),
                SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2.5f, 0.72f + inv.wave * 0.06f);
        S2CScreenShakePacket.send(sl, Vec3.atCenterOf(inv.anchor), 120.0f, 2.0f + inv.wave * 0.25f, 16);

        // Fresh wave reinforcement hero on waves 2..5 so fights stay epic even if early allies fell!
        if (inv.wave >= 2) {
            spawnWaveReinforcement(sl, inv);
        }

        for (ServerPlayer p : sl.players()) {
            if (p.blockPosition().distSqr(inv.anchor) < 220 * 220) {
                inv.bossBar.addPlayer(p);
                p.sendSystemMessage(Component.translatable("msg.gman_morph.inv_wave", inv.wave));
                Component waveTitle = inv.wave >= 5
                        ? Component.translatable("title.gman_morph.wave_final")
                        : Component.translatable("title.gman_morph.wave_num", inv.wave);
                Component waveSub = Component.translatable("title.gman_morph.wave_sub", Component.translatable(inv.side.langKey), inv.enemies.size());
                TitleUtil.sendTitle(p, waveTitle, waveSub, 6, 46, 12);
            }
        }
    }

    private static void spawnWaveReinforcement(ServerLevel sl, ActiveInvasion inv) {
        String hero = switch (inv.side) {
            case LEAD_ASTRO -> inv.wave >= 4 ? "gman_morph:titan_astro_duchess" : "gman_morph:astro_duchess";
            case LEAD_GMAN -> inv.wave >= 4 ? "skibidi_craft:titan_gman" : "skibidi_toilet_vit:gman_4";
            default -> inv.wave >= 4 ? "skibidi_craft:titan_cameraman_astro_hand" : "skibidi_toilet_vit:tvmantitan_30";
        };
        Mob m = spawnWithFallback(sl, hero, inv.wave >= 4 ? "gman_morph:titan_astro_duchess" : "gman_morph:astro_obliterator", inv.anchor, 12.0, inv.wave * 72.0);
        if (m != null) {
            m.addTag(GManAbilities.ALLY_TAG);
            m.addTag("gman_invasion_unit");
            m.getPersistentData().putInt("gman_battle_team", 1);
            inv.allies.add(m.getUUID());
            S2CSpawnEffectPacket.send(sl, EffectKind.SUMMON_PILLAR, m.position(), 0, 3.0f, 0x22DDFF, 32);
            for (ServerPlayer p : sl.players()) {
                if (p.blockPosition().distSqr(inv.anchor) < 220 * 220) {
                    p.sendSystemMessage(Component.translatable("msg.gman_morph.inv_reinforce"));
                }
            }
        }
    }

    private static String[] getWavePool(Side side, int wave) {
        if (side == Side.LEAD_ASTRO) {
            return switch (wave) {
                case 1 -> new String[]{"skibidi_toilet_vit:cammeraman", "skibidi_toilet_vit:spikerman", "skibidi_toilet_vit:tvman", "skibidi_toilet_vit:bigcameraman"};
                case 2 -> new String[]{"skibidi_toilet_vit:bigcameraman", "skibidi_toilet_vit:bigspikerman", "skibidi_toilet_vit:bigtvman", "skibidi_toilet_vit:stridercamera"};
                case 3 -> new String[]{"skibidi_toilet_vit:titancammeraman", "skibidi_toilet_vit:titanspikerman", "skibidi_toilet_vit:camerawoman"};
                case 4 -> new String[]{"skibidi_toilet_vit:titancammeraman_20", "skibidi_toilet_vit:tvmantitan_20", "skibidi_toilet_vit:darkspikerman"};
                default -> new String[]{"skibidi_craft:titan_cameraman_astro_hand", "skibidi_toilet_vit:tvmantitan_30", "skibidi_toilet_vit:titanspikerman_20"};
            };
        }
        if (side == Side.LEAD_GMAN) {
            return switch (wave) {
                case 1 -> new String[]{"gman_morph:astro_interceptor", "skibidi_toilet_vit:cammeraman", "skibidi_toilet_vit:spikerman", "gman_morph:astro_interceptor"};
                case 2 -> new String[]{"gman_morph:astro_obliterator", "skibidi_toilet_vit:bigcameraman", "skibidi_toilet_vit:bigtvman"};
                case 3 -> new String[]{"skibidi_craft:astro_detainer", "skibidi_toilet_vit:titanspikerman", "gman_morph:astro_obliterator"};
                case 4 -> new String[]{"gman_morph:astro_duchess", "skibidi_toilet_vit:titancammeraman_20", "skibidi_craft:astro_juggernaut"};
                default -> new String[]{"gman_morph:titan_astro_duchess", "skibidi_craft:titan_cameraman_astro_hand", "skibidi_toilet_vit:tvmantitan_30"};
            };
        }
        return switch (wave) {
            case 1 -> new String[]{"gman_morph:astro_interceptor", "gman_morph:astro_interceptor", "gman_morph:astro_interceptor", "gman_morph:astro_interceptor"};
            case 2 -> new String[]{"gman_morph:astro_obliterator", "gman_morph:astro_obliterator", "skibidi_toilet_vit:astro_toilet_scorpio", "gman_morph:astro_interceptor"};
            case 3 -> new String[]{"gman_morph:astro_carrier", "gman_morph:astro_obliterator", "skibidi_craft:astro_detainer", "gman_morph:astro_interceptor"};
            case 4 -> new String[]{"gman_morph:astro_duchess", "skibidi_craft:astro_juggernaut", "gman_morph:astro_carrier"};
            default -> new String[]{"gman_morph:titan_astro_duchess", "gman_morph:astro_mothership", "skibidi_craft:astro_juggernaut"};
        };
    }

    private static Mob spawnWithFallback(ServerLevel sl, String preferred, String fallback,
                                         BlockPos anchor, double dist, double angDeg) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(preferred));
        if (type == null) {
            type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(fallback));
        }
        if (type == null) return null;
        Entity e = type.create(sl);
        if (!(e instanceof Mob mob)) return null;

        double rad = Math.toRadians(angDeg);
        int sx = anchor.getX() + (int) Math.round(Math.cos(rad) * dist);
        int sz = anchor.getZ() + (int) Math.round(Math.sin(rad) * dist);
        int sy = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
        if (sy < sl.getMinBuildHeight() + 4) sy = anchor.getY();
        if (preferred.contains("mothership") || preferred.contains("carrier") || preferred.contains("interceptor") || preferred.contains("obliterator")) {
            sy += 8;
        }
        mob.moveTo(sx + 0.5, sy + 0.5, sz + 0.5, (float) (angDeg + 180.0), 0.0f);
        sl.addFreshEntity(mob);
        return mob;
    }

    public static void tickServerLevel(ServerLevel sl) {
        ActiveInvasion inv = ACTIVE.get(sl.dimension());
        if (inv == null) return;

        // Auto-sync boss bar for players entering the invasion zone mid-fight
        if (sl.getGameTime() % 20 == 0) {
            for (ServerPlayer p : sl.players()) {
                if (p.blockPosition().distSqr(inv.anchor) < 220 * 220) {
                    inv.bossBar.addPlayer(p);
                }
            }
        }

        // Clean dead enemy references, prevent runaway stragglers, and keep wave AI actively engaged!
        Mob firstLiveEnemy = null;
        Iterator<UUID> it = inv.enemies.iterator();
        while (it.hasNext()) {
            Entity e = sl.getEntity(it.next());
            if (e == null || !e.isAlive()) {
                it.remove();
                continue;
            }
            if (e instanceof Mob m) {
                if (firstLiveEnemy == null) firstLiveEnemy = m;
                // Pull stragglers back if they flew > 110 blocks from invasion anchor
                double dx = m.getX() - inv.anchor.getX();
                double dz = m.getZ() - inv.anchor.getZ();
                if (dx * dx + dz * dz > 110.0 * 110.0) {
                    int ny = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, inv.anchor.getX() + 18, inv.anchor.getZ()) + 6;
                    m.teleportTo(inv.anchor.getX() + 18.5, ny, inv.anchor.getZ() + 0.5);
                    S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING, m.position(), 0, 3.8f, 0xFF3344, 14);
                }
                // Periodically re-aggro idle wave mobs onto nearest ally or survival player
                if (sl.getGameTime() % 20 == 0 && (m.getTarget() == null || !m.getTarget().isAlive())) {
                    Mob targetAlly = null;
                    double bestD = Double.MAX_VALUE;
                    for (UUID aid : inv.allies) {
                        Entity ae = sl.getEntity(aid);
                        if (ae instanceof Mob am && am.isAlive()) {
                            double d = am.distanceToSqr(m);
                            if (d < bestD) { bestD = d; targetAlly = am; }
                        }
                    }
                    if (targetAlly != null) {
                        m.setTarget(targetAlly);
                    } else {
                        for (ServerPlayer p : sl.players()) {
                            if (!p.isCreative() && !p.isSpectator() && p.blockPosition().distSqr(inv.anchor) < 120 * 120) {
                                m.setTarget(p);
                                break;
                            }
                        }
                    }
                }
            }
        }
        // Keep invasion allies actively chasing the wave enemies!
        if (sl.getGameTime() % 20 == 0 && firstLiveEnemy != null) {
            for (UUID aid : inv.allies) {
                Entity ae = sl.getEntity(aid);
                if (ae instanceof Mob am && am.isAlive() && (am.getTarget() == null || !am.getTarget().isAlive())) {
                    am.setTarget(firstLiveEnemy);
                }
            }
        }
        if (inv.enemies.size() <= 3) {
            for (UUID id : inv.enemies) {
                Entity e = sl.getEntity(id);
                if (e instanceof Mob m) {
                    m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
                }
            }
        }

        if (inv.nextWaveDelay > 0) {
            inv.nextWaveDelay--;
            inv.bossBar.setName(Component.translatable("bossbar.gman_morph.inv_prep", inv.wave + 1, inv.nextWaveDelay / 20 + 1));
            inv.bossBar.setProgress(1.0f - (float) inv.nextWaveDelay / 100.0f);
            if (inv.nextWaveDelay == 0) {
                spawnNextWave(sl, inv);
            }
            return;
        }

        int alive = inv.enemies.size();
        inv.bossBar.setName(Component.translatable("bossbar.gman_morph.inv_wave", inv.wave, alive));
        inv.bossBar.setProgress(Math.max(0.0f, Math.min(1.0f, (float) alive / inv.waveInitialCount)));

        if (alive == 0) {
            if (inv.wave >= 5) {
                // VICTORY!
                inv.bossBar.removeAllPlayers();
                ACTIVE.remove(sl.dimension());
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, Vec3.atCenterOf(inv.anchor), 0, 28.0f, 0xFFD93D, 36);
                S2CScreenShakePacket.send(sl, Vec3.atCenterOf(inv.anchor), 120.0f, 2.2f, 18);
                for (ServerPlayer p : sl.players()) {
                    if (p.blockPosition().distSqr(inv.anchor) < 220 * 220) {
                        p.sendSystemMessage(Component.translatable("msg.gman_morph.inv_victory"));
                        TitleUtil.sendTitle(p,
                                Component.translatable("title.gman_morph.inv_victory"),
                                Component.translatable("title.gman_morph.inv_victory_sub"), 8, 60, 18);
                        EvolutionManager.grantEnergy(p, 100);
                        GManSounds.playHeal(p);
                    }
                }
            } else {
                inv.nextWaveDelay = 100; // 5-second breather between waves
            }
        }
    }
}
