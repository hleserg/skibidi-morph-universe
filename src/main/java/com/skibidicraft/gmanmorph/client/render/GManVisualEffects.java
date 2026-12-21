package com.skibidicraft.gmanmorph.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class GManVisualEffects {
    private static final List<ActiveEffect> EFFECTS = new CopyOnWriteArrayList<>();

    private static final class ActiveEffect {
        final EffectKind kind;
        final double x, y, z;
        final double tx, ty, tz;
        final float yaw;
        final float maxRadius;
        final float r, g, b;
        final int duration;
        int age = 0;

        ActiveEffect(S2CSpawnEffectPacket pkt) {
            this.kind = pkt.kind;
            this.x = pkt.x;
            this.y = pkt.y;
            this.z = pkt.z;
            this.tx = pkt.tx;
            this.ty = pkt.ty;
            this.tz = pkt.tz;
            this.yaw = pkt.yaw;
            this.maxRadius = pkt.maxRadius;
            this.r = ((pkt.rgb >> 16) & 0xFF) / 255f;
            this.g = ((pkt.rgb >> 8) & 0xFF) / 255f;
            this.b = (pkt.rgb & 0xFF) / 255f;
            this.duration = Math.max(1, pkt.durationTicks);
        }
    }

    private GManVisualEffects() {}

    public static void add(S2CSpawnEffectPacket pkt) {
        if (EFFECTS.size() > 72) {
            EFFECTS.remove(0);
        }
        EFFECTS.add(new ActiveEffect(pkt));
    }

    public static void tick() {
        for (ActiveEffect ef : EFFECTS) {
            ef.age++;
        }
        EFFECTS.removeIf(ef -> ef.age >= ef.duration);
    }

    public static void clear() {
        EFFECTS.clear();
    }

    public static boolean hasEffects() {
        return !EFFECTS.isEmpty();
    }

    public static void render(PoseStack ps, MultiBufferSource.BufferSource buf, float partialTick, Vec3 camPos) {
        if (EFFECTS.isEmpty()) return;

        RenderType solidBeam = RenderType.beaconBeam(GManBeamAndShieldRenderer.BEAM_TEX, false);
        RenderType haloBeam = RenderType.beaconBeam(GManBeamAndShieldRenderer.BEAM_TEX, true);
        VertexConsumer vcHalo = buf.getBuffer(haloBeam);
        VertexConsumer vcCore = buf.getBuffer(solidBeam);

        for (ActiveEffect ef : EFFECTS) {
            float t = Mth.clamp((ef.age + partialTick) / ef.duration, 0.0f, 1.0f);
            float alpha = (1.0f - t) * (1.0f - t * 0.35f);
            double rx = ef.x - camPos.x;
            double ry = ef.y - camPos.y;
            double rz = ef.z - camPos.z;

            ps.pushPose();
            ps.translate(rx, ry, rz);
            Matrix4f mat = ps.last().pose();
            Matrix3f norm = ps.last().normal();

            switch (ef.kind) {
                case SHOCKWAVE_RING -> {
                    float rad = Mth.lerp((float) Math.sqrt(t), 0.5f, ef.maxRadius);
                    float wallH = Math.max(0.55f, ef.maxRadius * 0.16f) * (1.0f - t * 0.5f);
                    drawHorizontalRing(vcHalo, mat, norm, rad, 24, wallH, ef.r, ef.g, ef.b, alpha * 0.78f);
                    drawHorizontalRing(vcCore, mat, norm, rad * 0.96f, 24, wallH * 0.35f, 1.0f, 0.97f, 0.80f, alpha);
                    drawFlatRing(vcHalo, mat, norm, Math.max(0.2f, rad - 0.8f), rad + 0.4f, 24, 0.08f, ef.r, ef.g, ef.b, alpha * 0.65f);
                }
                case WARP_RING -> {
                    float rad = Mth.lerp(t, ef.maxRadius * 0.75f, ef.maxRadius * 1.35f);
                    float yawRad = -ef.yaw * Mth.DEG_TO_RAD;
                    float fx = Mth.sin(yawRad);
                    float fz = Mth.cos(yawRad);
                    float rgtX = -fz;
                    float rgtZ = fx;
                    drawVerticalRing(vcHalo, mat, norm, rad, 20, 0.45f, rgtX, rgtZ, ef.r, ef.g, ef.b, alpha * 0.82f);
                    drawVerticalRing(vcCore, mat, norm, rad * 0.94f, 20, 0.18f, rgtX, rgtZ, 1.0f, 0.97f, 0.85f, alpha);
                }
                case SUMMON_PILLAR -> {
                    float pulse = 1.0f - t * 0.75f;
                    float rad = ef.maxRadius * pulse;
                    float height = 28.0f;
                    drawPillar(vcHalo, mat, norm, rad, height, 14, ef.r, ef.g, ef.b, alpha * 0.65f);
                    drawPillar(vcCore, mat, norm, rad * 0.45f, height, 12, 1.0f, 0.96f, 0.75f, alpha * 0.95f);
                    drawFlatRing(vcHalo, mat, norm, 0.2f, ef.maxRadius * (1.0f + t * 1.4f), 20, 0.12f, ef.r, ef.g, ef.b, alpha * 0.7f);
                }
                case TV_CONE -> {
                    float yawRad = -ef.yaw * Mth.DEG_TO_RAD;
                    float fx = Mth.sin(yawRad);
                    float fz = Mth.cos(yawRad);
                    float rgtX = -fz;
                    float rgtZ = fx;
                    float len = Math.max(6.0f, ef.maxRadius);
                    float farHalf = len * 0.48f;
                    float nearHalf = 0.6f;
                    // Horizontal & vertical translucent light cone sheets
                    doubleSidedQuad(vcHalo, mat, norm,
                            -rgtX * nearHalf, 0f, -rgtZ * nearHalf,
                            rgtX * nearHalf, 0f, rgtZ * nearHalf,
                            fx * len + rgtX * farHalf, 0f, fz * len + rgtZ * farHalf,
                            fx * len - rgtX * farHalf, 0f, fz * len - rgtZ * farHalf,
                            ef.r, ef.g, ef.b, alpha * 0.55f);
                    doubleSidedQuad(vcHalo, mat, norm,
                            0f, -nearHalf, 0f,
                            0f, nearHalf, 0f,
                            fx * len, farHalf * 0.75f, fz * len,
                            fx * len, -farHalf * 0.75f, fz * len,
                            ef.r, ef.g, ef.b, alpha * 0.50f);
                    // Bright screen flash quad at emitter
                    doubleSidedQuad(vcCore, mat, norm,
                            fx * 0.8f - rgtX * 1.2f, -0.8f, fz * 0.8f - rgtZ * 1.2f,
                            fx * 0.8f + rgtX * 1.2f, -0.8f, fz * 0.8f + rgtZ * 1.2f,
                            fx * 0.8f + rgtX * 1.2f, 0.8f, fz * 0.8f + rgtZ * 1.2f,
                            fx * 0.8f - rgtX * 1.2f, 0.8f, fz * 0.8f - rgtZ * 1.2f,
                            ef.r, ef.g, ef.b, alpha * 0.9f);
                }
                case SLASH_ARC -> {
                    float rad = Mth.lerp(t, ef.maxRadius * 0.45f, ef.maxRadius * 1.15f);
                    float yawRad = -ef.yaw * Mth.DEG_TO_RAD;
                    int segs = 14;
                    float arcSpan = (float) (Math.PI * 0.85);
                    float startAng = yawRad - arcSpan * 0.5f;
                    float innerR = Math.max(0.3f, rad - 1.15f);
                    float coreInner = Math.max(0.25f, rad - 0.45f);
                    for (int i = 0; i < segs; i++) {
                        float a0 = startAng + arcSpan * i / segs;
                        float a1 = startAng + arcSpan * (i + 1) / segs;
                        float s0 = Mth.sin(a0), c0 = Mth.cos(a0);
                        float s1 = Mth.sin(a1), c1 = Mth.cos(a1);
                        doubleSidedQuad(vcHalo, mat, norm,
                                s0 * innerR, 0f, c0 * innerR,
                                s1 * innerR, 0f, c1 * innerR,
                                s1 * rad, 0.15f, c1 * rad,
                                s0 * rad, 0.15f, c0 * rad,
                                ef.r, ef.g, ef.b, alpha * 0.85f);
                        doubleSidedQuad(vcCore, mat, norm,
                                s0 * coreInner, 0.05f, c0 * coreInner,
                                s1 * coreInner, 0.05f, c1 * coreInner,
                                s1 * rad, 0.18f, c1 * rad,
                                s0 * rad, 0.18f, c0 * rad,
                                1.0f, 0.96f, 0.92f, alpha);
                    }
                }
                case BEAM_WHIP -> {
                    Vec3 diff = new Vec3(ef.tx - ef.x, ef.ty - ef.y, ef.tz - ef.z);
                    double len = diff.length();
                    if (len > 0.2) {
                        Vec3 dir = diff.scale(1.0 / len);
                        Vec3 ref = Math.abs(dir.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
                        Vec3 u = dir.cross(ref).normalize();
                        Vec3 v = dir.cross(u).normalize();
                        int steps = 16;
                        Vec3 prev = Vec3.ZERO;
                        float amp = Math.min(2.0f, (float) len * 0.09f) * (1.0f - t * 0.4f);
                        float phase = t * 14.0f;
                        for (int i = 1; i <= steps; i++) {
                            double frac = (double) i / steps;
                            double env = Math.sin(frac * Math.PI);
                            double wave = Math.sin(frac * Math.PI * 3.0 - phase) * amp * env;
                            double wave2 = Math.cos(frac * Math.PI * 2.0 - phase) * amp * 0.45 * env;
                            Vec3 cur = diff.scale(frac).add(u.scale(wave)).add(v.scale(wave2));
                            Vec3 hwHalo = u.scale(0.32f);
                            Vec3 hwCore = u.scale(0.13f);
                            doubleSidedQuad(vcHalo, mat, norm,
                                    (float) (prev.x - hwHalo.x), (float) (prev.y - hwHalo.y), (float) (prev.z - hwHalo.z),
                                    (float) (prev.x + hwHalo.x), (float) (prev.y + hwHalo.y), (float) (prev.z + hwHalo.z),
                                    (float) (cur.x + hwHalo.x), (float) (cur.y + hwHalo.y), (float) (cur.z + hwHalo.z),
                                    (float) (cur.x - hwHalo.x), (float) (cur.y - hwHalo.y), (float) (cur.z - hwHalo.z),
                                    ef.r, ef.g, ef.b, alpha * 0.85f);
                            doubleSidedQuad(vcCore, mat, norm,
                                    (float) (prev.x - hwCore.x), (float) (prev.y - hwCore.y), (float) (prev.z - hwCore.z),
                                    (float) (prev.x + hwCore.x), (float) (prev.y + hwCore.y), (float) (prev.z + hwCore.z),
                                    (float) (cur.x + hwCore.x), (float) (cur.y + hwCore.y), (float) (cur.z + hwCore.z),
                                    (float) (cur.x - hwCore.x), (float) (cur.y - hwCore.y), (float) (cur.z - hwCore.z),
                                    1.0f, 0.94f, 0.94f, alpha);
                            prev = cur;
                        }
                    }
                }
                case ORBITAL_BEAM -> {
                    float pulse = 1.0f - t * 0.55f;
                    float rad = Math.max(1.2f, ef.maxRadius * 0.35f) * pulse;
                    float height = 72.0f;
                    drawPillar(vcHalo, mat, norm, rad * 1.45f, height, 18, ef.r, ef.g, ef.b, alpha * 0.68f);
                    drawPillar(vcCore, mat, norm, rad * 0.65f, height, 14, 1.0f, 0.95f, 0.82f, alpha);
                    float ringR = Mth.lerp((float) Math.sqrt(t), 1.0f, ef.maxRadius * 1.4f);
                    drawHorizontalRing(vcHalo, mat, norm, ringR, 24, 2.2f * (1.0f - t * 0.5f), ef.r, ef.g, ef.b, alpha * 0.8f);
                    drawFlatRing(vcHalo, mat, norm, 0.2f, ringR, 24, 0.15f, ef.r, ef.g, ef.b, alpha * 0.65f);
                }
                case TV_DRONE -> {
                    // Crisp hovering 3D mini-TV drone with dark chassis, glowing screen, twin antennas, and hover ring!
                    float bob = Mth.sin(t * Mth.TWO_PI) * 0.16f;
                    float rot = -(ef.yaw + t * 48.0f) * Mth.DEG_TO_RAD;
                    ps.pushPose();
                    ps.translate(0f, bob, 0f);
                    ps.mulPose(com.mojang.math.Axis.YP.rotation(rot));
                    Matrix4f dm = ps.last().pose();
                    Matrix3f dn = ps.last().normal();
                    float s = Math.max(0.75f, ef.maxRadius);
                    float hw = 0.62f * s, hh = 0.42f * s, hd = 0.32f * s;
                    float da = Math.min(1.0f, (1.0f - t * 0.25f));
                    // Dark armored chassis
                    drawBoxSolid(vcCore, dm, dn, -hw, -hh, -hd, hw, hh, hd, 0.12f, 0.14f, 0.20f, da);
                    // Metallic bezel frame strips
                    drawBoxSolid(vcCore, dm, dn, -hw - 0.04f, hh - 0.06f, hd - 0.02f, hw + 0.04f, hh + 0.05f, hd + 0.08f, 0.28f, 0.31f, 0.38f, da);
                    drawBoxSolid(vcCore, dm, dn, -hw - 0.04f, -hh - 0.05f, hd - 0.02f, hw + 0.04f, -hh + 0.06f, hd + 0.08f, 0.28f, 0.31f, 0.38f, da);
                    // Glowing front TV screen face!
                    doubleSidedQuad(vcHalo, dm, dn,
                            -hw + 0.08f, -hh + 0.08f, hd + 0.06f,
                            hw - 0.08f, -hh + 0.08f, hd + 0.06f,
                            hw - 0.08f, hh - 0.08f, hd + 0.06f,
                            -hw + 0.08f, hh - 0.08f, hd + 0.06f,
                            ef.r, ef.g, ef.b, 0.96f * da);
                    // Twin top antennas
                    drawBoxSolid(vcHalo, dm, dn, -0.35f * s, hh, -0.04f, -0.28f * s, hh + 0.48f * s, 0.04f, 0.72f, 0.78f, 0.92f, da);
                    drawBoxSolid(vcHalo, dm, dn, 0.28f * s, hh, -0.04f, 0.35f * s, hh + 0.48f * s, 0.04f, 0.72f, 0.78f, 0.92f, da);
                    // Glowing antenna tips
                    drawBoxSolid(vcCore, dm, dn, -0.39f * s, hh + 0.46f * s, -0.07f, -0.24f * s, hh + 0.58f * s, 0.07f, ef.r, ef.g, ef.b, da);
                    drawBoxSolid(vcCore, dm, dn, 0.24f * s, hh + 0.46f * s, -0.07f, 0.39f * s, hh + 0.58f * s, 0.07f, ef.r, ef.g, ef.b, da);
                    // Underside thruster hover ring
                    drawFlatRing(vcHalo, dm, dn, 0.22f * s, 0.58f * s, 14, -hh - 0.14f, ef.r, ef.g, ef.b, 0.78f * da);
                    ps.popPose();
                }
                case HOLO_BEACON -> {
                    // Twin counter-rotating holographic rings + vertical scan bars around G-Man Decoy / Dummy!
                    float rad = Math.max(0.9f, ef.maxRadius);
                    float a = (1.0f - t * 0.45f) * 0.85f;
                    ps.pushPose();
                    ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(ef.yaw + t * 90.0f));
                    Matrix4f hm = ps.last().pose();
                    Matrix3f hn = ps.last().normal();
                    drawFlatRing(vcHalo, hm, hn, rad * 0.78f, rad, 18, 0.35f, ef.r, ef.g, ef.b, a);
                    drawHorizontalRing(vcHalo, hm, hn, rad, 18, 0.18f, ef.r, ef.g, ef.b, a * 0.85f);
                    // 4 subtle vertical holographic scan bars
                    for (int k = 0; k < 4; k++) {
                        float ang = k * Mth.HALF_PI;
                        float bx = Mth.cos(ang) * (rad * 0.92f);
                        float bz = Mth.sin(ang) * (rad * 0.92f);
                        drawBoxSolid(vcHalo, hm, hn, bx - 0.04f, 0.25f, bz - 0.04f, bx + 0.04f, 1.95f, bz + 0.04f, ef.r, ef.g, ef.b, a * 0.55f);
                    }
                    ps.popPose();

                    ps.pushPose();
                    ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-ef.yaw - t * 120.0f));
                    Matrix4f hm2 = ps.last().pose();
                    Matrix3f hn2 = ps.last().normal();
                    drawFlatRing(vcHalo, hm2, hn2, rad * 0.65f, rad * 0.84f, 18, 1.72f + Mth.sin(t * Mth.TWO_PI) * 0.12f, ef.r, ef.g, ef.b, a);
                    ps.popPose();
                }
                case NUKE_MISSILE -> {
                    // Interpolate along travel vector (accelerating during ascent, steady streaking on reentry)
                    float u = (ef.ty > ef.y) ? (t * t) : t;
                    double px = Mth.lerp(u, ef.x, ef.tx);
                    double py = Mth.lerp(u, ef.y, ef.ty);
                    double pz = Mth.lerp(u, ef.z, ef.tz);
                    double ddx = ef.tx - ef.x;
                    double ddy = ef.ty - ef.y;
                    double ddz = ef.tz - ef.z;
                    double len = Math.sqrt(ddx * ddx + ddy * ddy + ddz * ddz);
                    if (len < 0.01) { ddx = 0; ddy = 1; ddz = 0; len = 1; }
                    float ux = (float) (ddx / len);
                    float uy = (float) (ddy / len);
                    float uz = (float) (ddz / len);
                    float horiz = (float) Math.sqrt(ux * ux + uz * uz);
                    float yawRad = (horiz > 0.001f) ? (float) Math.atan2(ux, uz) : 0.0f;
                    float pitchRad = (float) Math.atan2(horiz, uy);

                    ps.pushPose();
                    ps.translate(px - ef.x, py - ef.y, pz - ef.z);
                    ps.mulPose(com.mojang.math.Axis.YP.rotation(yawRad));
                    ps.mulPose(com.mojang.math.Axis.XP.rotation(pitchRad));
                    Matrix4f rm = ps.last().pose();
                    Matrix3f rn = ps.last().normal();
                    float s = Math.max(1.2f, ef.maxRadius);

                    // Olive-white armored Soviet ICBM body
                    drawBoxSolid(vcCore, rm, rn, -0.45f * s, -2.6f * s, -0.45f * s, 0.45f * s, 0.9f * s, 0.45f * s, 0.84f, 0.86f, 0.80f, 1.0f);
                    // Crimson Soviet stripe band
                    drawBoxSolid(vcCore, rm, rn, -0.48f * s, -0.3f * s, -0.48f * s, 0.48f * s, 0.45f * s, 0.48f * s, 0.82f, 0.14f, 0.14f, 1.0f);
                    // Upper olive shroud & golden warhead ring
                    drawBoxSolid(vcCore, rm, rn, -0.36f * s, 0.9f * s, -0.36f * s, 0.36f * s, 1.7f * s, 0.36f * s, 0.35f, 0.40f, 0.30f, 1.0f);
                    drawBoxSolid(vcCore, rm, rn, -0.28f * s, 1.7f * s, -0.28f * s, 0.28f * s, 2.2f * s, 0.28f * s, 0.98f, 0.82f, 0.22f, 1.0f);
                    drawBoxSolid(vcCore, rm, rn, -0.14f * s, 2.2f * s, -0.14f * s, 0.14f * s, 2.8f * s, 0.14f * s, ef.r, ef.g, ef.b, 1.0f);
                    // 4 dark tail fins
                    drawBoxSolid(vcCore, rm, rn, -1.05f * s, -2.75f * s, -0.09f * s, -0.42f * s, -1.5f * s, 0.09f * s, 0.20f, 0.22f, 0.20f, 1.0f);
                    drawBoxSolid(vcCore, rm, rn, 0.42f * s, -2.75f * s, -0.09f * s, 1.05f * s, -1.5f * s, 0.09f * s, 0.20f, 0.22f, 0.20f, 1.0f);
                    drawBoxSolid(vcCore, rm, rn, -0.09f * s, -2.75f * s, -1.05f * s, 0.09f * s, -1.5f * s, -0.42f * s, 0.20f, 0.22f, 0.20f, 1.0f);
                    drawBoxSolid(vcCore, rm, rn, -0.09f * s, -2.75f * s, 0.42f * s, 0.09f * s, -1.5f * s, 1.05f * s, 0.20f, 0.22f, 0.20f, 1.0f);

                    // Blazing exhaust plume + pulsing glow ring behind nozzle
                    float flicker = 0.85f + 0.35f * Mth.sin((ef.age + partialTick) * 2.4f);
                    float plumeLen = (3.4f + 2.4f * flicker) * s;
                    drawBoxSolid(vcCore, rm, rn, -0.26f * s, -2.6f * s - plumeLen * 0.65f, -0.26f * s, 0.26f * s, -2.6f * s, 0.26f * s, 1.0f, 0.96f, 0.72f, 0.98f);
                    drawBoxSolid(vcHalo, rm, rn, -0.58f * s * flicker, -2.6f * s - plumeLen, -0.58f * s * flicker, 0.58f * s * flicker, -2.6f * s, 0.58f * s * flicker, ef.r, ef.g, ef.b, 0.75f);
                    drawFlatRing(vcHalo, rm, rn, 0.3f * s, 1.45f * s * flicker, 14, -2.85f * s, ef.r, ef.g, ef.b, 0.68f);
                    ps.popPose();
                }
                case NUKE_MUSHROOM -> {
                    float fade = t < 0.80f ? 1.0f : Mth.clamp((1.0f - t) / 0.20f, 0.0f, 1.0f);
                    float maxR = Math.max(28.0f, ef.maxRadius);
                    float maxH = maxR * 1.72f;

                    // 1) Giant incandescent fireball dome (t = 0..0.24)
                    if (t < 0.26f) {
                        float fbT = Mth.clamp(t / 0.20f, 0.0f, 1.0f);
                        float fbR = maxR * Mth.lerp((float) Math.sqrt(fbT), 0.12f, 0.72f);
                        float fbA = (1.0f - Mth.clamp((t - 0.12f) / 0.14f, 0.0f, 1.0f)) * 0.96f;
                        for (int k = 0; k < 7; k++) {
                            float frac = (k + 0.5f) / 7.0f;
                            float bandY = fbR * frac * 1.08f;
                            float bandR = fbR * (float) Math.sqrt(Math.max(0.10f, 1.0f - frac * frac * 0.82f));
                            drawHorizontalRing(vcCore, mat, norm, bandR * 0.86f, 24, fbR * 0.28f, 1.0f, 0.97f, 0.80f, fbA);
                            drawHorizontalRing(vcHalo, mat, norm, bandR, 24, fbR * 0.34f, ef.r, ef.g, ef.b, fbA * 0.76f);
                            ps.pushPose();
                            ps.translate(0.0, bandY, 0.0);
                            drawFlatRing(vcHalo, ps.last().pose(), ps.last().normal(), Math.max(0.2f, bandR * 0.15f), bandR * 1.04f, 22, 0.0f, ef.r, ef.g, ef.b, fbA * 0.45f);
                            ps.popPose();
                        }
                    }

                    // 2) Towering roiling stem & ground debris suction skirt (t >= 0.04)
                    float stemProg = Mth.clamp((t - 0.04f) / 0.40f, 0.0f, 1.0f);
                    float stemEase = 1.0f - (1.0f - stemProg) * (1.0f - stemProg);
                    float stemH = maxH * stemEase;
                    if (stemH > 1.2f) {
                        float stemR = maxR * Mth.lerp(stemEase, 0.16f, 0.24f);
                        drawPillar(vcHalo, mat, norm, stemR * 1.45f, stemH, 20, ef.r * 0.88f, ef.g * 0.65f, ef.b * 0.42f, fade * 0.68f);
                        drawPillar(vcCore, mat, norm, stemR * 0.75f, stemH * 0.96f, 16, 1.0f, 0.90f, 0.56f, fade * 0.88f);
                        // Wide ground debris suction skirt
                        drawPillar(vcHalo, mat, norm, stemR * 2.85f, Math.min(stemH, maxR * 0.28f), 22, 0.66f, 0.42f, 0.26f, fade * 0.56f);
                    }

                    // 3) Massive 7-tier toroidal mushroom cap dome (up to ~170 blocks wide on Tsar Bomba!)
                    if (t >= 0.10f) {
                        float capProg = Mth.clamp((t - 0.10f) / 0.36f, 0.0f, 1.0f);
                        float capEase = 1.0f - (1.0f - capProg) * (1.0f - capProg);
                        float capR = maxR * Mth.lerp(capEase, 0.24f, 0.92f);
                        float capBaseY = Math.max(maxR * 0.34f, stemH * 0.80f);
                        float capThick = maxR * Mth.lerp(capEase, 0.20f, 0.54f);

                        float[] yFrac = {0.0f, 0.15f, 0.32f, 0.50f, 0.68f, 0.84f, 0.96f};
                        float[] rMult = {0.66f, 0.90f, 1.02f, 0.98f, 0.84f, 0.62f, 0.36f};
                        float[] hMult = {0.22f, 0.26f, 0.28f, 0.26f, 0.24f, 0.20f, 0.14f};
                        for (int i = 0; i < 7; i++) {
                            float ty = capBaseY + capThick * yFrac[i];
                            float rad = capR * rMult[i];
                            float bh = Math.max(1.8f, capThick * hMult[i]);
                            float dark = 1.0f - i * 0.09f;
                            ps.pushPose();
                            ps.translate(0.0, ty, 0.0);
                            Matrix4f cm = ps.last().pose();
                            Matrix3f cn = ps.last().normal();
                            drawHorizontalRing(vcHalo, cm, cn, rad, 26, bh,
                                    ef.r * dark, ef.g * dark, ef.b * dark, fade * (i == 0 ? 0.78f : 0.88f));
                            if (i <= 3) {
                                drawHorizontalRing(vcCore, cm, cn, rad * 0.80f, 22, bh * 0.58f,
                                        1.0f, 0.92f, 0.60f, fade * (0.72f - i * 0.08f));
                            }
                            drawFlatRing(vcHalo, cm, cn, rad * 0.20f, rad * 1.03f, 26, bh,
                                    ef.r * dark * 0.94f, ef.g * dark * 0.84f, ef.b * dark * 0.74f, fade * 0.70f);
                            ps.popPose();
                        }
                    }

                    // 4) Double Wilson condensation vapor halos (lower & upper collar rings!)
                    if (t >= 0.16f && t <= 0.88f) {
                        float wT = (t - 0.16f) / 0.72f;
                        float wA = (1.0f - wT * wT) * 0.72f * fade;
                        float wR1 = maxR * Mth.lerp(wT, 0.36f, 1.12f);
                        float wR2 = maxR * Mth.lerp(wT, 0.44f, 1.24f);
                        ps.pushPose();
                        ps.translate(0.0, stemH * 0.48f, 0.0);
                        drawFlatRing(vcHalo, ps.last().pose(), ps.last().normal(), wR1 * 0.78f, wR1, 26, 0.0f, 0.95f, 0.96f, 1.0f, wA);
                        drawHorizontalRing(vcHalo, ps.last().pose(), ps.last().normal(), wR1, 26, 1.9f, 0.92f, 0.96f, 1.0f, wA * 0.75f);
                        ps.popPose();

                        ps.pushPose();
                        ps.translate(0.0, stemH * 0.78f, 0.0);
                        drawFlatRing(vcHalo, ps.last().pose(), ps.last().normal(), wR2 * 0.82f, wR2, 26, 0.0f, 1.0f, 0.96f, 0.90f, wA * 0.85f);
                        drawHorizontalRing(vcHalo, ps.last().pose(), ps.last().normal(), wR2, 26, 1.6f, 1.0f, 0.95f, 0.88f, wA * 0.65f);
                        ps.popPose();
                    }

                    // 5) Double supersonic ground shockwave Mach stem walls racing outward!
                    if (t < 0.60f) {
                        float sT = t / 0.60f;
                        float sR = Mth.lerp((float) Math.sqrt(sT), 2.0f, maxR * 1.90f);
                        float sA = (1.0f - sT) * 0.88f;
                        drawHorizontalRing(vcHalo, mat, norm, sR, 30, 5.4f * (1.0f - sT * 0.45f), 1.0f, 0.94f, 0.82f, sA);
                        drawFlatRing(vcHalo, mat, norm, Math.max(0.5f, sR - 4.8f), sR + 1.2f, 30, 0.25f, ef.r, ef.g, ef.b, sA * 0.72f);

                        if (sT > 0.10f) {
                            float sT2 = (sT - 0.10f) / 0.90f;
                            float sR2 = Mth.lerp((float) Math.sqrt(sT2), 1.5f, maxR * 1.48f);
                            float sA2 = (1.0f - sT2) * 0.76f;
                            drawHorizontalRing(vcHalo, mat, norm, sR2, 28, 3.8f * (1.0f - sT2 * 0.4f), ef.r, ef.g * 0.75f, ef.b * 0.45f, sA2);
                        }
                    }
                }
            }

            ps.popPose();
        }

        buf.endBatch(solidBeam);
        buf.endBatch(haloBeam);
    }

    private static void drawHorizontalRing(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                           float rad, int segs, float height,
                                           float r, float g, float b, float a) {
        for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * 2.0 * i) / segs;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
            float x0 = (float) Math.cos(a0) * rad;
            float z0 = (float) Math.sin(a0) * rad;
            float x1 = (float) Math.cos(a1) * rad;
            float z1 = (float) Math.sin(a1) * rad;
            doubleSidedQuad(vc, mat, norm,
                    x0, 0.05f, z0,
                    x1, 0.05f, z1,
                    x1, 0.05f + height, z1,
                    x0, 0.05f + height, z0,
                    r, g, b, a);
        }
    }

    private static void drawFlatRing(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                     float innerR, float outerR, int segs, float y,
                                     float r, float g, float b, float a) {
        for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * 2.0 * i) / segs;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            doubleSidedQuad(vc, mat, norm,
                    c0 * innerR, y, s0 * innerR,
                    c1 * innerR, y, s1 * innerR,
                    c1 * outerR, y, s1 * outerR,
                    c0 * outerR, y, s0 * outerR,
                    r, g, b, a);
        }
    }

    private static void drawVerticalRing(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                         float rad, int segs, float thick, float rx, float rz,
                                         float r, float g, float b, float a) {
        float inner = Math.max(0.2f, rad - thick);
        float outer = rad + thick;
        for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * 2.0 * i) / segs;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            doubleSidedQuad(vc, mat, norm,
                    rx * c0 * inner, s0 * inner, rz * c0 * inner,
                    rx * c1 * inner, s1 * inner, rz * c1 * inner,
                    rx * c1 * outer, s1 * outer, rz * c1 * outer,
                    rx * c0 * outer, s0 * outer, rz * c0 * outer,
                    r, g, b, a);
        }
    }

    private static void drawPillar(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                   float rad, float height, int segs,
                                   float r, float g, float b, float a) {
        for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * 2.0 * i) / segs;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
            float x0 = (float) Math.cos(a0) * rad;
            float z0 = (float) Math.sin(a0) * rad;
            float x1 = (float) Math.cos(a1) * rad;
            float z1 = (float) Math.sin(a1) * rad;
            doubleSidedQuad(vc, mat, norm,
                    x0, 0f, z0,
                    x1, 0f, z1,
                    x1, height, z1,
                    x0, height, z0,
                    r, g, b, a);
        }
    }

    private static void drawBoxSolid(VertexConsumer vc, Matrix4f m, Matrix3f n,
                                     float x0, float y0, float z0, float x1, float y1, float z1,
                                     float r, float g, float b, float a) {
        doubleSidedQuad(vc, m, n, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, r, g, b, a);
        doubleSidedQuad(vc, m, n, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, r * 0.85f, g * 0.85f, b * 0.85f, a);
        doubleSidedQuad(vc, m, n, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, Math.min(1f, r * 1.15f), Math.min(1f, g * 1.15f), Math.min(1f, b * 1.15f), a);
        doubleSidedQuad(vc, m, n, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, r * 0.7f, g * 0.7f, b * 0.7f, a);
        doubleSidedQuad(vc, m, n, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, r * 0.9f, g * 0.9f, b * 0.9f, a);
        doubleSidedQuad(vc, m, n, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, r * 0.82f, g * 0.82f, b * 0.82f, a);
    }

    private static void doubleSidedQuad(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                        float x0, float y0, float z0,
                                        float x1, float y1, float z1,
                                        float x2, float y2, float z2,
                                        float x3, float y3, float z3,
                                        float r, float g, float b, float a) {
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x3, y3, z3).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();

        vc.vertex(mat, x3, y3, z3).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
    }
}
