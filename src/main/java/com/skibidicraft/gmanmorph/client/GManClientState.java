package com.skibidicraft.gmanmorph.client;

import com.skibidicraft.gmanmorph.client.render.FigureRenderer;
import com.skibidicraft.gmanmorph.client.render.GManMorphAnimatable;
import com.skibidicraft.gmanmorph.client.render.GManMorphRenderer;
import com.skibidicraft.gmanmorph.client.render.GManVisualEffects;
import com.skibidicraft.gmanmorph.morph.*;
import com.skibidicraft.gmanmorph.network.S2CSyncLocationsPacket.LandmarkSync;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;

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

    // Synced mod world locations & toggleable on-screen compass arrow navigator
    private static boolean hasLostCityDim = false;
    @Nullable private static BlockPos overworldPortal = null;
    @Nullable private static BlockPos overworldHq = null;
    @Nullable private static BlockPos cityPortal = null;
    @Nullable private static BlockPos cityHq = null;
    @Nullable private static BlockPos alphaBase = null;
    private static boolean alphaInCity = false;
    private static final Map<String, BlockPos> LANDMARK_POS = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> LANDMARK_IN_CITY = new ConcurrentHashMap<>();
    private static boolean wildSpawnsDisabled = false;
    @Nullable private static BlockPos playerBasePos = null;
    private static String playerBaseDim = "";
    private static boolean playerBaseAutoSave = true;
    private static int playerBaseRadius = 32;
    private static int setupSide;
    private static int setupRed;
    private static int setupBlue;
    private static int siegeActiveMask = 0;
    private static int siegeAstroCount = 0;
    private static int siegeAllianceCount = 0;
    private static int siegeSkibidiCount = 0;
    private static int siegeSavedBlocks = 0;
    private static boolean siegeIgnorePlayer = false;
    private static boolean siegeBreakWorld = true;
    private static boolean siegeReinforcements = true;
    private static boolean navigatorEnabled = true;
    private static boolean navPrefLoaded = false;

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

    public static void setLocations(boolean hasCity,
                                    @Nullable BlockPos owPortal,
                                    @Nullable BlockPos owHq,
                                    @Nullable BlockPos cPortal,
                                    @Nullable BlockPos cHq,
                                    @Nullable BlockPos aBase,
                                    boolean aInCity,
                                    Map<String, LandmarkSync> landmarks,
                                    boolean disableWildSpawns,
                                    @Nullable BlockPos pBasePos,
                                    String pBaseDim,
                                    boolean pBaseAutoSave,
                                    int pBaseRadius) {
        hasLostCityDim = hasCity;
        overworldPortal = owPortal;
        overworldHq = owHq;
        cityPortal = cPortal;
        cityHq = cHq;
        alphaBase = aBase;
        alphaInCity = aInCity;
        wildSpawnsDisabled = disableWildSpawns;
        playerBasePos = pBasePos;
        playerBaseDim = pBaseDim == null ? "" : pBaseDim;
        playerBaseAutoSave = pBaseAutoSave;
        playerBaseRadius = pBaseRadius;
        LANDMARK_POS.clear();
        LANDMARK_IN_CITY.clear();
        if (landmarks != null) {
            for (Map.Entry<String, LandmarkSync> e : landmarks.entrySet()) {
                LANDMARK_POS.put(e.getKey(), e.getValue().pos());
                LANDMARK_IN_CITY.put(e.getKey(), e.getValue().inCity());
            }
        }
    }

    public static boolean hasLostCityDim() { return hasLostCityDim; }
    public static @Nullable BlockPos getOverworldPortal() { return overworldPortal; }
    public static @Nullable BlockPos getOverworldHq() { return overworldHq; }
    public static @Nullable BlockPos getCityPortal() { return cityPortal; }
    public static @Nullable BlockPos getCityHq() { return cityHq; }
    public static @Nullable BlockPos getAlphaBase() { return alphaBase; }
    public static boolean isAlphaInCity() { return alphaInCity; }
    public static @Nullable BlockPos getLandmarkPos(String id) { return LANDMARK_POS.get(id); }
    public static boolean isLandmarkInCity(String id) { return Boolean.TRUE.equals(LANDMARK_IN_CITY.get(id)); }
    public static boolean isWildSpawnsDisabled() { return wildSpawnsDisabled; }
    public static @Nullable BlockPos getPlayerBasePos() { return playerBasePos; }
    public static String getPlayerBaseDim() { return playerBaseDim; }
    public static boolean isPlayerBaseAutoSave() { return playerBaseAutoSave; }
    public static int getPlayerBaseRadius() { return playerBaseRadius; }

    public static void updateSetup(int side, int red, int blue) {
        setupSide = side;
        setupRed = red;
        setupBlue = blue;
    }

    public static int getSetupSide() { return setupSide; }
    public static int getSetupRed() { return setupRed; }
    public static int getSetupBlue() { return setupBlue; }
    public static boolean isPlacing() { return setupSide == 1 || setupSide == 2; }

    public static Component setupShortcut() {
        if (GManKeybinds.MENU.isUnbound()) return Component.empty();
        Component key = GManKeybinds.MENU.getTranslatedKeyMessage();
        if (GManKeybinds.MENU.isDefault() && "П".equalsIgnoreCase(key.getString())) {
            key = Component.literal("G/П");
        }
        return Component.translatable(isPlacing() ? "gui.gman_morph.setup_key_start" : "gui.gman_morph.setup_key_pause", key);
    }

    public static void setSiegeState(int activeMask, int astro, int alliance, int skibidi,
                                     int savedBlocks, boolean ignorePlayer, boolean breakWorld, boolean reinforce) {
        siegeActiveMask = activeMask;
        siegeAstroCount = astro;
        siegeAllianceCount = alliance;
        siegeSkibidiCount = skibidi;
        siegeSavedBlocks = savedBlocks;
        siegeIgnorePlayer = ignorePlayer;
        siegeBreakWorld = breakWorld;
        siegeReinforcements = reinforce;
    }

    public static int getSiegeActiveMask() { return siegeActiveMask; }
    public static int getSiegeAstroCount() { return siegeAstroCount; }
    public static int getSiegeAllianceCount() { return siegeAllianceCount; }
    public static int getSiegeSkibidiCount() { return siegeSkibidiCount; }
    public static int getSiegeSavedBlocks() { return siegeSavedBlocks; }
    public static boolean isSiegeIgnorePlayer() { return siegeIgnorePlayer; }
    public static boolean isSiegeBreakWorld() { return siegeBreakWorld; }
    public static boolean isSiegeReinforcements() { return siegeReinforcements; }

    private static Path navFile() {
        return FMLPaths.CONFIGDIR.get().resolve("gman_morph_nav.txt");
    }

    public static boolean isNavigatorEnabled() {
        if (!navPrefLoaded) {
            navPrefLoaded = true;
            try {
                Path p = navFile();
                if (Files.exists(p)) {
                    String s = Files.readString(p, StandardCharsets.UTF_8).trim();
                    navigatorEnabled = !"false".equalsIgnoreCase(s);
                }
            } catch (Exception ignored) {}
        }
        return navigatorEnabled;
    }

    public static void setNavigatorEnabled(boolean enabled) {
        navigatorEnabled = enabled;
        navPrefLoaded = true;
        try {
            Files.writeString(navFile(), enabled ? "true" : "false", StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
    }

    public static boolean toggleNavigator() {
        boolean next = !isNavigatorEnabled();
        setNavigatorEnabled(next);
        return next;
    }

    public static void clear() {
        FigureRenderer.clear();
        ANIMATABLES.clear();
        RENDERERS.clear();
        GManVisualEffects.clear();
        MorphManager.clearClient();
        hasLostCityDim = false;
        overworldPortal = null;
        overworldHq = null;
        cityPortal = null;
        cityHq = null;
        alphaBase = null;
        alphaInCity = false;
        wildSpawnsDisabled = false;
        playerBasePos = null;
        playerBaseDim = "";
        playerBaseAutoSave = true;
        playerBaseRadius = 32;
        updateSetup(0, 0, 0);
        siegeActiveMask = 0;
        siegeAstroCount = 0;
        siegeAllianceCount = 0;
        siegeSkibidiCount = 0;
        siegeSavedBlocks = 0;
        siegeIgnorePlayer = false;
        siegeBreakWorld = true;
        siegeReinforcements = true;
        LANDMARK_POS.clear();
        LANDMARK_IN_CITY.clear();
        renderingInventory = false;
        wasHoldDown = false;
        heldSlotClient = -1;
    }
}
