package com.skibidicraft.gmanmorph.morph;

public enum ScaleClass {
    AGENT(2.05f, 0.75f, 1.95f, 1.25f, 0.5, 1.0, 0.85f),
    LARGE_UNIT(3.5f, 1.4f, 3.2f, 1.95f, 1.0, 2.5, 1.0f),
    TITAN(7.4f, 2.6f, 6.0f, 3.8f, 2.0, 5.5, 1.25f),
    COLOSSAL(11.5f, 4.0f, 9.0f, 6.2f, 3.0, 8.5, 1.55f);

    public final float visualHeight;
    public final float hitboxWidth;
    public final float hitboxHeight;
    public final float cameraMult;
    public final double stepAdd;
    public final double reachAdd;
    public final float damageMult;

    ScaleClass(float visualHeight, float hitboxWidth, float hitboxHeight,
               float cameraMult, double stepAdd, double reachAdd, float damageMult) {
        this.visualHeight = visualHeight;
        this.hitboxWidth = hitboxWidth;
        this.hitboxHeight = hitboxHeight;
        this.cameraMult = cameraMult;
        this.stepAdd = stepAdd;
        this.reachAdd = reachAdd;
        this.damageMult = damageMult;
    }
}
