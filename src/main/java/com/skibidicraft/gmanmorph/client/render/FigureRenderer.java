package com.skibidicraft.gmanmorph.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.item.Figures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

/** Miniatures use the actual installed mob renderers. Preview mobs never enter the world. */
public final class FigureRenderer {
    private static final Map<EntityType<?>, Optional<Preview>> MODELS = new IdentityHashMap<>();
    private static ClientLevel world;
    private static boolean drawing;

    private FigureRenderer() {}

    public static void clear() {
        MODELS.clear();
        world = null;
    }

    public static boolean draw(ItemStack stack, ItemDisplayContext context, boolean left,
                               PoseStack parent, MultiBufferSource buffers, int light) {
        ClientLevel level = Minecraft.getInstance().level;
        // A mob renderer may draw another item (including a figurine) as equipment.
        if (drawing || level == null) return false;
        if (level != world) {
            clear();
            world = level;
        }
        EntityType<?> type = Figures.typeOf(stack);
        if (type == null) return false;
        drawing = true;
        try {
            Preview preview = MODELS.computeIfAbsent(type, FigureRenderer::measure).orElse(null);
            if (preview == null) return false;

            // Isolate the caller's transforms even if a third-party renderer fails partway through.
            PoseStack pose = new PoseStack();
            pose.last().pose().set(parent.last().pose());
            pose.last().normal().set(parent.last().normal());
            float size = switch (context) {
                case GUI -> .96f;
                case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND -> {
                    pose.translate(left ? .10 : -.10, .18, -.35);
                    yield .50f;
                }
                case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> {
                    pose.mulPose(Axis.XP.rotationDegrees(75));
                    pose.translate(0, .20, 0);
                    yield .48f;
                }
                case GROUND -> .48f;
                default -> .84f;
            };
            Bounds b = preview.bounds;
            float scale = size / b.span();
            pose.scale(scale, scale, scale);
            pose.translate(-(b.x0 + b.x1) * .5, -(b.y0 + b.y1) * .5, -(b.z0 + b.z1) * .5);
            rotate(pose);
            preview.renderer.render(preview.mob, 0, 0, pose, buffers,
                    context == ItemDisplayContext.GUI ? LightTexture.FULL_BRIGHT : light);
            return true;
        } catch (RuntimeException | LinkageError failure) {
            MODELS.put(type, Optional.empty());
            GManMorphMod.LOGGER.warn("Could not display figure for {}", stack.getItem(), failure);
            return false;
        } finally {
            drawing = false;
        }
    }

    private static void rotate(PoseStack pose) {
        pose.mulPose(Axis.XP.rotationDegrees(12));
        pose.mulPose(Axis.YP.rotationDegrees(-24));
    }

    private record Preview(Mob mob, EntityRenderer<? super Mob> renderer, Bounds bounds) {}

    private static Optional<Preview> measure(EntityType<?> type) {
        if (!(type.create(world) instanceof Mob mob)) return Optional.empty();
        mob.setSilent(true);
        mob.yBodyRot = mob.yBodyRotO = mob.yHeadRot = mob.yHeadRotO = mob.yRotO = 0;
        mob.setYRot(0);
        mob.tickCount = 1;
        EntityRenderer<? super Mob> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(mob);
        if (renderer == null) return Optional.empty();

        // Wings, weapons and giant vehicles can extend many blocks beyond their hitboxes.
        // Measure the projected geometry once per type instead of guessing from collision size.
        Bounds bounds = new Bounds();
        PoseStack pose = new PoseStack();
        rotate(pose);
        renderer.render(mob, 0, 0, pose, ignored -> bounds, LightTexture.FULL_BRIGHT);
        float span = bounds.span();
        if (!Float.isFinite(span) || span <= 0) return Optional.empty();
        return Optional.of(new Preview(mob, renderer, bounds));
    }

    private static final class Bounds implements VertexConsumer {
        double x0 = Double.POSITIVE_INFINITY, y0 = x0, z0 = x0;
        double x1 = Double.NEGATIVE_INFINITY, y1 = x1, z1 = x1;

        float span() {
            return (float) Math.max(x1 - x0, y1 - y0);
        }

        @Override public VertexConsumer vertex(double x, double y, double z) {
            x0 = Math.min(x0, x); x1 = Math.max(x1, x);
            y0 = Math.min(y0, y); y1 = Math.max(y1, y);
            z0 = Math.min(z0, z); z1 = Math.max(z1, z);
            return this;
        }

        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer uv(float u, float v) { return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public void endVertex() {}
        @Override public void defaultColor(int r, int g, int b, int a) {}
        @Override public void unsetDefaultColor() {}
    }
}
