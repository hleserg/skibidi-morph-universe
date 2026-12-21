package com.skibidicraft.gmanmorph.portal;

import com.skibidicraft.gmanmorph.block.AlphaTvBlock.TvChannel;
import com.skibidicraft.gmanmorph.block.CommandTerminalBlock.TerminalRole;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import static com.skibidicraft.gmanmorph.portal.SkibidiFactionBasesBuilder.*;

public final class SkibidiMemeLandmarksBuilder {
    private SkibidiMemeLandmarksBuilder() {}

    // --- 5. SAINT SKIBIDI CATHEDRAL (23x27x18 — Episode 10 Holy Toilet Meme!) ---
    public static void buildCathedral(ServerLevel level, BlockPos center, int buildGen) {
        int bx = center.getX(), by = center.getY(), bz = center.getZ();
        BlockState stoneBrick = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState chiseled = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        BlockState darkBrick = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState quartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState redWool = Blocks.RED_WOOL.defaultBlockState();
        BlockState yellowGlass = Blocks.YELLOW_STAINED_GLASS.defaultBlockState();
        BlockState whiteGlass = Blocks.WHITE_STAINED_GLASS.defaultBlockState();
        BlockState lightBlueGlass = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
        BlockState spruceStairs = Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        BlockState chainY = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);
        BlockState hangLantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        clearBox(level, bx, by, bz, -12, 12, 1, 22, -14, 15);

        // Foundation & red wool carpet aisle with gold trim
        for (int dx = -11; dx <= 11; dx++) {
            for (int dz = -13; dz <= 13; dz++) {
                fillFoundation(level, bx + dx, by - 1, bz + dz, by - 18, stoneBrick);
                BlockState floor;
                if (Math.abs(dx) <= 1 && dz >= -6 && dz <= 12) floor = redWool;
                else if (Math.abs(dx) == 2 && dz >= -6 && dz <= 12) floor = gold;
                else floor = ((dx + dz) % 2 == 0) ? stoneBrick : chiseled;
                level.setBlock(new BlockPos(bx + dx, by, bz + dz), floor, 2);
            }
        }

