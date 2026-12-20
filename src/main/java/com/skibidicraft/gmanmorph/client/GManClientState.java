package com.skibidicraft.gmanmorph.client;

import com.skibidicraft.gmanmorph.client.render.GManMorphAnimatable;
import com.skibidicraft.gmanmorph.client.render.GManMorphRenderer;
import com.skibidicraft.gmanmorph.client.render.GManVisualEffects;
import com.skibidicraft.gmanmorph.morph.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class GManClientState {
    private static volatile boolean renderingInventory = false;
    private static boolean wasHoldDown = false;
    private static int heldSlotClient = -1;

    private static final Map<String, GManMorphRenderer> RENDERERS = new ConcurrentHashMap<>();
    private static final Map<String, GManMorphAnimatable> ANIMATABLES = new ConcurrentHashMap<>();
    private static final Set<String> FAVORITES = ConcurrentHashMap.newKeySet();
    private static boolean favoritesLoaded = false;

    private static final UUID PREVIEW_UUID = UUID.fromString("00000000-0000-0000-0000-000000000999");

    private GManClientState() {}

    public static boolean isRenderingInventory() { return renderingInventory; }
    public static void setRenderingInventory(boolean value) { renderingInventory = value; }

    public static boolean wasHoldDown() { return wasHoldDown; }
    public static void setWasHoldDown(boolean value) { wasHoldDown = value; }

    public static int getHeldSlotClient() { return heldSlotClient; }
    public static void setHeldSlotClient(int slot) { heldSlotClient = slot; }

    public static GManMorphRenderer getRenderer(CharacterDef def) {
        return RENDERERS.computeIfAbsent(def.id, id -> new GManMorphRenderer(def));
    }

    public static GManMorphAnimatable getAnimatable(UUID playerId, CharacterDef def) {
        String key = playerId.toString() + ":" + def.id;
        return ANIMATABLES.computeIfAbsent(key, k -> new GManMorphAnimatable(playerId, def));
    }

    public static GManMorphAnimatable getPreviewAnimatable(CharacterDef def) {
        return getAnimatable(PREVIEW_UUID, def);
    }

    public static Component getDynamicSkillName(int slot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            MorphState st = MorphManager.get(mc.player);
            if (st.isMorphed()) {
                SkillSpec sk = st.def().skill(slot);
                if (sk != null) {
                    return Component.literal("[" + (slot + 1) + "] ")
                            .append(sk.displayName())
                            .withStyle(Style.EMPTY.withColor(sk.colorRgb));
                }
            }
        }
        return Component.translatable("item.gman_morph.skill_slot_" + (slot + 1));
    }

    private static Path favFile() {
        return FMLPaths.CONFIGDIR.get().resolve("gman_morph_favorites.txt");
    }

    public static Set<String> getFavorites() {
        if (!favoritesLoaded) {
            favoritesLoaded = true;
            try {
                Path p = favFile();
                if (Files.exists(p)) {
                    for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                        String id = line.trim();
                        if (!id.isEmpty()) FAVORITES.add(id);
                    }
                } else {
                    // Sensible starter favorites for kids!
                    FAVORITES.addAll(List.of("astro_duchess", "titan_astro_duchess", "astro_juggernaut", "gman_4_0", "gman_5_0", "titan_tvman_3", "titan_cameraman_2", "scientist_mech_2"));
                }
            } catch (Exception ignored) {}
        }
        return FAVORITES;
    }

    public static boolean isFavorite(String id) {
        return getFavorites().contains(id);
    }

    public static void toggleFavorite(String id) {
        Set<String> favs = getFavorites();
        if (!favs.remove(id)) favs.add(id);
        try {
            Files.write(favFile(), new ArrayList<>(favs), StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
    }

    public static void clear() {
        ANIMATABLES.clear();
        RENDERERS.clear();
        GManVisualEffects.clear();
        MorphManager.clearClient();
        renderingInventory = false;
        wasHoldDown = false;
        heldSlotClient = -1;
    }
}
