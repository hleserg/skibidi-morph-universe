package com.skibidicraft.gmanmorph.portal;

import com.skibidicraft.gmanmorph.block.CityPortalBlock;
import com.skibidicraft.gmanmorph.block.CommandTerminalBlock;
import com.skibidicraft.gmanmorph.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class CityPortalBuilder {
    private CityPortalBuilder() {}

    /**
     * Builds a monumental 15-wide x 20-tall arched portal centered at baseCenter (y = plaza floor level).
     * Opening is 9 blocks wide x 14 blocks tall so Titans can walk right through!
     * Facing North/South (portal AXIS = X).
     */
    public static void buildArch(ServerLevel level, BlockPos baseCenter, boolean returnPortal) {
        BlockState stone = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState tile = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState foundation = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState trim = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        BlockState accent = returnPortal ? Blocks.EMERALD_BLOCK.defaultBlockState() : Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState portal = ModBlocks.CITY_PORTAL.get().defaultBlockState()
                .setValue(CityPortalBlock.AXIS, Direction.Axis.X);
        BlockState brazierFire = returnPortal ? Blocks.CAMPFIRE.defaultBlockState() : Blocks.SOUL_CAMPFIRE.defaultBlockState();
        BlockState endRod = Blocks.END_ROD.defaultBlockState();

        int bx = baseCenter.getX();
        int by = baseCenter.getY();
        int bz = baseCenter.getZ();

        // 1. Clear generous airspace inside and around the monumental arch & Titan landing plaza
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -7; dz <= 9; dz++) {
                for (int dy = 1; dy <= 22; dy++) {
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), air, 2);
                }
            }
        }

        // 2. Stepped plaza & solid foundation down to terrain
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -5; dz <= 8; dz++) {
                // Foundation down to solid ground (up to 16 blocks deep)
                for (int dy = -1; dy >= -16; dy--) {
                    BlockPos p = new BlockPos(bx + dx, by + dy, bz + dz);
                    if (!level.getBlockState(p).isAir() && level.getBlockState(p).getFluidState().isEmpty() && dy <= -2) {
                        break;
                    }
                    level.setBlock(p, foundation, 2);
                }
                // Plaza floor
                boolean border = Math.abs(dx) == 9 || dz == -5 || dz == 8;
                boolean runway = Math.abs(dx) <= 1 && dz >= -3 && dz <= 7;
                BlockState floor;
                if (runway) {
                    floor = (dx == 0 && (dz % 2 == 0)) ? lantern : accent;
                } else if (border) {
                    floor = tile;
                } else if ((Math.abs(dx) + Math.abs(dz)) % 4 == 0) {
                    floor = tile;
                } else {
                    floor = stone;
                }
                level.setBlock(new BlockPos(bx + dx, by, bz + dz), floor, 2);
            }
        }

        // 3. Thick vertical pillars (|dx| = 5..7, dy = 1..11, dz = -2..2)
        for (int side = -1; side <= 1; side += 2) {
            for (int ax = 5; ax <= 7; ax++) {
                int dx = side * ax;
                for (int dy = 1; dy <= 11; dy++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        // Slightly bevel outer rear/front corners for monument look
                        if (ax == 7 && Math.abs(dz) == 2 && dy % 3 != 0) continue;
                        BlockState b;
                        if (ax == 5 && dz == 0) {
                            b = trim;
                        } else if (ax == 5 && Math.abs(dz) == 1 && (dy == 3 || dy == 6 || dy == 9)) {
                            b = lantern;
                        } else if (ax == 6 && Math.abs(dz) == 2 && (dy == 4 || dy == 8)) {
                            b = accent;
                        } else if (dy == 1 || dy == 11) {
                            b = tile;
                        } else {
                            b = stone;
                        }
                        level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), b, 2);
                    }
                }
            }
        }

        // 4. Semicircular monumental arch crown (dy = 10..19) + inner Titan-sized opening
        for (int dx = -7; dx <= 7; dx++) {
            for (int dy = 1; dy <= 19; dy++) {
                double dist = Math.hypot(dx, dy - 10.0);
                boolean isInner = (Math.abs(dx) <= 4 && dy <= 10) || (dy >= 10 && dist <= 4.65);
                if (isInner) {
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz), portal, 2);
                    continue;
                }
                if (dy >= 10 && dist > 4.65 && dist <= 7.75) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (dist > 6.75 && Math.abs(dz) == 2) continue;
                        BlockState b;
                        if (dz == 0 && dist <= 5.55) {
                            b = trim;
                        } else if (Math.abs(dz) == 1 && dist >= 5.2 && dist <= 6.2 && (dx % 2 == 0)) {
                            b = lantern;
                        } else if (dist > 6.5) {
                            b = (Math.abs(dx) % 2 == 0) ? accent : tile;
                        } else {
                            b = stone;
                        }
                        level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), b, 2);
                    }
                }
            }
        }

        // 5. Keystone beacon at top of arch (0, 18..20, 0)
        level.setBlock(new BlockPos(bx, by + 18, bz), gold, 2);
        level.setBlock(new BlockPos(bx, by + 19, bz), lantern, 2);
        level.setBlock(new BlockPos(bx, by + 20, bz), endRod, 2);
        level.setBlock(new BlockPos(bx - 1, by + 18, bz), accent, 2);
        level.setBlock(new BlockPos(bx + 1, by + 18, bz), accent, 2);

        // 6. Twin outer sky-piercing REAL BEACON spires at dx = ±7 (visible from 300+ blocks away!)
        BlockState iron = Blocks.IRON_BLOCK.defaultBlockState();
        BlockState beacon = Blocks.BEACON.defaultBlockState();
        BlockState glassLens = (returnPortal ? Blocks.LIME_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS).defaultBlockState();
        for (int side = -1; side <= 1; side += 2) {
            int sx = bx + side * 7;
            for (int dy = 12; dy <= 16; dy++) {
                level.setBlock(new BlockPos(sx, by + dy, bz), dy % 2 == 0 ? tile : accent, 2);
            }
            // Compact 3x3 iron beacon pyramid cap at dy = 17
            for (int px = -1; px <= 1; px++) {
                for (int pz = -1; pz <= 1; pz++) {
                    level.setBlock(new BlockPos(sx + px, by + 17, bz + pz), iron, 2);
                }
            }
            level.setBlock(new BlockPos(sx, by + 18, bz), beacon, 2);
            level.setBlock(new BlockPos(sx, by + 19, bz), glassLens, 2);
            // Clear open sky column above beam so beacon always shines!
            for (int dy = 20; dy <= 28; dy++) {
                level.setBlock(new BlockPos(sx, by + dy, bz), air, 2);
            }
        }

        // 7. Flanking glowing braziers on pedestals so arch pops from 150+ blocks
        int[][] braziers = {{-6, 5}, {6, 5}, {-6, -4}, {6, -4}};
        for (int[] off : braziers) {
            BlockPos ped = new BlockPos(bx + off[0], by + 1, bz + off[1]);
            level.setBlock(ped, tile, 2);
            level.setBlock(ped.above(), brazierFire, 2);
        }

        // 8. Corner welcome lanterns along the plaza edge
        int[][] posts = {{-4, 7}, {4, 7}, {-4, -4}, {4, -4}};
        for (int[] off : posts) {
            BlockPos p = new BlockPos(bx + off[0], by + 1, bz + off[1]);
            level.setBlock(p, stone, 2);
            level.setBlock(p.above(), lantern, 2);
        }

        // 9. Battle Director Command Terminal right on the front plaza for 1-click Showdowns & Invasion!
        if (!returnPortal) {
            BlockPos termPos = new BlockPos(bx + 7, by + 1, bz + 6);
            level.setBlock(termPos.below(), stone, 2);
            level.setBlock(termPos, ModBlocks.COMMAND_TERMINAL.get().defaultBlockState()
                    .setValue(CommandTerminalBlock.FACING, Direction.SOUTH)
                    .setValue(CommandTerminalBlock.ROLE, CommandTerminalBlock.TerminalRole.BATTLE), 2);
        }
    }
}
