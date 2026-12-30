package com.skibidicraft.gmanmorph.battle;

import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.battle.BattleBoards.Board;
import com.skibidicraft.gmanmorph.entity.AstroEntity;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import com.skibidicraft.gmanmorph.network.S2CPiecePacket;
import com.skibidicraft.gmanmorph.network.S2CSetupPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.*;

/** Server-authoritative battles made from hand-placed mobs. No world-wide freeze or faction changes. */
public final class BattleSetup {
    public static final int RED = 1, BLUE = 2;
    private static final int FIGHTING = 3;
    private static final String PIECE = "gman_setup_piece", SHOT = "gman_setup_shot";
    private static final String OWNER = "gman_setup_owner", TEAM = "gman_setup_side";
    private static final String GRAVITY = "gman_setup_no_gravity";

    private BattleSetup() {}

    public static boolean isPiece(Entity entity) {
        return entity instanceof Mob && entity.getTags().contains(PIECE)
                && entity.getPersistentData().hasUUID(OWNER);
    }

    public static boolean isWaiting(Entity entity) {
        return isPiece(entity) && !entity.canUpdate();
    }

    public static boolean isBattleProjectile(Entity entity) {
        return entity instanceof Projectile && entity.getTags().contains(SHOT)
                && entity.getPersistentData().hasUUID(OWNER);
    }

    private static UUID owner(Entity mob) {
        return mob.getPersistentData().getUUID(OWNER);
    }

    public static boolean areOpponents(Entity a, Entity b) {
        return isPiece(a) && isPiece(b) && a.level() == b.level() && a.canUpdate() && b.canUpdate()
                && a.getPersistentData().getInt(TEAM) != b.getPersistentData().getInt(TEAM)
                && owner(a).equals(owner(b));
    }

    private static Board board(ServerPlayer sp) {
        return BattleBoards.get(sp.serverLevel()).boards.get(sp.getUUID());
    }

    static boolean placing(ServerPlayer sp) {
        Board board = board(sp);
        return board != null && !board.fighting;
    }

    static void message(ServerPlayer sp, String key) {
        sp.displayClientMessage(Component.translatable("msg.gman_morph.setup_" + key), true);
    }