        // Nave walls with tall gothic stained-glass lancet windows
        for (int dx = -11; dx <= 11; dx++) {
            for (int dz = -13; dz <= 13; dz++) {
                if (Math.abs(dx) != 11 && Math.abs(dz) != 13) continue;
                boolean buttress = (Math.abs(dx) == 11 && Math.abs(dz) % 5 == 0) || (Math.abs(dx) == 11 && Math.abs(dz) == 13);
                for (int dy = 1; dy <= 14; dy++) {
                    BlockState w;
                    if (buttress || dy == 1 || dy == 14) w = chiseled;
                    else if (Math.abs(dx) == 11 && dy >= 4 && dy <= 10 && Math.abs(dz) % 5 != 0 && Math.abs(dz) < 10) {
                        w = (dy % 2 == 0) ? yellowGlass : lightBlueGlass;
                    } else w = stoneBrick;
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), w, 2);
                }
            }
        }

        // South entrance doorway (5x6) + giant colorful Stained-Glass Rose Window above!
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 1; dy <= 6; dy++) {
                level.setBlock(new BlockPos(bx + dx, by + dy, bz + 13), air, 2);
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = 7; dy <= 13; dy++) {
                double r = Math.hypot(dx, dy - 10.0);
                if (r <= 2.9) {
                    BlockState rose = (r <= 0.8) ? gold : (r <= 1.8 ? yellowGlass : ((dx + dy) % 2 == 0 ? whiteGlass : lightBlueGlass));
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + 13), rose, 2);
                }
            }
        }

        // Vaulted gabled roof + Twin front bell towers + YELLOW sky beacon
        for (int dz = -13; dz <= 13; dz++) {
            for (int dx = -11; dx <= 11; dx++) {
                int archY = 14 + Math.max(0, (5 - Math.abs(dx) / 2));
                level.setBlock(new BlockPos(bx + dx, by + archY, bz + dz), (Math.abs(dx) == 0 ? gold : stoneBrick), 2);
            }
        }
        for (int side : new int[]{-10, 10}) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int dy = 15; dy <= 19; dy++) {
                        boolean corner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                        level.setBlock(new BlockPos(bx + side + dx, by + dy, bz + 12 + dz),
                                (dy == 19 ? gold : (corner ? chiseled : (dy == 17 ? air : stoneBrick))), 2);
                    }
                }
            }
            level.setBlock(new BlockPos(bx + side, by + 17, bz + 12),
                    Blocks.BELL.defaultBlockState().setValue(BellBlock.FACING, Direction.SOUTH).setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR), 3);
        }
        placeSkyBeacon(level, bx, by + 15, bz, yellowGlass);

        // Hanging golden chandeliers along the nave
        for (int lz : new int[]{-4, 2, 8}) {
            for (int dy = 18; dy >= 13; dy--) level.setBlock(new BlockPos(bx, by + dy, bz + lz), chainY, 2);
            level.setBlock(new BlockPos(bx, by + 12, bz + lz), gold, 2);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                level.setBlock(new BlockPos(bx + d.getStepX(), by + 12, bz + lz + d.getStepZ()), gold, 2);
                level.setBlock(new BlockPos(bx + d.getStepX(), by + 11, bz + lz + d.getStepZ()), hangLantern, 2);
            }
        }

        // Rows of wooden church pews
        for (int pz : new int[]{-1, 2, 5}) {
            for (int dx = -8; dx <= -4; dx++) level.setBlock(new BlockPos(bx + dx, by + 1, bz + pz), spruceStairs, 3);
            for (int dx = 4; dx <= 8; dx++) level.setBlock(new BlockPos(bx + dx, by + 1, bz + pz), spruceStairs, 3);
        }

        // High Golden Altar (North end) + Monumental Golden Quartz Toilet Shrine + Bell & Flush Lever!
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -11; dz <= -6; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 1, bz + dz), gold, 2);
                if (dz <= -7 && Math.abs(dx) <= 4) {
                    level.setBlock(new BlockPos(bx + dx, by + 2, bz + dz), quartz, 2);
                }
            }
        }
        // Giant gold-trimmed shrine backdrop behind Holy Toilet
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = 3; dy <= 7; dy++) {
                level.setBlock(new BlockPos(bx + dx, by + dy, bz - 10), (Math.abs(dx) == 3 || dy == 7) ? gold : quartz, 2);
            }
        }
        level.setBlock(new BlockPos(bx, by + 8, bz - 10), seaLantern, 2);
        // Real clickable Altar Bell & "Flush the Altar!" Lever + glowing golden altar candles!
        level.setBlock(new BlockPos(bx - 3, by + 3, bz - 7),
                Blocks.BELL.defaultBlockState().setValue(BellBlock.FACING, Direction.SOUTH).setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR), 3);
        level.setBlock(new BlockPos(bx + 3, by + 3, bz - 7),
                Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.FACING, Direction.SOUTH), 3);
        BlockState holyCandles = Blocks.YELLOW_CANDLE.defaultBlockState()
                .setValue(CandleBlock.LIT, true)
                .setValue(CandleBlock.CANDLES, 4);
        for (int cx : new int[]{-5, 5}) {
            level.setBlock(new BlockPos(bx + cx, by + 2, bz - 6), holyCandles, 2);
        }
        for (int cx : new int[]{-4, 4}) {
            level.setBlock(new BlockPos(bx + cx, by + 3, bz - 9), holyCandles, 2);
        }
        for (int cz : new int[]{-3, 1, 5, 9}) {
            level.setBlock(new BlockPos(bx - 2, by + 1, bz + cz), holyCandles, 2);
            level.setBlock(new BlockPos(bx + 2, by + 1, bz + cz), holyCandles, 2);
        }

        // BATTLE & HEAL terminals neatly tucked in side alcoves
        placeTerminal(level, new BlockPos(bx - 9, by + 2, bz - 8), Direction.EAST, TerminalRole.BATTLE, darkBrick, gold);
        placeTerminal(level, new BlockPos(bx + 9, by + 2, bz - 8), Direction.WEST, TerminalRole.HEAL, darkBrick, seaLantern);

        // Non-duplicating NPC cast (Episode 10 meme!)
        discardOldNpcs(level, bx, by, bz, 13, 21, 15);
        String key = LandmarkKind.SKIBIDI_CATHEDRAL.id;
        spawnNpc(level, center, buildGen, key, bx + 0.5, by + 3.0, bz - 8.2, 5.8f, "holy_meme", 0.0f,
                "§e★ ", true, "holy_toilet", "angel_toilet", "gman_1_0", "titan_astro_duchess");
        // 4 worshiping Skibidi Toilets seated along the pews facing the altar (yaw=180)
        spawnNpc(level, center, buildGen, key, bx - 5.5, by + 1.0, bz + 0.2, 1.8f, "assistant", 180.0f,
                "§e", false, "skibidi_toilet", "big_toilet", "astro_interceptor");
        spawnNpc(level, center, buildGen, key, bx + 6.5, by + 1.0, bz + 0.2, 1.8f, "assistant", 180.0f,
                "§e", false, "skibidi_toilet", "big_toilet", "astro_interceptor");
        spawnNpc(level, center, buildGen, key, bx - 5.5, by + 1.0, bz + 3.2, 1.8f, "assistant", 180.0f,
                "§e", false, "skibidi_toilet", "big_toilet", "astro_interceptor");
        spawnNpc(level, center, buildGen, key, bx + 6.5, by + 1.0, bz + 3.2, 1.8f, "assistant", 180.0f,
                "§e", false, "skibidi_toilet", "big_toilet", "astro_interceptor");
        // 2 raiding Cameramen sneaking inside the South doorway!
        spawnNpc(level, center, buildGen, key, bx - 2.0, by + 1.0, bz + 9.5, 2.0f, "pov_camera", 180.0f,
                "§b", false, "plungerman", "cameraman", "astro_interceptor");
        spawnNpc(level, center, buildGen, key, bx + 3.0, by + 1.0, bz + 9.5, 2.0f, "pov_camera", 180.0f,
                "§b", false, "cameraman", "plungerman", "astro_interceptor");
    }

    // --- 6. EPISODE 1 MEME BATHROOM + SECRET AGENT GLITCH ROOM (19x21x11) ---
    public static void buildEp1Bathroom(ServerLevel level, BlockPos center, int buildGen) {
        int bx = center.getX(), by = center.getY(), bz = center.getZ();
        BlockState quartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState diorite = Blocks.POLISHED_DIORITE.defaultBlockState();
        BlockState andesite = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState lightBlue = Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState();
        BlockState blueGlass = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
        BlockState black = Blocks.BLACK_CONCRETE.defaultBlockState();
        BlockState emerald = Blocks.EMERALD_BLOCK.defaultBlockState();
        BlockState limeGlass = Blocks.LIME_STAINED_GLASS.defaultBlockState();
        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState endRodUp = Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP);
        BlockState air = Blocks.AIR.defaultBlockState();

        clearBox(level, bx, by, bz, -10, 10, 1, 16, -11, 11);

        // Foundation & checkered floors (Front = bright restroom, Back behind mirror = Secret Agent dark matrix)
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                fillFoundation(level, bx + dx, by - 1, bz + dz, by - 18, andesite);
                BlockState floor;
                if (dz <= -5) {
                    floor = ((dx + dz) % 3 == 0) ? emerald : black;
                } else {
                    floor = ((dx + dz) & 1) == 0 ? quartz : andesite;
                }
                level.setBlock(new BlockPos(bx + dx, by, bz + dz), floor, 2);
            }
        }

        // Exterior shell walls (dy=1..9)
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                if (Math.abs(dx) != 9 && Math.abs(dz) != 10) continue;
                boolean secretZone = dz <= -5;
                for (int dy = 1; dy <= 9; dy++) {
                    BlockState w;
                    if (secretZone) w = (dy == 5 ? emerald : black);
                    else w = (dy == 1 || dy == 4 || dy == 9) ? lightBlue : ((dy % 2 == 0) ? quartz : diorite);
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), w, 2);
                }
            }
        }
        // Roof + hidden LIME sky beacon
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 10, bz + dz), (dz <= -5 ? black : diorite), 2);
            }
        }
        placeSkyBeacon(level, bx, by + 10, bz - 7, limeGlass);

        // South entrance doorway (3x4) + bold pixel 'WC' sign above the door!
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 1; dy <= 4; dy++) level.setBlock(new BlockPos(bx + dx, by + dy, bz + 10), air, 2);
        }
        String[] wc = {
                "W.W.W..CCC",
                "W.W.W.C...",
                "W.W.W.C...",
                ".W.W...CCC"
        };
        for (int r = 0; r < wc.length; r++) {
            for (int c = 0; c < wc[r].length(); c++) {
                char ch = wc[r].charAt(c);
                BlockState b = (ch == 'W' || ch == 'C') ? seaLantern : lightBlue;
                level.setBlock(new BlockPos(bx - 5 + c, by + 9 - r, bz + 11), b, 2);
            }
        }

        // Partition wall separating Front Bathroom & Secret Agent Glitch Room (dz = -4)
        for (int dx = -8; dx <= 8; dx++) {
            for (int dy = 1; dy <= 9; dy++) {
                level.setBlock(new BlockPos(bx + dx, by + dy, bz - 4), (dy == 1 || dy == 4 ? lightBlue : quartz), 2);
            }
        }
        // Glowing bathroom mirror wall (dx:-5..+5, dy:3..5, dz:-3)
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = 3; dy <= 5; dy++) {
                level.setBlock(new BlockPos(bx + dx, by + dy, bz - 4), blueGlass, 2);
            }
        }
        // Sinks (water cauldrons + tripwire hook faucets) right under mirror!
        for (int sx : new int[]{-4, -2, 0, 2, 4}) {
            level.setBlock(new BlockPos(bx + sx, by + 1, bz - 3),
                    Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3), 2);
            level.setBlock(new BlockPos(bx + sx, by + 2, bz - 3),
                    Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.SOUTH), 3);
        }
        // Secret doorway tucked beside mirror (dx=+7, dz=-4) with dark oak door & glowing emerald floor sill!
        level.setBlock(new BlockPos(bx + 7, by, bz - 4), emerald, 2);
        level.setBlock(new BlockPos(bx + 7, by + 1, bz - 4),
                Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 3);
        level.setBlock(new BlockPos(bx + 7, by + 2, bz - 4),
                Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);

        // Front Bathroom overhead bright ceiling lights
        for (int lx : new int[]{-5, 0, 5}) {
            level.setBlock(new BlockPos(bx + lx, by + 9, bz + 1), seaLantern, 2);
            level.setBlock(new BlockPos(bx + lx, by + 9, bz + 6), seaLantern, 2);
        }

        // 3 Classic Bathroom Stalls along West wall (with mini toilets + toilet paper rolls!) + wide Center Meme Toilet!
        BlockState miniToilet = Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST);
        BlockState tpRoll = Blocks.WHITE_CANDLE.defaultBlockState()
                .setValue(CandleBlock.CANDLES, 1)
                .setValue(CandleBlock.LIT, false);
        for (int sz : new int[]{0, 3, 6}) {
            for (int dx = -8; dx <= -6; dx++) {
                for (int dy = 1; dy <= 3; dy++) {
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + sz), quartz, 2);
                }
            }
            level.setBlock(new BlockPos(bx - 5, by + 1, bz + sz + 1),
                    Blocks.BIRCH_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 3);
            level.setBlock(new BlockPos(bx - 5, by + 2, bz + sz + 1),
                    Blocks.BIRCH_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
            // Mini toilet + toilet paper roll shelf inside each stall
            level.setBlock(new BlockPos(bx - 8, by + 1, bz + sz + 1), miniToilet, 3);
            level.setBlock(new BlockPos(bx - 7, by + 1, bz + sz + 2), Blocks.QUARTZ_SLAB.defaultBlockState(), 2);
            level.setBlock(new BlockPos(bx - 7, by + 2, bz + sz + 2), tpRoll, 2);
        }
        // Iconic oversized white quartz Episode 1 Toilet base on East side
        level.setBlock(new BlockPos(bx + 5, by + 1, bz + 1), quartz, 2);
        level.setBlock(new BlockPos(bx + 6, by + 1, bz + 1), quartz, 2);
        level.setBlock(new BlockPos(bx + 6, by + 2, bz + 1), quartz, 2);
        level.setBlock(new BlockPos(bx + 5, by + 1, bz), quartz, 2);
        level.setBlock(new BlockPos(bx + 5, by + 1, bz + 2), quartz, 2);

        // --- SECRET AGENT / DAFUQ!?BOOM! GLITCH CHAMBER (dz:-10..-5) ---
        for (int px : new int[]{-7, 7}) {
            level.setBlock(new BlockPos(bx + px, by + 1, bz - 8), emerald, 2);
            level.setBlock(new BlockPos(bx + px, by + 2, bz - 8), endRodUp, 2);
            level.setBlock(new BlockPos(bx + px, by + 3, bz - 8), limeGlass, 2);
            level.setBlock(new BlockPos(bx + px, by + 4, bz - 8), endRodUp, 2);
        }
        // 3x2 AlphaTvBlock surveillance screen set to GMAN_SIGNAL
        placeTvScreen(level, new BlockPos(bx - 1, by + 3, bz - 9), Direction.SOUTH, 3, 2, TvChannel.GMAN_SIGNAL);
        // Secret Agent desk + 3 useful terminals
        placeTerminal(level, new BlockPos(bx - 4, by + 1, bz - 8), Direction.SOUTH, TerminalRole.HEAL, black, seaLantern);
        placeTerminal(level, new BlockPos(bx - 2, by + 1, bz - 8), Direction.SOUTH, TerminalRole.KIT, black, emerald);
        placeTerminal(level, new BlockPos(bx + 2, by + 1, bz - 8), Direction.SOUTH, TerminalRole.BATTLE, black, Blocks.GOLD_BLOCK.defaultBlockState());

        // Non-duplicating NPC cast (Ep.1 meme + Secret Agent!)
        discardOldNpcs(level, bx, by, bz, 11, 15, 12);
        String key = LandmarkKind.EP1_BATHROOM.id;
        spawnNpc(level, center, buildGen, key, bx + 5.0, by + 2.0, bz + 1.5, 2.4f, "ep1_skibidi", 45.0f,
                "§a★ ", true, "skibidi_toilet", "big_toilet", "astro_interceptor");
        spawnNpc(level, center, buildGen, key, bx + 1.0, by + 1.0, bz + 5.5, 2.0f, "pov_camera", 145.0f,
                "§b", false, "cameraman", "plungerman", "astro_interceptor");
        spawnNpc(level, center, buildGen, key, bx + 0.5, by + 1.0, bz - 7.0, 2.2f, "secret_agent", 0.0f,
                "§2★ ", true, "glitch_toilet", "tv_woman", "astro_duchess");
    }
}
