package com.skibidicraft.gmanmorph.portal;

import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.morph.CharacterRegistry;
import com.skibidicraft.gmanmorph.registry.ModEntities;
import com.skibidicraft.gmanmorph.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Each palace has its own marshal. His saved orders and the soldiers survive a world reload. */
public final class PalaceBattle {
    public static final String MARSHAL = "marshal";
    public static final int BOW_TICKS = 36;
    private static final String ACTIVE = "palace_battle";
    private static final int LIMIT = 12;
    private static final int GATE = 17;
    private final ServerLevel level;
    private final BlockPos base;
    private final int generation;

    PalaceBattle(ServerLevel level, BlockPos base, int generation) {
        this.level = level;
        this.base = base;
        this.generation = generation;
    }

    public static boolean isPalaceNpc(BaseNpcEntity npc) {
        return LandmarkKind.PALACE.id.equals(npc.getLandmarkKey());
    }

    private static int side(BaseNpcEntity npc) {
        return switch (npc.getRole()) {
            case "skibidi", "astro" -> 1;
            case "camera" -> -1;
            default -> 0;
        };
    }

    public static boolean opponents(BaseNpcEntity victim, Entity source) {
        return isPalaceNpc(victim) && source instanceof BaseNpcEntity attacker && isPalaceNpc(attacker)
                && side(victim) * side(attacker) == -1 && attacker.stationedAt(victim.station(), victim.generation())
                && victim.getPersistentData().getBoolean(ACTIVE) && attacker.getPersistentData().getBoolean(ACTIVE);
    }

