package com.skibidicraft.gmanmorph.portal;

import com.skibidicraft.gmanmorph.block.CommandTerminalBlock;
import com.skibidicraft.gmanmorph.block.CommandTerminalBlock.TerminalRole;
import com.skibidicraft.gmanmorph.morph.GManSounds;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import com.skibidicraft.gmanmorph.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CityHQBuilder {
    private CityHQBuilder() {}

    /**
     * Builds a 15x9x15 futuristic Alliance Command HQ Bunker centered at baseCenter (y = floor level),
     * with entrance facing South (+Z), holographic map table in the center, roof beacon spire,
     * and 3 glowing Command Terminals (Invasion, Titan Battles, Skill Kit).
     */
    public static void buildHQ(ServerLevel level, BlockPos baseCenter) {
        BlockState darkBrick = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState tile = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState quartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState cyanGlass = Blocks.CYAN_STAINED_GLASS.defaultBlockState();
        BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState cyanWool = Blocks.CYAN_CONCRETE.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState endRod = Blocks.END_ROD.defaultBlockState();

        int bx = baseCenter.getX();
        int by = baseCenter.getY();
        int bz = baseCenter.getZ();

        // Clear interior & exterior approach without cutting into neighboring portal arch
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                for (int dy = 1; dy <= 10; dy++) {
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), air, 2);
                }
            }
        }

        // Solid foundation & floor
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                for (int dy = -1; dy >= -14; dy--) {
                    BlockPos p = new BlockPos(bx + dx, by + dy, bz + dz);
                    if (!level.getBlockState(p).isAir() && level.getBlockState(p).getFluidState().isEmpty() && dy <= -2) {
                        break;
                    }
                    level.setBlock(p, tile, 2);
                }
                boolean edge = Math.abs(dx) == 7 || Math.abs(dz) == 7;
                boolean cross = dx == 0 || dz == 0;
                BlockState floor = edge ? darkBrick : (cross && (Math.abs(dx) + Math.abs(dz)) % 2 == 0 ? lantern : (cross ? cyanWool : tile));
                level.setBlock(new BlockPos(bx + dx, by, bz + dz), floor, 2);
            }
        }

        // Walls & glowing panoramic glass windows (height 1..6)
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                boolean isWall = Math.abs(dx) == 7 || Math.abs(dz) == 7;
                if (!isWall) continue;
                boolean corner = Math.abs(dx) == 7 && Math.abs(dz) == 7;
                boolean southDoor = dz == 7 && Math.abs(dx) <= 2;
                boolean westDoor = dx == -7 && Math.abs(dz) <= 1; // quick side doorway toward Lost City arch!
                for (int dy = 1; dy <= 6; dy++) {
                    if ((southDoor && dy <= 4) || (westDoor && dy <= 4)) {
                        level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), air, 2);
                        continue;
                    }
                    BlockState b;
                    if (corner) {
                        b = (dy == 3) ? lantern : darkBrick;
                    } else if (dy == 1 || dy == 6) {
                        b = darkBrick;
                    } else if (dy == 5) {
                        b = quartz;
                    } else if ((Math.abs(dx) >= 2 && Math.abs(dx) <= 5 && Math.abs(dz) == 7)
                            || (Math.abs(dz) >= 2 && Math.abs(dz) <= 5 && Math.abs(dx) == 7)) {
                        b = cyanGlass;
                    } else {
                        b = quartz;
                    }
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), b, 2);
                }
            }
        }

        // Armored roof + working sky-piercing cyan BEACON spire!
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                boolean trim = Math.abs(dx) == 7 || Math.abs(dz) == 7 || dx == 0 || dz == 0;
                BlockState roof = trim ? darkBrick : tile;
                level.setBlock(new BlockPos(bx + dx, by + 7, bz + dz), roof, 2);
            }
        }
        // 3x3 Iron base pad at by+7, real BEACON at by+8, cyan glass lens at by+9
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 7, bz + dz), Blocks.IRON_BLOCK.defaultBlockState(), 2);
            }
        }
        level.setBlock(new BlockPos(bx, by + 8, bz), Blocks.BEACON.defaultBlockState(), 2);
        level.setBlock(new BlockPos(bx, by + 9, bz), Blocks.CYAN_STAINED_GLASS.defaultBlockState(), 2);
        // Clear sky beam airspace above HQ roof beacon so stray rubble never blocks it
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 10; dy <= 18; dy++) {
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), air, 2);
                }
            }
        }
        for (int[] c : new int[][]{{-6, -6}, {6, -6}, {-6, 6}, {6, 6}}) {
            level.setBlock(new BlockPos(bx + c[0], by + 8, bz + c[1]), lantern, 2);
            level.setBlock(new BlockPos(bx + c[0], by + 9, bz + c[1]), endRod, 2);
        }

        // Center Hologram War Table
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 1, bz + dz), darkBrick, 2);
            }
        }
        level.setBlock(new BlockPos(bx, by + 1, bz), lantern, 2);
        level.setBlock(new BlockPos(bx, by + 2, bz), cyanGlass, 2);

        // 5 Command Terminals along North interior wall facing South (Invasion, Battle, Kit, Heal, Dummy)
        TerminalRole[] roles = new TerminalRole[]{
                TerminalRole.INVASION, TerminalRole.BATTLE, TerminalRole.KIT, TerminalRole.HEAL, TerminalRole.DUMMY
        };
        int[] txs = new int[]{-4, -2, 0, 2, 4};
        BlockState[] accentLamps = new BlockState[]{
                Blocks.REDSTONE_LAMP.defaultBlockState(),
                gold,
                Blocks.EMERALD_BLOCK.defaultBlockState(),
                Blocks.SEA_LANTERN.defaultBlockState(),
                Blocks.AMETHYST_BLOCK.defaultBlockState()
        };
        for (int i = 0; i < roles.length; i++) {
            int tx = txs[i];
            BlockState term = ModBlocks.COMMAND_TERMINAL.get().defaultBlockState()
                    .setValue(CommandTerminalBlock.FACING, Direction.SOUTH)
                    .setValue(CommandTerminalBlock.ROLE, roles[i]);
            level.setBlock(new BlockPos(bx + tx, by + 1, bz - 5), darkBrick, 2);
            level.setBlock(new BlockPos(bx + tx, by + 2, bz - 5), term, 2);
            level.setBlock(new BlockPos(bx + tx, by + 4, bz - 6), accentLamps[i], 2);
        }

        // Remove any previous HQ showcase guards in this footprint so upgrades never duplicate them
        for (Entity old : level.getEntitiesOfClass(ArmorStand.class,
                new AABB(bx - 8, by, bz - 8, bx + 8, by + 6, bz + 8),
                e -> e.getTags().contains("gman_hq_guard"))) {
            old.discard();
        }
        spawnGuardStand(level, bx - 4 + 0.5, by + 1.0, bz + 2 + 0.5, "entity.gman_morph.hq_guard_camera", true);
        spawnGuardStand(level, bx + 4 + 0.5, by + 1.0, bz + 2 + 0.5, "entity.gman_morph.hq_guard_tv", false);
    }

    private static void spawnGuardStand(ServerLevel level, double x, double y, double z, String nameKey, boolean cameraGuard) {
        ArmorStand stand = new ArmorStand(level, x, y, z);
        stand.setYRot(180.0f);
        stand.setShowArms(true);
        stand.setInvulnerable(true);
        stand.setNoBasePlate(false);
        stand.setCustomName(Component.translatable(nameKey));
        stand.setCustomNameVisible(true);
        stand.addTag("gman_hq_guard");
        if (cameraGuard) {
            stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            stand.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            stand.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            stand.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
        } else {
            stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
            stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
            stand.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
            stand.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
            stand.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
        }
        level.addFreshEntity(stand);
    }

    public static BlockPos buildNearPlayer(ServerPlayer sp) {
        ServerLevel sl = (ServerLevel) sp.level();
        Vec3 lookH = new Vec3(sp.getLookAngle().x, 0, sp.getLookAngle().z);
        if (lookH.lengthSqr() < 0.01) lookH = new Vec3(0, 0, -1);
        Vec3 ahead = sp.position().add(lookH.normalize().scale(16.0));
        int x = (int) Math.floor(ahead.x);
        int z = (int) Math.floor(ahead.z);
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y < sl.getMinBuildHeight() + 4) y = (int) Math.floor(sp.getY());
        BlockPos base = new BlockPos(x, y, z);
        buildHQ(sl, base);
        CityPortalSavedData data = CityPortalSavedData.get(sp.server.overworld());
        if (sl.dimension().equals(CityPortalManager.LOST_CITY_DIM)) {
            data.cityHq = base;
            data.cityHqBuilt = true;
            data.hqVersion = 2;
        } else if (sl.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) {
            data.overworldHq = base;
        }
        data.setDirty();
        CityPortalManager.syncLocationsToAll(sp.server);
        S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                new Vec3(base.getX() + 0.5, base.getY() + 2.0, base.getZ() + 0.5),
                sp.getYRot(), 14.0f, 0x22DDFF, 24);
        GManSounds.playMorph(sp, com.skibidicraft.gmanmorph.morph.MorphManager.get(sp).def());
        sp.sendSystemMessage(Component.translatable("msg.gman_morph.hq_built", base.getX(), base.getY(), base.getZ()));
        return base;
    }
}