    public static void sync(ServerPlayer sp) {
        Board b = board(sp);
        S2CSetupPacket packet = b == null ? new S2CSetupPacket(0, 0, 0)
                : new S2CSetupPacket(b.fighting ? FIGHTING : b.side, b.count(RED), b.count(BLUE));
        GManNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), packet);
    }

    private static void changed(ServerLevel level, UUID owner) {
        BattleBoards.get(level).setDirty();
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
        if (player != null && player.level() == level) sync(player);
    }

    public static void select(ServerPlayer sp, int side) {
        if (sp.isSpectator() || (side != RED && side != BLUE)) return;
        Board b = BattleBoards.get(sp.serverLevel()).boards.computeIfAbsent(sp.getUUID(), Board::new);
        if (b.fighting) return;
        b.side = side;
        changed(sp.serverLevel(), b.owner);
        message(sp, side == RED ? "red" : "blue");
    }

    // A throw belongs to the original board, even if its owner changes sides while it flies.
    public record Placement(UUID owner, Board board, int side, float yaw) {}

    static Placement placement(ServerPlayer sp) {
        Board b = board(sp);
        return new Placement(sp.getUUID(), b, b == null || b.fighting ? 0 : b.side, sp.getYRot());
    }

    static void place(ServerPlayer sp, InteractionHand hand, BlockPos pos, Direction face) {
        ItemStack stack = sp.getItemInHand(hand);
        Placement placement = placement(sp);
        if (placement.side == 0) return;
        if (spawn(sp, stack, pos, face, placement) && !sp.getAbilities().instabuild) stack.shrink(1);
    }

    public static boolean spawn(ServerPlayer sp, ItemStack stack, BlockPos pos, Direction face, Placement placement) {
        ServerLevel level = sp.serverLevel();
        Board b = board(sp);
        int side = placement.side;
        boolean staging = b != null && !b.fighting;
        if (!sp.isAlive() || sp.isSpectator() || !placement.owner.equals(sp.getUUID()) || placement.board != b
                || staging != (side != 0) || stack.isEmpty()
                || !(stack.getItem() instanceof SpawnEggItem egg)) return false;
        BlockPos dest = level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() ? pos : pos.relative(face);
        if (!level.isInWorldBounds(dest) || !level.getWorldBorder().isWithinBounds(dest)
                || !level.mayInteract(sp, pos) || !level.mayInteract(sp, dest)
                || !sp.mayUseItemAt(dest, face, stack)) return false;
        // Use the egg's own type and normal spawn configuration, before anything is added to the level.
        Entity created;
        try {
            EntityType<?> type = egg.getType(stack.getTag());
            if (type == null || !type.isEnabled(level.enabledFeatures())) return false;
            created = type.create(level, stack.getTag(), EntityType.createDefaultStackConfig(level, stack, sp),
                    dest, MobSpawnType.SPAWN_EGG, true, !pos.equals(dest) && face == Direction.UP);
        } catch (RuntimeException ex) {
            GManMorphMod.LOGGER.warn("Could not create figure from {}", stack.getItem(), ex);
            message(sp, "failed");
            return false;
        }
        if (!(created instanceof Mob mob) || mob.isSpawnCancelled()) {
            message(sp, "failed");
            return false;
        }
        if (staging) preparePiece(mob, placement);
        if (!level.addFreshEntity(mob)) {
            message(sp, "failed");
            return false;
        }
        if (staging) {
            b.pieces.put(mob.getUUID(), side);
            changed(level, b.owner);
        }
        level.gameEvent(sp, GameEvent.ENTITY_PLACE, dest);
        return true;
    }

    private static void preparePiece(Mob mob, Placement placement) {
        mob.setYRot(placement.yaw);
        mob.setYBodyRot(placement.yaw);
        mob.setYHeadRot(placement.yaw);
        mob.addTag(PIECE);
        mob.getPersistentData().putUUID(OWNER, placement.owner);
        mob.getPersistentData().putInt(TEAM, placement.side);
        mob.getPersistentData().putBoolean(GRAVITY, mob.isNoGravity());
        mob.setPersistenceRequired();
        ChatFormatting color = placement.side == RED ? ChatFormatting.RED : ChatFormatting.AQUA;
        mob.setCustomName(Component.literal("◆ ").append(mob.getName().copy()).withStyle(color));
        mob.setCustomNameVisible(true);
        freeze(mob, true);
    }

    private static void freeze(Mob mob, boolean waiting) {
        if (waiting) {
            mob.setTarget(null);
            mob.setLastHurtByMob(null);
            mob.getNavigation().stop();
            mob.fallDistance = 0;
        }
        mob.setDeltaMovement(Vec3.ZERO);
        mob.setNoGravity(waiting || mob.getPersistentData().getBoolean(GRAVITY));
        mob.setNoAi(waiting);
        // Modded mobs can run attack procedures outside their AI goals.
        mob.canUpdate(!waiting);
        if (mob.isAddedToWorld()) {
            GManNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> mob), new S2CPiecePacket(mob));
        }
    }

    static boolean restore(ServerLevel level, Mob mob) {
        Board b = BattleBoards.get(level).boards.get(owner(mob));
        // A player can undo or clear pieces while their chunks are unloaded.
        if (b == null || !b.pieces.containsKey(mob.getUUID())) return false;
        if (mob.canUpdate() != b.fighting) freeze(mob, !b.fighting);
        return true;
    }

    static boolean trackShot(Projectile shot, boolean loading) {
        if (loading) return !isBattleProjectile(shot);
        Entity shooter = shot.getOwner();
        if (!isPiece(shooter)) return true;
        if (isWaiting(shooter)) return false;
        shot.addTag(SHOT);
        shot.getPersistentData().putUUID(OWNER, owner(shooter));
        return true;
    }

    private static void removeShots(ServerLevel level, UUID director) {
        List<Entity> shots = new ArrayList<>();
        for (Entity e : level.getAllEntities()) {
            if (isBattleProjectile(e) && owner(e).equals(director)) shots.add(e);
        }
        shots.forEach(Entity::discard);
    }

    private static List<Mob> loaded(ServerLevel level, Board b) {
        List<Mob> mobs = new ArrayList<>();
        for (UUID id : b.pieces.keySet()) {
            if (level.getEntity(id) instanceof Mob m && m.isAlive() && isPiece(m) && owner(m).equals(b.owner)) {
                mobs.add(m);
            }
        }
        return mobs;
    }

    public static void start(ServerPlayer sp) {
        ServerLevel level = sp.serverLevel();
        Board b = board(sp);
        if (b == null || b.fighting) return;
        if (b.count(RED) == 0 || b.count(BLUE) == 0) {
            message(sp, "need_both");
            return;
        }
        List<Mob> mobs = loaded(level, b);
        if (mobs.size() != b.pieces.size()) {
            message(sp, "out_of_range");
            return;
        }
        b.fighting = true;
        mobs.forEach(mob -> freeze(mob, false));
        direct(mobs, false);
        changed(level, b.owner);
        message(sp, "started");
    }

    private static void stop(ServerLevel level, Board b) {
        b.fighting = false;
        loaded(level, b).forEach(mob -> freeze(mob, true));
        removeShots(level, b.owner);
        changed(level, b.owner);
    }

    public static void pause(ServerPlayer sp) {
        Board b = board(sp);
        if (b == null || !b.fighting) return;
        stop(sp.serverLevel(), b);
        message(sp, "paused");
    }

    public static void undo(ServerPlayer sp) {
        Board b = board(sp);
        if (b == null || b.fighting || b.pieces.isEmpty()) return;
        UUID last = null;
        for (UUID id : b.pieces.keySet()) last = id;
        b.pieces.remove(last);
        Entity mob = sp.serverLevel().getEntity(last);
        if (isPiece(mob) && owner(mob).equals(b.owner)) mob.discard();
        changed(sp.serverLevel(), b.owner);
        message(sp, "removed");
    }

    public static void clear(ServerPlayer sp) {
        ServerLevel level = sp.serverLevel();
        Board b = BattleBoards.get(level).boards.remove(sp.getUUID());
        if (b == null) return;
        loaded(level, b).forEach(Entity::discard);
        removeShots(level, b.owner);
        changed(level, b.owner);
        message(sp, "cleared");
    }

    static void removed(ServerLevel level, Mob mob) {
        Board b = BattleBoards.get(level).boards.get(owner(mob));
        if (b != null && b.pieces.remove(mob.getUUID()) != null) changed(level, b.owner);
    }

    static void tick(ServerLevel level) {
        for (Board b : BattleBoards.get(level).boards.values()) {
            if (!b.fighting) continue;
            boolean dead = b.pieces.keySet().removeIf(id -> level.getEntity(id) instanceof Mob m && !m.isAlive());
            int red = b.count(RED), blue = b.count(BLUE);
            if (red == 0 || blue == 0) {
                b.side = red == 0 ? RED : BLUE;
                stop(level, b);
                ServerPlayer sp = level.getServer().getPlayerList().getPlayer(b.owner);
                if (sp != null && sp.level() == level) {
                    message(sp, red == blue ? "draw" : red == 0 ? "blue_won" : "red_won");
                }
            } else {
                if (dead) changed(level, b.owner);
                direct(loaded(level, b), level.getGameTime() % 20 == 0);
            }
        }
    }

    private static void direct(List<Mob> fighters, boolean assist) {
        for (Mob mob : fighters) {
            LivingEntity target = mob.getTarget();
            if (target == null || !target.isAlive() || !areOpponents(mob, target)) {
                target = fighters.stream().filter(other -> areOpponents(mob, other))
                        .min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
                mob.setTarget(target);
            }
            if (target == null || !assist || mob instanceof AstroEntity) continue;
            // Keep normal attack goals. Peaceful mobs and mods without a compatible goal
            // also get a basic approach and a contact attack if they aren't fighting.
            boolean peaceful = mob.getAttribute(Attributes.ATTACK_DAMAGE) == null;
            if (peaceful || mob.getNavigation().isDone()) mob.getNavigation().moveTo(target, 1.15);
            if (mob.getBoundingBox().inflate(1.0).intersects(target.getBoundingBox())
                    && mob.hasLineOfSight(target) && target.hurtTime == 0
                    && (peaceful || mob.tickCount - mob.getLastHurtMobTimestamp() >= 40)) {
                mob.swing(InteractionHand.MAIN_HAND);
                float damage = peaceful ? 3f : (float) Math.max(2, mob.getAttributeValue(Attributes.ATTACK_DAMAGE));
                target.hurt(mob.damageSources().mobAttack(mob), damage);
            }
        }
    }
}