    private static float bearing(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(from.x - to.x, to.z - from.z));
    }

    private Vec3 home(int side, int slot) {
        return Vec3.atBottomCenterOf(base.offset(side * (30 + (slot / 3) * 4), 1, (slot % 3 - 1) * 4));
    }

    BaseNpcEntity deploy(String role, String form, float height, Vec3 point, float yaw) {
        BaseNpcEntity unit = ModEntities.BASE_NPC.get().create(level);
        if (unit == null) return null;
        unit.moveTo(point.x, point.y, point.z, yaw, 0);
        unit.configure(form, height, role, yaw);
        unit.setBuildMeta(base, generation, LandmarkKind.PALACE.id);
        unit.setNoGravity(true);
        unit.getAttribute(Attributes.MAX_HEALTH).setBaseValue("astro".equals(role) ? 36 : 28);
        unit.setHealth(unit.getMaxHealth());
        return level.addFreshEntity(unit) ? unit : null;
    }

    // Do not mistake an unloaded factory for an empty one or declare a spurious victory.
    private boolean ready() {
        for (int x = (base.getX()-44)>>4; x <= (base.getX()+44)>>4; x++) {
            for (int z = (base.getZ()-27)>>4; z <= (base.getZ()+6)>>4; z++) {
                if (!level.areEntitiesLoaded(ChunkPos.asLong(x,z))) return false;
            }
        }
        return true;
    }

    private List<BaseNpcEntity> troops() {
        return level.getEntitiesOfClass(BaseNpcEntity.class,
                new AABB(base.offset(-45,0,-33),base.offset(46,8,9)),
                m -> m.isAlive() && isPalaceNpc(m) && m.stationedAt(base, generation));
    }

    private static long count(List<BaseNpcEntity> units, int side) {
        return units.stream().filter(m -> side(m) == side).count();
    }

    void order(ServerPlayer player, String action) {
        if (!ready()) {
            player.displayClientMessage(Component.translatable("palace.gman_morph.loading"), true);
            return;
        }
        List<BaseNpcEntity> units = troops();
        BaseNpcEntity marshal = units.stream().filter(m -> MARSHAL.equals(m.getRole())).findFirst().orElse(null);
        if (marshal == null) {
            player.displayClientMessage(Component.translatable("palace.gman_morph.repair"), true);
            return;
        }
        boolean fighting = marshal.getPersistentData().getBoolean(ACTIVE);
        if ("clear".equals(action)) {
            marshal.getPersistentData().putBoolean(ACTIVE, false);
            units.stream().filter(m -> side(m) != 0).forEach(Entity::discard);
            gates(true);
            player.displayClientMessage(Component.translatable("palace.gman_morph.cleared"), true);
        } else if (fighting) {
            player.displayClientMessage(Component.translatable("palace.gman_morph.busy"), true);
        } else if ("attack".equals(action)) {
            if (count(units, 1) == 0 || count(units, -1) == 0) {
                player.displayClientMessage(Component.translatable("palace.gman_morph.need"), true);
                return;
            }
            marshal.getPersistentData().putBoolean(ACTIVE, true);
            for (BaseNpcEntity unit : units) {
                if (side(unit) == 0) continue;
                unit.getPersistentData().putBoolean(ACTIVE, true);
                unit.endBow();
            }
            level.playSound(null, marshal.blockPosition(), SoundEvents.RAID_HORN.get(), SoundSource.BLOCKS, 1.5f, 1.15f);
            announce("march");
        } else {
            int side = "camera".equals(action) ? -1 : 1;
            int first = (int) count(units, side);
            if (first >= LIMIT) {
                player.displayClientMessage(Component.translatable("palace.gman_morph.full"), true);
                return;
            }
            String form = switch (action) {
                case "camera" -> "cameraman";
                case "skibidi" -> "skibidi_toilet";
                default -> "astro_interceptor";
            };
            // The optional model pack is installed in SkibidiCraft. Keep the two lines distinct without it.
            if (!CharacterRegistry.byId(form).isAvailable()) form = side == 1 ? "canyon_reaper" : "infected_titan_tv";
            for (int i = first; i < Math.min(first + 3, LIMIT); i++) {
                Vec3 dest = home(side, i);
                BaseNpcEntity m = deploy(action, form, "astro".equals(action) ? 1.5f : 2.4f, dest,
                        bearing(dest, player.position()));
                if (m == null) break;
                units.add(m);
                level.sendParticles(ParticleTypes.END_ROD, dest.x, dest.y+1, dest.z, 22, .45, .8, .45, .025);
            }
            salute(units, player);
            level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, .55f, 1.35f);
            player.displayClientMessage(Component.translatable("palace.gman_morph.count",
                    count(units, 1), count(units, -1)), true);
        }
    }

    private void announce(String key) {
        for (ServerPlayer sp : level.players()) {
            if (sp.blockPosition().closerThan(base, 98)) sp.displayClientMessage(Component.translatable("palace.gman_morph." + key), true);
        }
    }

    void bow(ServerPlayer player) {
        salute(troops(), player);
    }

    private static void salute(List<BaseNpcEntity> units, ServerPlayer player) {
        if (!player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.ROYAL_CROWN.get())) return;
        for (BaseNpcEntity m : units) {
            if (side(m) != 0 && m.getPersistentData().getBoolean(ACTIVE)) continue;
            if ("resident".equals(m.getRole()) && m.distanceToSqr(player) > 24 * 24) continue;
            m.face(bearing(m.position(), player.position()));
            m.triggerDance(BOW_TICKS);
        }
    }

    void gates(boolean build) {
        for (int sign : new int[]{-1, 1}) gate(sign, build);
    }

    private void gate(int sign, boolean build) {
        for (int z=-6; z<=6; z++) for (int y=1; y<= (z % 3 == 0 ? 2 : 1); y++) {
            BlockPos p = base.offset(sign * GATE, y, z);
            if (build && level.isEmptyBlock(p)) level.setBlock(p, Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState(), 2);
            if (!build && level.getBlockState(p).is(Blocks.CRACKED_DEEPSLATE_TILES)) level.destroyBlock(p, false);
        }
    }

    public static void tick(ServerLevel level, BlockPos base, BaseNpcEntity marshal) {
        if (marshal.tickCount % 20 == 0) PalaceWings.upgrade(level, base, marshal);
        boolean fighting = marshal.getPersistentData().getBoolean(ACTIVE);
        if (marshal.tickCount % (fighting ? 2 : 100) != 0) return;
        PalaceBattle field = new PalaceBattle(level, base, marshal.generation());
        if (!fighting) {
            level.players().stream().filter(p -> p.blockPosition().closerThan(base, 50)
                    && p.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.ROYAL_CROWN.get()))
                    .findFirst().ifPresent(p -> salute(field.troops(), p));
        } else if (field.ready()) {
            field.advance(marshal);
        }
    }

    private void advance(BaseNpcEntity marshal) {
        List<BaseNpcEntity> fighters = new ArrayList<>(troops());
        fighters.removeIf(m -> side(m) == 0);
        long red = count(fighters, 1), blue = fighters.size() - red;
        if (red == 0 || blue == 0) {
            announce(red == blue ? "draw" : red == 0 ? "blue" : "red");
            marshal.getPersistentData().putBoolean(ACTIVE, false);
            int i = 0;
            for (BaseNpcEntity m : fighters) {
                Vec3 dest = home(side(m), i++);
                m.getPersistentData().putBoolean(ACTIVE, false);
                m.teleportTo(dest.x, dest.y, dest.z);
                m.face(bearing(dest, marshal.position()));
                m.setHealth(m.getMaxHealth());
            }
            gates(true);
            return;
        }
        for (BaseNpcEntity m : fighters) {
            if (!m.isAlive()) continue;
            double x = Math.abs(m.getX() - base.getX() - .5);
            // Every rank passes through its own gate before picking a target on the plaza.
            if (x > 7) {
                if (x > GATE && x <= GATE + 0.6) gate(side(m), false);
                walk(m, m.position().add(-side(m),0,0));
                continue;
            }
            BaseNpcEntity target = fighters.stream().filter(other -> other.isAlive() && opponents(m, other))
                    .min(Comparator.comparingDouble(m::distanceToSqr)).orElse(null);
            if (target == null) continue;
            boolean astro = "astro".equals(m.getRole());
            double range = astro ? 8 : side(m) < 0 ? 4.5 : 2.6;
            if (m.distanceToSqr(target) > range * range) {
                walk(m, target.position());
            } else {
                m.face(bearing(m.position(), target.position()));
                if (m.getPoseTicks() == 0 && target.hurtTime == 0) strike(m, target, astro);
            }
        }
    }

    private void walk(BaseNpcEntity m, Vec3 to) {
        Vec3 step = to.subtract(m.position()).multiply(1,0,1).normalize().scale(.48);
        m.face(bearing(m.position(), to));
        m.setPos(m.getX()+step.x, m.getY(), m.getZ()+step.z);
        if (m.tickCount % 4 < 2) level.sendParticles(ParticleTypes.CLOUD, m.getX(), m.getY()+.1, m.getZ(), 2, .2, .05, .2, .015);
    }

    private void strike(BaseNpcEntity m, BaseNpcEntity target, boolean astro) {
        if (!target.hurt(m.damageSources().mobAttack(m), astro ? 9 : side(m) < 0 ? 5 : 7)) return;
        m.triggerPose(8);
        Vec3 start = m.position().add(0,m.getBbHeight()*.6,0);
        Vec3 end = target.position().add(0,1,0);
        for (int i=1; i<=12; i++) {
            Vec3 p = start.lerp(end, i/12.0);
            level.sendParticles(side(m) < 0 ? ParticleTypes.ELECTRIC_SPARK : astro ? ParticleTypes.FLAME : ParticleTypes.CRIT,
                    p.x,p.y,p.z,1,0,0,0,0);
        }
        level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.HOSTILE, .7f, astro ? .6f : 1.1f);
        if (!target.isAlive()) level.sendParticles(ParticleTypes.EXPLOSION, end.x,end.y,end.z,1,0,0,0,0);
    }
}
