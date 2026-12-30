package com.skibidicraft.gmanmorph.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.skibidicraft.gmanmorph.entity.GManEnergyOrbEntity;
import com.skibidicraft.gmanmorph.morph.OrbType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class GManEnergyOrbRenderer extends EntityRenderer<GManEnergyOrbEntity> {
    public GManEnergyOrbRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(GManEnergyOrbEntity entity, float yaw, float partialTick, PoseStack ps,
                       MultiBufferSource buf, int packedLight) {
        if (entity.isBastionRound()) {
            renderRocket(entity, partialTick, ps, buf);
            super.render(entity, yaw, partialTick, ps, buf, packedLight);
            return;
        }
        OrbType type = entity.getOrbType();
        float age = entity.tickCount + partialTick;
        float pulse = 0.90f + 0.14f * Mth.sin(age * 0.65f);
        float size = 1.65f * entity.getOrbScale() * pulse;

        float r = ((type.rgb >> 16) & 0xFF) / 255f;
        float g = ((type.rgb >> 8) & 0xFF) / 255f;
        float b = (type.rgb & 0xFF) / 255f;

        float cr = ((type.coreRgb >> 16) & 0xFF) / 255f;
        float cg = ((type.coreRgb >> 8) & 0xFF) / 255f;
        float cb = (type.coreRgb & 0xFF) / 255f;

        RenderType haloType = RenderType.beaconBeam(GManBeamAndShieldRenderer.ORB_TEX, true);
        RenderType coreType = RenderType.beaconBeam(GManBeamAndShieldRenderer.ORB_TEX, false);

        // 1. 3D spinning crossed glowing core planes + equatorial ring
        ps.pushPose();
        ps.translate(0.0, entity.getBbHeight() * 0.5, 0.0);
        ps.mulPose(Axis.YP.rotationDegrees(age * 16.0f));
        ps.mulPose(Axis.XP.rotationDegrees(age * 11.0f));
        VertexConsumer vcCore3d = buf.getBuffer(coreType);
        doubleSidedQuad(vcCore3d, ps.last().pose(), ps.last().normal(), size * 0.62f, cr, cg, cb, 1.0f, 0.0f);
        ps.mulPose(Axis.YP.rotationDegrees(90.0f));
        doubleSidedQuad(vcCore3d, ps.last().pose(), ps.last().normal(), size * 0.62f, cr, cg, cb, 1.0f, 0.0f);
        ps.mulPose(Axis.XP.rotationDegrees(90.0f));
        VertexConsumer vcHalo3d = buf.getBuffer(haloType);
        doubleSidedQuad(vcHalo3d, ps.last().pose(), ps.last().normal(), size * 1.15f, r, g, b, 0.72f, 0.0f);
        ps.popPose();

        // 2. Double-sided camera-facing billboard glow (rotates 180Y so front faces camera)
        ps.pushPose();
        ps.translate(0.0, entity.getBbHeight() * 0.5, 0.0);
        ps.mulPose(this.entityRenderDispatcher.cameraOrientation());
        ps.mulPose(Axis.YP.rotationDegrees(180.0F));

        Matrix4f mat = ps.last().pose();
        Matrix3f norm = ps.last().normal();
        VertexConsumer vcHalo = buf.getBuffer(haloType);
        doubleSidedQuad(vcHalo, mat, norm, size * 1.35f, r, g, b, 0.88f, 0.0f);

        VertexConsumer vcCore = buf.getBuffer(coreType);
        doubleSidedQuad(vcCore, mat, norm, size * 0.58f, cr, cg, cb, 1.0f, 0.02f);

        ps.popPose();
        super.render(entity, yaw, partialTick, ps, buf, packedLight);
    }

    private static void renderRocket(GManEnergyOrbEntity entity, float partialTick, PoseStack ps, MultiBufferSource buf) {
        Vec3 v = entity.getDeltaMovement();
        float age = entity.tickCount + partialTick;
        float scale = Mth.clamp(entity.getOrbScale() * .65f, .75f, 1.4f);
        ps.pushPose();
        ps.mulPose(Axis.YP.rotation((float) Math.atan2(v.x, v.z)));
        ps.mulPose(Axis.XP.rotation((float) -Math.atan2(v.y, v.horizontalDistance())));
        ps.mulPose(Axis.ZP.rotationDegrees(age * 11));
        ps.scale(scale, scale, scale);
        VertexConsumer body = buf.getBuffer(RenderType.beaconBeam(GManBeamAndShieldRenderer.ORB_TEX, false));
        // Axial sections of an octagonal shell, from its hot nose to the exhaust.
        section(ps, body, .55f, .99f, .23f, 0, 0xFF670E);
        section(ps, body, .39f, .55f, .23f, .23f, 0x2F3748);
        section(ps, body, .30f, .39f, .23f, .23f, 0xFFC430);
        section(ps, body, -.52f, .30f, .23f, .23f, 0xAABAC9);
        section(ps, body, -.68f, -.52f, .28f, .23f, 0x343B50);
        section(ps, body, -.75f, -.68f, .24f, .28f, 0xFF880E);
        section(ps, body, -.76f, -.75f, 0, .24f, 0xFFFFAD);
        for (int i = 0; i < 4; i++) {
            ps.mulPose(Axis.ZP.rotationDegrees(90));
            point(ps, body, -.02f, .21f, -.14f, 0x253148);
            point(ps, body, -.02f, .47f, -.65f, 0x67788F);
            point(ps, body,  .02f, .47f, -.65f, 0x67788F);
            point(ps, body,  .02f, .21f, -.14f, 0x253148);
        }
        float flame = -1.68f - .22f * Mth.sin(age * 2.8f);
        section(ps, body, flame, -.76f, 0, .19f, 0xFFF29F);
        VertexConsumer glow = buf.getBuffer(RenderType.beaconBeam(GManBeamAndShieldRenderer.ORB_TEX, true));
        doubleSidedQuad(glow, ps.last().pose(), ps.last().normal(), 1.2f, 1, .34f, .04f, .85f, -.8f);
        ps.popPose();
    }

    private static void section(PoseStack ps, VertexConsumer vc, float z0, float z1, float r0, float r1, int color) {
        for (int i = 0; i < 8; i++) {
            float a = i * Mth.PI / 4, b = (i + 1) * Mth.PI / 4;
            point(ps, vc, Mth.cos(a) * r0, Mth.sin(a) * r0, z0, color);
            point(ps, vc, Mth.cos(b) * r0, Mth.sin(b) * r0, z0, color);
            point(ps, vc, Mth.cos(b) * r1, Mth.sin(b) * r1, z1, color);
            point(ps, vc, Mth.cos(a) * r1, Mth.sin(a) * r1, z1, color);
        }
    }

    private static void point(PoseStack ps, VertexConsumer vc, float x, float y, float z, int rgb) {
        float shade = .8f + y * .6f;
        vc.vertex(ps.last().pose(), x, y, z)
                .color((rgb >> 16) / 255f * shade, (rgb >> 8 & 255) / 255f * shade, (rgb & 255) / 255f * shade, 1)
                .uv(.5f, .5f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(ps.last().normal(), 0, 1, 0).endVertex();
    }

    private static void doubleSidedQuad(VertexConsumer vc, Matrix4f mat, Matrix3f norm, float size,
                                        float r, float g, float b, float a, float z) {
        float h = size * 0.5f;
        vc.vertex(mat, -h, -h, z).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, h, -h, z).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, h, h, z).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, -h, h, z).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();

        vc.vertex(mat, -h, h, z).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, h, h, z).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, h, -h, z).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, -h, -h, z).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(GManEnergyOrbEntity entity) {
        return GManBeamAndShieldRenderer.ORB_TEX;
    }
}
