package com.skibidicraft.gmanmorph.entity;

import com.skibidicraft.gmanmorph.battle.BattleSetup;
import com.skibidicraft.gmanmorph.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

import java.util.UUID;

public final class ThrownFigure extends ThrowableItemProjectile {
    private static final String PAID_BY = "gman_figure_paid_by";
    // The board reference is intentionally transient. Refund saved projectiles after a world reload.
    private BattleSetup.Placement placement;

    public ThrownFigure(EntityType<? extends ThrownFigure> type, Level level) {
        super(type, level);
    }

    public ThrownFigure(ServerPlayer sp, ItemStack stack, BattleSetup.Placement placement) {
        super(ModEntities.THROWN_FIGURE.get(), sp, sp.level());
        this.placement = placement;
        setItem(stack.copyWithCount(1));
        if (!sp.getAbilities().instabuild) getPersistentData().putUUID(PAID_BY, sp.getUUID());
    }

    @Override
    protected Item getDefaultItem() {
        return Items.AIR;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel level && (placement == null || tickCount >= 100
                || !(getOwner() instanceof ServerPlayer sp) || !sp.isAlive() || sp.level() != level
                || getY() < level.getMinBuildHeight()
                || !level.hasChunkAt(BlockPos.containing(position().add(getDeltaMovement()))))) {
            refund(level);
            return;
        }
        super.tick();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        if (placement == null || !(getOwner() instanceof ServerPlayer sp) || sp.level() != level
                || !BattleSetup.spawn(sp, getItem(), hit.getBlockPos(), hit.getDirection(), placement)) {
            refund(level);
            return;
        }
        discard();
        var point = hit.getLocation();
        level.sendParticles(ParticleTypes.POOF, point.x, point.y + 0.4, point.z, 14, 0.4, 0.35, 0.4, 0.05);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, point.x, point.y + 1, point.z, 10, 0.6, 0.6, 0.6, 0.1);
        level.playSound(null, point.x, point.y, point.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.4f);
    }

    private void refund(ServerLevel level) {
        if (isRemoved()) return;
        discard();
        if (!getPersistentData().hasUUID(PAID_BY) || getItemRaw().isEmpty()) return;
        UUID owner = getPersistentData().getUUID(PAID_BY);
        ServerPlayer sp = level.getServer().getPlayerList().getPlayer(owner);
        ItemStack stack = getItemRaw().copyWithCount(1);
        if (sp != null && sp.isAlive() && sp.getInventory().add(stack)) return;
        var pos = sp != null && sp.level() == level ? sp.position() : position();
        ItemEntity item = new ItemEntity(level, pos.x, Math.max(level.getMinBuildHeight(), pos.y), pos.z, stack);
        item.setTarget(owner);
        level.addFreshEntity(item);
    }
}
