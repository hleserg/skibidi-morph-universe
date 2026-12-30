package com.skibidicraft.gmanmorph.morph;

/** Shared dimensions for the ship, its morph and the four barrel tips in art/obliterator.py. */
public final class Obliterator {
    private Obliterator() {}

    public static final float RAW_HEIGHT = 48f / 16f;
    public static final float SPAN_RATIO = 122f / 48f;
    public static final float DEPTH_RATIO = 60f / 48f;
    public static final float[][] MUZZLES = {
            {-28f / 48, 13f / 48, 29f / 48}, {28f / 48, 13f / 48, 29f / 48},
            {-45f / 48, 14f / 48, 24f / 48}, {45f / 48, 14f / 48, 24f / 48}
    };
}
