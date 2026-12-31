package com.skibidicraft.gmanmorph.portal;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public enum LandmarkKind {
    CAMERA_BASE("camera", 0x33BBFF, "§b", 1, 220, -160, 16, 15, 19, 0.5, 10.5, 180.0f, 22.0),
    TV_BASE("tv", 0xBB55FF, "§d", 1, -230, -150, 16, 15, 20, 0.5, 10.5, 180.0f, 22.0),
    SPEAKER_BASE("speaker", 0xFF3344, "§c", 1, 240, 130, 15, 14, 19, 0.5, 9.5, 180.0f, 20.0),
    ASTRO_CITADEL("astro", 0xFF6622, "§6", 1, -250, 140, 16, 16, 22, 0.5, 10.5, 180.0f, 22.0),
    SKIBIDI_CATHEDRAL("cathedral", 0xFFDD44, "§e", 2, 120, 280, 13, 15, 21, 0.5, 10.5, 180.0f, 20.0),
    EP1_BATHROOM("bathroom", 0x55FF88, "§a", 2, -130, 280, 11, 12, 15, 0.5, 6.5, 180.0f, 16.0),
    SOVIET_SILO("soviet", 0xEE3333, "§c", 2, 280, -340, 17, 17, 23, 0.5, 9.5, 180.0f, 24.0),
    RED_CANYON("canyon", 0xFF8A42, "§6", 3, 560, -280, 35, 33, 38, 0.5, 23.5, 180.0f, 62),
    SKY_CITY("sky", 0xD29BFF, "§d", 3, -520, -330, 32, 46, 42, 0.5, 29.5, 180.0f, 72),
    FIRE_CRATER("crater", 0xFF453A, "§c", 3, 510, 310, 33, 33, 33, 0.5, 24.5, 180.0f, 60),
    TITAN_VALLEY("valley", 0x4DECCC, "§b", 3, -530, 320, 35, 33, 36, 0.5, 24.5, 180.0f, 62),
    PALACE("palace", 0xFFD351, "§6", 3, 0, 680, 88, 72, 128, 0.5, -20.5, 180.0f, 134);

    public boolean isExpedition() {
        return tabIndex == 3;
    }

    public final String id;
    public final int colorRgb;
    public final String chatColor;
    public final int tabIndex;
    public final int defaultOffX;
    public final int defaultOffZ;
    public final int halfX;
    public final int halfZ;
    public final int maxHeight;
    public final double tpOffsetX;
    public final double tpOffsetZ;
    public final float tpYaw;
    public final double buildDistance;

    LandmarkKind(String id, int colorRgb, String chatColor, int tabIndex,
                 int defaultOffX, int defaultOffZ,
                 int halfX, int halfZ, int maxHeight,
                 double tpOffsetX, double tpOffsetZ, float tpYaw, double buildDistance) {
        this.id = id;
        this.colorRgb = colorRgb;
        this.chatColor = chatColor;
        this.tabIndex = tabIndex;
        this.defaultOffX = defaultOffX;
        this.defaultOffZ = defaultOffZ;
        this.halfX = halfX;
        this.halfZ = halfZ;
        this.maxHeight = maxHeight;
        this.tpOffsetX = tpOffsetX;
        this.tpOffsetZ = tpOffsetZ;
        this.tpYaw = tpYaw;
        this.buildDistance = buildDistance;
    }

    public String langBase() {
        return "landmark.gman_morph." + id;
    }

    public static @Nullable LandmarkKind byId(@Nullable String id) {
        if (id == null || id.isEmpty()) return null;
        String lower = id.toLowerCase(Locale.ROOT);
        for (LandmarkKind k : values()) {
            if (k.id.equals(lower)) return k;
        }
        return null;
    }
}
