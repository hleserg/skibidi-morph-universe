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
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class GManEnergyOrbRenderer extends EntityRenderer<GManEnergyOrbEntity> {
    public GManEnergyOrbRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(GManEnergyOrbEntity entity, float yaw, float partialTick, PoseStack ps,
                       MultiBufferSource buf, int packedLight) {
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
