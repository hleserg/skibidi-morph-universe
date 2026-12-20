package com.skibidicraft.gmanmorph.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.skibidicraft.gmanmorph.entity.AstroEntity;
import com.skibidicraft.gmanmorph.entity.AstroKind;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class AstroEntityRenderer extends GeoEntityRenderer<AstroEntity> {
    private final AstroKind kind;

    public AstroEntityRenderer(EntityRendererProvider.Context ctx, AstroKind kind) {
        super(ctx, new AstroGeoModel(kind));
        this.kind = kind;
        this.shadowRadius = kind.shadowRadius;
        this.withScale(kind.renderScale);
        this.addRenderLayer(new AstroGlowLayer(this, kind.glowTexture));
    }

    @Override
    public RenderType getRenderType(AstroEntity animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }

    private static final class AstroGeoModel extends GeoModel<AstroEntity> {
        private final AstroKind kind;

        AstroGeoModel(AstroKind kind) {
            this.kind = kind;
        }

        @Override
        public ResourceLocation getModelResource(AstroEntity animatable) {
            return kind.geo;
        }

        @Override
        public ResourceLocation getTextureResource(AstroEntity animatable) {
            return kind.texture;
        }

        @Override
        public ResourceLocation getAnimationResource(AstroEntity animatable) {
            return kind.animation;
        }
    }

    private static final class AstroGlowLayer extends GeoRenderLayer<AstroEntity> {
        private final ResourceLocation glowTex;

        AstroGlowLayer(GeoRenderer<AstroEntity> renderer, ResourceLocation glowTex) {
            super(renderer);
            this.glowTex = glowTex;
        }

        @Override
        public void render(PoseStack poseStack, AstroEntity animatable, BakedGeoModel bakedModel,
                           RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                           float partialTick, int packedLight, int packedOverlay) {
            RenderType glowType = RenderType.eyes(glowTex);
            getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glowType,
                    bufferSource.getBuffer(glowType), partialTick, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, 1.0f, 1.0f, 1.0f, 1.0f);
        }
    }
}
