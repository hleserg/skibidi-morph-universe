package com.skibidicraft.gmanmorph.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** Player contact only. Never change a mob's damage hitbox, AI or collisions with other mobs. */
public final class GiantBodies {
    private GiantBodies() {}

    public static boolean isRideableTitan(Entity entity) {
        if (!(entity instanceof Mob)) return false;
        var id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return id != null && id.getNamespace().equals("dnz_skibiditoiletmod") && id.getPath().startsWith("titan_");
    }

    private static boolean large(Entity entity) {
        return entity.getBbWidth() >= 2.0f || entity.getBbHeight() >= 3.0f || isRideableTitan(entity);
    }

    private static boolean giant(Mob mob) {
        return large(mob) && mob.isAlive() && !mob.noPhysics;
    }

    public static boolean ignoreCrowdPush(Player player, Mob mob) {
        return !player.isPassenger() && (large(player) || giant(mob));
    }

    // The ships have relatively small combat hitboxes. Approximate the solid sections
    // of their models with tiers, leaving the space below the outer hull clear.
    private static final List<AABB> MOTHERSHIP = List.of(
            tier(6.6, 2.3, 4.1), tier(14.5, 4, 8.4),
            tier(8.5, 8.3, 11.1), tier(3.8, 11, 15.1));
    private static final List<AABB> BASTION = List.of(tier(4.1, 1.65, 4.1));
    private static final List<AABB> CARRIER = List.of(tier(5.5, 2, 5), tier(3.4, 5, 6.9));
    private static final List<AABB> OBLITERATOR = List.of(tier(5.7, 1, 7), tier(4, 7, 11.5));
    private static final List<AABB> DUCHESS = List.of(tier(2.1, 10, 15));

    // DNZ starts with a player-sized box and resizes it after spawning.
    // Keep a minimum body for the first frame and figures frozen before their first tick.
    private static final List<AABB> DNZ_TITAN = List.of(tier(2.2, 0, 16.5));

    private static AABB tier(double radius, double bottom, double top) {
        return new AABB(-radius, bottom, -radius, radius, top, radius);
    }

    private static List<AABB> hull(Mob mob) {
        if (!(mob instanceof AstroEntity astro)) return isRideableTitan(mob) ? DNZ_TITAN : List.of();
        return switch (astro.getKind()) {
            case MOTHERSHIP -> MOTHERSHIP;
            case BASTION -> BASTION;
            case CARRIER -> CARRIER;
            case OBLITERATOR -> OBLITERATOR;
            case TITAN_DUCHESS -> DUCHESS;
            default -> List.of();
        };
    }

    public static boolean coversCamera(Mob mob, double x, double y, double z) {
        if (!large(mob) || !mob.isAddedToWorld()) return false;
        if (mob.getBoundingBox().contains(x, y, z)) return true;
        for (AABB part : hull(mob)) {
            if (part.contains(x - mob.getX(), y - mob.getY(), z - mob.getZ())) return true;
        }
        return false;
    }

    public static List<VoxelShape> flightObstacles(Player player, Vec3 motion, List<VoxelShape> original) {
        if (!player.getAbilities().flying || player.isSpectator() || player.isPassenger()
                || player.noPhysics || motion.lengthSqr() == 0) return original;

        AABB current = player.getBoundingBox();
        AABB path = current.expandTowards(motion);
        // Entity sections are indexed by the mob's position. Reach its origin even
        // across a section boundary (14.5 blocks horizontally, 16.5 vertically).
        List<Mob> nearby = player.level().getEntitiesOfClass(Mob.class, path.inflate(15, 17, 15), GiantBodies::giant);
        if (nearby.isEmpty()) return original;
        AABB interior = current.deflate(1.0E-6);
        List<VoxelShape> obstacles = new ArrayList<>(original);
        for (Mob mob : nearby) {
            // A giant can move onto the pilot or spawn around them. Leave a way out
            // through the entire crowd until clear. Blocks and vehicles still collide.
            AABB body = mob.getBoundingBox();
            if (interior.intersects(body)) return original;
            if (path.intersects(body)) obstacles.add(Shapes.create(body));
            for (AABB part : hull(mob)) {
                AABB section = part.move(mob.position());
                if (interior.intersects(section)) return original;
                if (path.intersects(section)) obstacles.add(Shapes.create(section));
            }
        }
        return obstacles;
    }
}
