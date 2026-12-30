package com.skibidicraft.gmanmorph.morph;

import com.skibidicraft.gmanmorph.network.S2CScreenShakePacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class EvolutionManager {
    private static final List<List<String>> CHAINS = List.of(
            List.of("gman_1_0", "gman_2_0", "gman_3_0", "gman_4_0", "gman_4_5", "gman_5_0"),
            List.of("cameraman", "large_cameraman", "titan_cameraman_1", "titan_cameraman_2", "titan_cameraman_astro"),
            List.of("speakerman", "large_speakerman", "titan_speakerman_1", "titan_speakerman_2"),
            List.of("tvman", "large_tvman", "polycephaly_3", "titan_tvman_1", "titan_tvman_2", "titan_tvman_3"),
            List.of("canyon_reaper", "infected_titan_tv"),
            List.of("astro_interceptor", "astro_obliterator", "astro_detainer", "astro_duchess", "astro_juggernaut", "titan_astro_duchess", "astro_mothership"),
            List.of("scientist_toilet_1", "scientist_toilet_3", "scientist_toilet_4", "scientist_mech_2")
    );

    private EvolutionManager() {}

    public static @Nullable CharacterDef nextEvolution(CharacterDef cur) {
        if (cur == null || !cur.isMorphed()) return null;
        for (List<String> chain : CHAINS) {
            int idx = chain.indexOf(cur.id);
            if (idx >= 0) {
                for (int nextIdx = idx + 1; nextIdx < chain.size(); nextIdx++) {
                    CharacterDef candidate = CharacterRegistry.byIdOrNull(chain.get(nextIdx));
                    if (candidate != null && candidate.isAvailable()) {
                        return candidate;
                    }
                }
                return null;
            }
        }
        // Smart faction fallback so all forms can evolve upward to their faction's strongest form!
        CharacterDef best = null;
        for (CharacterDef d : CharacterRegistry.byFaction(cur.faction)) {
            if (d == cur || d.maxHealth <= cur.maxHealth + 1.0) continue;
            if (best == null || d.maxHealth < best.maxHealth) {
                best = d;
            }
        }
        return best;
    }

    public static void setEvolutionMode(ServerPlayer sp, boolean enabled) {
        MorphState state = MorphManager.get(sp);
        state.evolutionMode = enabled;
        MorphManager.saveToPersistent(sp);
        MorphManager.sync(sp);
        sp.sendSystemMessage(Component.translatable(enabled
                ? "msg.gman_morph.evo_toggled_on" : "msg.gman_morph.evo_toggled_off"));
    }

    public static void grantEnergy(ServerPlayer sp, int amount) {
        MorphState state = MorphManager.get(sp);
        if (!state.isMorphed()) return;
        CharacterDef next = nextEvolution(state.def());
        if (next == null) {
            state.coreEnergy = 100;
            MorphManager.saveToPersistent(sp);
            MorphManager.sync(sp);
            return;
        }
        state.coreEnergy = Math.min(100, state.coreEnergy + amount);
        if (state.coreEnergy >= 100) {
            performUpgrade(sp, next);
        } else {
            MorphManager.saveToPersistent(sp);
            MorphManager.sync(sp);
        }
    }

    public static void onMobKilled(ServerPlayer killer, LivingEntity victim) {
        MorphState state = MorphManager.get(killer);
        if (!state.evolutionMode || !state.isMorphed()) return;
        if (nextEvolution(state.def()) == null) return;
        double maxHp = victim.getMaxHealth();
        int gain = maxHp >= 400 ? 100 : (maxHp >= 80 ? 40 : 18);
        grantEnergy(killer, gain);
    }

    public static boolean forceUpgrade(ServerPlayer sp) {
        MorphState state = MorphManager.get(sp);
        CharacterDef next = nextEvolution(state.def());
        if (next == null) {
            sp.displayClientMessage(Component.translatable("msg.gman_morph.evo_max"), true);
            return false;
        }
        performUpgrade(sp, next);
        return true;
    }

    private static void performUpgrade(ServerPlayer sp, CharacterDef next) {
        MorphState state = MorphManager.get(sp);
        state.coreEnergy = 0;
        MorphManager.setForm(sp, next, true);
        sp.setHealth(sp.getMaxHealth());
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 1));
        sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1));
        if (sp.level() instanceof ServerLevel sl) {
            S2CSpawnEffectPacket.send(sl, EffectKind.SUMMON_PILLAR, sp.position(), sp.getYRot(), 3.2f, next.accentColor, 36);
            S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, sp.position().add(0, 0.3, 0), sp.getYRot(), 16.0f, next.accentColor, 26);
            S2CScreenShakePacket.send(sl, sp.position(), 40.0f, 2.6f, 16);
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 2.0, sp.getZ(), 48, 1.4, 2.0, 1.4, 0.3);
            sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.1f, 1.0f);
        }
        sp.sendSystemMessage(Component.translatable("msg.gman_morph.evo_up", next.displayName()));
        TitleUtil.sendTitle(sp, Component.translatable("title.gman_morph.evo_up"), next.displayName(), 6, 42, 14);
        MorphManager.saveToPersistent(sp);
        MorphManager.sync(sp);
    }
}
