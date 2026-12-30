package com.skibidicraft.gmanmorph.morph;

import com.skibidicraft.gmanmorph.entity.GManEnergyOrbEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Bastion {
    private Bastion() {}

    public static final float RAW_HEIGHT = 64f / 16f;
    // Right, up, forward in units of rendered body height. Both tubes share one sight.
    public static final float[][] MUZZLES = {
            {-31f / 64, 30f / 64, 40f / 64}, {31f / 64, 30f / 64, 40f / 64}
    };

    public static void fire(ServerLevel level, LivingEntity owner, float yaw, float height, Vec3 aim,
                            float power, boolean breakBlocks) {
        Vec3 forward = Vec3.directionFromRotation(0, yaw);
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        for (float[] tip : MUZZLES) {
            Vec3 mount = owner.position().add(0, height * tip[1], 0);
            Vec3 muzzle = mount.add(right.scale(height * tip[0])).add(forward.scale(height * tip[2]));
            // Large forms can put a barrel through a wall. Shorten only the obstructed tube.
            BlockHitResult cover = level.clip(new ClipContext(mount, muzzle, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, owner));
            Vec3 target = aim;
            if (cover.getType() == HitResult.Type.BLOCK) {
                target = cover.getLocation();
                muzzle = target.add(mount.subtract(target).normalize().scale(0.1));
            }
            GManEnergyOrbEntity rocket = new GManEnergyOrbEntity(level, owner, OrbType.ORANGE, power, breakBlocks);
            rocket.armBastionRound(target);
            rocket.setPos(muzzle);
            rocket.setDeltaMovement(target.subtract(muzzle).normalize().scale(2.15));
            if (level.addFreshEntity(rocket)) {
                level.sendParticles(ParticleTypes.FLASH, muzzle.x, muzzle.y, muzzle.z, 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z, 10, .18, .18, .18, .09);
            }
        }
        GManSounds.playExplode(level, owner.getX(), owner.getEyeY(), owner.getZ());
    }
}
