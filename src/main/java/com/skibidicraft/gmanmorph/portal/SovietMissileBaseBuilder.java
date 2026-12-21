package com.skibidicraft.gmanmorph.portal;

import com.skibidicraft.gmanmorph.block.AlphaTvBlock.TvChannel;
import com.skibidicraft.gmanmorph.block.CommandTerminalBlock.TerminalRole;
import com.skibidicraft.gmanmorph.block.NukeConsoleBlock;
import com.skibidicraft.gmanmorph.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import static com.skibidicraft.gmanmorph.portal.SkibidiFactionBasesBuilder.*;

public final class SovietMissileBaseBuilder {
    private SovietMissileBaseBuilder() {}

    /**
     * Builds the Abandoned Secret Soviet ICBM Base ("Object-86 Red Star", 33x33x22):
     * - North (-Z): Armored underground Missile Silo with opening 5x5 blast hatch & 13-block tall ICBM inside!
     * - Center/South (+Z): Brutalist mossy concrete Observation Bunker with wide blast-proof panoramic window
     *   facing the silo and open firing range, central Nuke Launch Console, instant Red Launch Button & Hatch Lever.
     * - Roof: Panoramic upper terrace, towering rusted "Duga" radar dish, red sky beacon & pixel Red Star crest.
     * - Surface props: Checkpoint gatehouse with striped barrier, perimeter barbed wire, parked Soviet fuel truck.
     * - Interactive NPCs: Soviet Launch Officer (briefing + Shift+RMB Briefcase/Spyglass) & Checkpoint Guard.
     */
    public static void buildSovietBase(ServerLevel level, BlockPos center, int buildGen) {
        int bx = center.getX(), by = center.getY(), bz = center.getZ();

        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState stoneBrick = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState cracked = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        BlockState mossy = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        BlockState andesite = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState deepslate = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState darkBrick = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState obs = Blocks.OBSIDIAN.defaultBlockState();
        BlockState iron = Blocks.IRON_BLOCK.defaultBlockState();
        BlockState ironBars = Blocks.IRON_BARS.defaultBlockState();
        BlockState red = Blocks.RED_CONCRETE.defaultBlockState();
        BlockState yellow = Blocks.YELLOW_CONCRETE.defaultBlockState();
        BlockState black = Blocks.BLACK_CONCRETE.defaultBlockState();
        BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState();
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState green = Blocks.GREEN_TERRACOTTA.defaultBlockState();
        BlockState copper = Blocks.OXIDIZED_COPPER.defaultBlockState();
        BlockState obsGlass = Blocks.LIGHT_GRAY_STAINED_GLASS.defaultBlockState();
        BlockState redGlass = Blocks.RED_STAINED_GLASS.defaultBlockState();
        BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState lamp = Blocks.REDSTONE_LAMP.defaultBlockState();
        BlockState endRodUp = Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP);
        BlockState endRodDown = Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN);

        clearBox(level, bx, by, bz, -16, 16, 1, 22, -14, 17);

        // 1. Foundation pad & weathered tarmac across the complex
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -13; dz <= 16; dz++) {
                fillFoundation(level, bx + dx, by - 1, bz + dz, by - 16, deepslate);
                boolean siloHazard = Math.abs(dx) <= 4 && dz >= -11 && dz <= -3 && (Math.abs(dx) == 4 || dz == -11 || dz == -3);
                BlockState floor;
                if (siloHazard) {
                    floor = ((dx + dz) & 1) == 0 ? yellow : black;
                } else if (Math.abs(dx) == 15 || dz == 15 || dz == -12) {
                    floor = darkBrick;
                } else if ((dx * 7 + dz * 13) % 11 == 0) {
                    floor = mossy;
                } else if ((dx + dz) % 3 == 0) {
                    floor = cracked;
                } else {
                    floor = andesite;
                }
                level.setBlock(new BlockPos(bx + dx, by, bz + dz), floor, 2);
            }
        }

        // 2. Armored Underground Missile Silo Shaft (center: bx, by, bz-7, depth: by-12..by)
        int sz = bz - 7;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean rim = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                for (int y = by - 12; y <= by - 1; y++) {
                    BlockPos p = new BlockPos(bx + dx, y, sz + dz);
                    if (rim) {
                        boolean light = (y == by - 3 || y == by - 7 || y == by - 11) && (dx == 0 || dz == 0);
                        level.setBlock(p, light ? lantern : ((y == by - 12 || y == by - 6) ? obs : deepslate), 2);
                    } else {
                        level.setBlock(p, air, 2);
                    }
                }
                level.setBlock(new BlockPos(bx + dx, by - 13, sz + dz), obs, 2);
            }
        }
        // Build the 13-block Soviet ICBM inside the shaft & close the blast hatch initially
        buildSiloRocket(level, center);
        setSiloHatch(level, center, false);

        // 3. Reinforced Brutalist Panoramic Observation Bunker (dx:-11..+11, dz:+2..+13, dy:1..6)
        for (int dx = -11; dx <= 11; dx++) {
            for (int dz = 2; dz <= 13; dz++) {
                boolean inner = Math.abs(dx) <= 10 && dz >= 3 && dz <= 12;
                if (inner) {
                    level.setBlock(new BlockPos(bx + dx, by, bz + dz),
                            ((dx + dz) % 4 == 0) ? darkBrick : andesite, 2);
                }
                boolean isWall = Math.abs(dx) == 11 || dz == 2 || dz == 13;
                if (!isWall) continue;
                for (int dy = 1; dy <= 5; dy++) {
                    BlockState w;
                    // Panoramic North observation glass window facing the silo & firing range!
                    if (dz == 2 && Math.abs(dx) <= 8 && dy >= 2 && dy <= 4) {
                        w = (Math.abs(dx) == 4) ? deepslate : obsGlass;
                    } else if (dy == 1 || dy == 5) {
                        w = deepslate;
                    } else if ((dx == -11 || dx == 11) && (dz == 6 || dz == 9) && dy == 3) {
                        w = copper;
                    } else {
                        int h = Math.abs(dx * 19 + dy * 11 + dz * 17);
                        w = (h % 8 == 0) ? mossy : (h % 6 == 0 ? cracked : stoneBrick);
                    }
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), w, 2);
                }
            }
        }

        // South bunker entrance doorway (3x3) + double iron door framing
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 1; dy <= 3; dy++) {
                level.setBlock(new BlockPos(bx + dx, by + dy, bz + 13), air, 2);
            }
        }
        level.setBlock(new BlockPos(bx - 2, by + 1, bz + 13), yellow, 2);
        level.setBlock(new BlockPos(bx - 2, by + 2, bz + 13), black, 2);
        level.setBlock(new BlockPos(bx + 2, by + 1, bz + 13), yellow, 2);
        level.setBlock(new BlockPos(bx + 2, by + 2, bz + 13), black, 2);

        // Bunker ceiling & upper panoramic viewing deck (dy=6)
        for (int dx = -11; dx <= 11; dx++) {
            for (int dz = 2; dz <= 13; dz++) {
                boolean rim = Math.abs(dx) == 11 || dz == 2 || dz == 13;
                level.setBlock(new BlockPos(bx + dx, by + 6, bz + dz), rim ? deepslate : andesite, 2);
                if (rim && !(dz == 13 && Math.abs(dx) <= 1)) {
                    level.setBlock(new BlockPos(bx + dx, by + 7, bz + dz), ironBars, 3);
                }
            }
        }
        // Overhead bunker industrial lamps
        for (int lx : new int[]{-6, 0, 6}) {
            level.setBlock(new BlockPos(bx + lx, by + 5, bz + 7), lantern, 2);
            level.setBlock(new BlockPos(bx + lx, by + 5, bz + 11), lamp, 2);
        }
        // Hanging Soviet ceiling accent rods
        for (int lx : new int[]{-4, 4}) {
            level.setBlock(new BlockPos(bx + lx, by + 5, bz + 4), endRodDown, 2);
        }

        // Giant 5x5 Pixel Soviet RED STAR Crest above South entrance (dz = +14, dy = 7..11)
        String[] star = {
                "..R..",
                ".RRR.",
                "RRGRR",
                ".RRR.",
                "R...R"
        };
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 5; c++) {
                char ch = star[r].charAt(c);
                BlockState b = switch (ch) {
                    case 'R' -> red;
                    case 'G' -> gold;
                    default -> darkBrick;
                };
                level.setBlock(new BlockPos(bx - 2 + c, by + 11 - r, bz + 14), b, 2);
            }
        }

        // Exterior side stairs up to the upper observation terrace
        BlockState stairEast = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
        for (int i = 0; i < 6; i++) {
            for (int dz = 10; dz <= 11; dz++) {
                level.setBlock(new BlockPos(bx + 12 + (5 - i), by + 1 + i, bz + dz), stoneBrick, 2);
            }
        }
        // Neat stair support column on East
        for (int dy = 1; dy <= 5; dy++) {
            level.setBlock(new BlockPos(bx + 12, by + dy, bz + 11), deepslate, 2);
        }
        level.setBlock(new BlockPos(bx + 11, by + 7, bz + 10), air, 2);
        level.setBlock(new BlockPos(bx + 11, by + 7, bz + 11), air, 2);
        level.setBlock(new BlockPos(bx + 12, by + 6, bz + 10), stairEast, 3);

        // Towering Rusted Soviet Radar Dish ("Duga") on West Roof
        for (int dy = 7; dy <= 14; dy++) {
            level.setBlock(new BlockPos(bx - 8, by + dy, bz + 10), (dy % 2 == 0 ? ironBars : deepslate), 3);
        }
        for (int rx = -10; rx <= -6; rx++) {
            for (int ry = 13; ry <= 16; ry++) {
                if (Math.abs(rx + 8) + Math.abs(ry - 14.5) <= 2.7) {
                    level.setBlock(new BlockPos(bx + rx, by + ry, bz + 9), copper, 2);
                }
            }
        }
        level.setBlock(new BlockPos(bx - 8, by + 15, bz + 8), endRodUp, 2);
        level.setBlock(new BlockPos(bx - 8, by + 16, bz + 8), redGlass, 2);

        // Roof RED sky beacon
        placeSkyBeacon(level, bx + 2, by + 6, bz + 10, redGlass);

        // 4. Main Launch Control Desk inside Observation Bunker (facing North window!)
        for (int dx = -4; dx <= 4; dx++) {
            BlockState desk = (dx == -2) ? red : (dx == 2 ? yellow : darkBrick);
            level.setBlock(new BlockPos(bx + dx, by + 1, bz + 4), desk, 2);
        }
        // Central Interactive Nuclear Launch Console (facing SOUTH toward player inside bunker)
        level.setBlock(new BlockPos(bx, by + 2, bz + 4), ModBlocks.NUKE_CONSOLE.get().defaultBlockState()
                .setValue(NukeConsoleBlock.FACING, Direction.SOUTH), 3);
        // Left: Instant Tsar Bomba Red Launch Button!
        level.setBlock(new BlockPos(bx - 2, by + 2, bz + 4), Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(ButtonBlock.FACE, AttachFace.FLOOR)
                .setValue(ButtonBlock.FACING, Direction.SOUTH), 3);
        // Right: Silo Blast Hatch Lever!
        level.setBlock(new BlockPos(bx + 2, by + 2, bz + 4), Blocks.LEVER.defaultBlockState()
                .setValue(LeverBlock.FACE, AttachFace.FLOOR)
                .setValue(LeverBlock.FACING, Direction.SOUTH), 3);
        // Flanking analog instrument gauges
        level.setBlock(new BlockPos(bx - 3, by + 2, bz + 4), Blocks.NOTE_BLOCK.defaultBlockState(), 2);
        level.setBlock(new BlockPos(bx - 1, by + 2, bz + 4), gold, 2);
        level.setBlock(new BlockPos(bx + 1, by + 2, bz + 4), gold, 2);
        level.setBlock(new BlockPos(bx + 3, by + 2, bz + 4), Blocks.REPEATER.defaultBlockState(), 3);

        // East bunker wall: 3x2 AlphaTvBlock surveillance screen (GMAN_SIGNAL)
        for (int dz = 6; dz <= 9; dz++) {
            for (int dy = 2; dy <= 4; dy++) {
                level.setBlock(new BlockPos(bx + 10, by + dy, bz + dz), black, 2);
            }
        }
        placeTvScreen(level, new BlockPos(bx + 10, by + 2, bz + 7), Direction.WEST, 3, 2, TvChannel.GMAN_SIGNAL);

        // West bunker wall: HEAL & BATTLE Alliance Command Terminals
        placeTerminal(level, new BlockPos(bx - 9, by + 2, bz + 7), Direction.EAST, TerminalRole.HEAL, darkBrick, lantern);
        placeTerminal(level, new BlockPos(bx - 9, by + 2, bz + 9), Direction.EAST, TerminalRole.BATTLE, darkBrick, gold);

        // 5. Abandoned Surface Props: Checkpoint barrier & Parked Soviet Military Fuel Truck!
        // Checkpoint booth & striped red/white boom barrier at South-East approach
        for (int dx = 4; dx <= 6; dx++) {
            for (int dz = 13; dz <= 15; dz++) {
                for (int dy = 1; dy <= 3; dy++) {
                    if (dx == 5 && dz == 14 && dy <= 2) {
                        level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), air, 2);
                    } else if (dy == 2 && dz == 15) {
                        level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), obsGlass, 2);
                    } else if (dy == 3) {
                        level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), red, 2);
                    } else {
                        level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), mossy, 2);
                    }
                }
            }
        }
        // Striped boom barrier arm
        for (int dx = -2; dx <= 3; dx++) {
            level.setBlock(new BlockPos(bx + dx, by + 2, bz + 15), (dx & 1) == 0 ? red : white, 2);
        }
        level.setBlock(new BlockPos(bx - 3, by + 1, bz + 15), yellow, 2);
        level.setBlock(new BlockPos(bx - 3, by + 2, bz + 15), black, 2);

        // Perimeter barbed-wire fencing along outer edges
        for (int dx = -15; dx <= 15; dx++) {
            if (Math.abs(dx) > 4) {
                level.setBlock(new BlockPos(bx + dx, by + 1, bz + 16), Blocks.OAK_FENCE.defaultBlockState(), 3);
                level.setBlock(new BlockPos(bx + dx, by + 2, bz + 16), ironBars, 3);
            }
            level.setBlock(new BlockPos(bx + dx, by + 1, bz - 12), Blocks.OAK_FENCE.defaultBlockState(), 3);
            level.setBlock(new BlockPos(bx + dx, by + 2, bz - 12), ironBars, 3);
        }

        // Parked Rusted Soviet Fuel Truck on West pad (dx:-15..-12, dz:+4..+9)
        for (int wz : new int[]{4, 8}) {
            level.setBlock(new BlockPos(bx - 15, by + 1, bz + wz), black, 2);
            level.setBlock(new BlockPos(bx - 13, by + 1, bz + wz), black, 2);
        }
        for (int dz = 4; dz <= 9; dz++) {
            for (int dx = -15; dx <= -13; dx++) {
                level.setBlock(new BlockPos(bx + dx, by + 2, bz + dz), dz <= 6 ? green : copper, 2);
            }
        }
        level.setBlock(new BlockPos(bx - 14, by + 3, bz + 5), obsGlass, 2);
        level.setBlock(new BlockPos(bx - 14, by + 3, bz + 6), green, 2);
        level.setBlock(new BlockPos(bx - 14, by + 3, bz + 7), red, 2);
        level.setBlock(new BlockPos(bx - 14, by + 3, bz + 8), green, 2);
        level.setBlock(new BlockPos(bx - 14, by + 2, bz + 3), lantern, 2);

        // Bunker rear door
        level.setBlock(new BlockPos(bx, by + 1, bz + 13),
                Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 3);
        level.setBlock(new BlockPos(bx, by + 2, bz + 13),
                Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);

        // 6. Non-duplicating NPC cast (Soviet Launch Officer + Checkpoint Guard)
        discardOldNpcs(level, bx, by, bz, 17, 22, 17);
        String key = LandmarkKind.SOVIET_SILO.id;
        spawnNpc(level, center, buildGen, key, bx - 4.5, by + 1.0, bz + 6.5, 2.3f, "soviet_officer", -45.0f,
                "§c★ ", true, "scientist_dnz", "scientist_toilet_3", "gman_1_0", "astro_duchess");
        spawnNpc(level, center, buildGen, key, bx + 5.0, by + 1.0, bz + 14.5, 2.1f, "soviet_guard", 165.0f,
                "§c", false, "police_toilet", "cameraman", "astro_interceptor");
    }

    /** Opens or closes the armored 5x5 blast hatch over the missile silo shaft. */
    public static void setSiloHatch(ServerLevel level, BlockPos baseCenter, boolean open) {
        int bx = baseCenter.getX(), by = baseCenter.getY(), sz = baseCenter.getZ() - 7;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState iron = Blocks.IRON_BLOCK.defaultBlockState();
        BlockState yellow = Blocks.YELLOW_CONCRETE.defaultBlockState();
        BlockState red = Blocks.RED_CONCRETE.defaultBlockState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockState b;
                if (open) {
                    b = air;
                } else {
                    if (dx == 0 && dz == 0) b = red;
                    else if (Math.abs(dx) == 2 || Math.abs(dz) == 2) b = yellow;
                    else b = iron;
                }
                level.setBlock(new BlockPos(bx + dx, by, sz + dz), b, 2);
            }
        }
        level.playSound(null, bx + 0.5, by + 1.0, sz + 0.5,
                open ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT,
                SoundSource.BLOCKS, 1.4f, 0.72f);
    }

    /** Toggles the silo hatch based on whether its center block is currently air. */
    public static boolean toggleSiloHatch(ServerLevel level, BlockPos baseCenter) {
        BlockPos check = new BlockPos(baseCenter.getX(), baseCenter.getY(), baseCenter.getZ() - 7);
        boolean currentlyOpen = level.getBlockState(check).isAir();
        setSiloHatch(level, baseCenter, !currentlyOpen);
        return !currentlyOpen;
    }

    /** Builds the 13-block tall Soviet ICBM sitting inside the silo shaft. */
    public static void buildSiloRocket(ServerLevel level, BlockPos baseCenter) {
        int bx = baseCenter.getX(), by = baseCenter.getY(), sz = baseCenter.getZ() - 7;
        BlockState magma = Blocks.MAGMA_BLOCK.defaultBlockState();
        BlockState black = Blocks.BLACK_CONCRETE.defaultBlockState();
        BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState();
        BlockState red = Blocks.RED_CONCRETE.defaultBlockState();
        BlockState iron = Blocks.IRON_BLOCK.defaultBlockState();
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState redstone = Blocks.REDSTONE_BLOCK.defaultBlockState();

        // Exhaust flame pad & engine bell
        level.setBlock(new BlockPos(bx, by - 12, sz), magma, 2);
        level.setBlock(new BlockPos(bx, by - 11, sz), black, 2);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            level.setBlock(new BlockPos(bx + d.getStepX(), by - 11, sz + d.getStepZ()), black, 2);
            level.setBlock(new BlockPos(bx + d.getStepX(), by - 10, sz + d.getStepZ()), iron, 2);
        }
        // Main fuselage rising up to by-1 (and tip peeking at by+1 when hatch opens)
        for (int dy = -10; dy <= -3; dy++) {
            BlockState seg = (dy == -6 || dy == -5) ? red : (dy % 2 == 0 ? white : iron);
            level.setBlock(new BlockPos(bx, by + dy, sz), seg, 2);
        }
        level.setBlock(new BlockPos(bx, by - 2, sz), gold, 2);
        level.setBlock(new BlockPos(bx, by - 1, sz), redstone, 2);
    }

    /** Clears the static block rocket from inside the silo shaft at liftoff. */
    public static void clearSiloRocket(ServerLevel level, BlockPos baseCenter) {
        int bx = baseCenter.getX(), by = baseCenter.getY(), sz = baseCenter.getZ() - 7;
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dy = -11; dy <= -1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= 1) {
                        level.setBlock(new BlockPos(bx + dx, by + dy, sz + dz), air, 2);
                    }
                }
            }
        }
    }
}
