package com.skibidicraft.gmanmorph.portal;

import com.skibidicraft.gmanmorph.block.AlphaTvBlock;
import com.skibidicraft.gmanmorph.block.AlphaTvBlock.TvChannel;
import com.skibidicraft.gmanmorph.block.AlphaTvBlock.TvTile;
import com.skibidicraft.gmanmorph.block.CommandTerminalBlock;
import com.skibidicraft.gmanmorph.block.CommandTerminalBlock.TerminalRole;
import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.morph.CharacterDef;
import com.skibidicraft.gmanmorph.morph.CharacterRegistry;
import com.skibidicraft.gmanmorph.registry.ModBlocks;
import com.skibidicraft.gmanmorph.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class SkibidiFactionBasesBuilder {
    private SkibidiFactionBasesBuilder() {}

    // --- Shared structural helpers reused by SkibidiMemeLandmarksBuilder ---

    static void clearBox(ServerLevel level, int bx, int by, int bz,
                         int x1, int x2, int y1, int y2, int z1, int z2) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dx = x1; dx <= x2; dx++) {
            for (int dz = z1; dz <= z2; dz++) {
                for (int dy = y1; dy <= y2; dy++) {
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), air, 2);
                }
            }
        }
    }

    static void fillFoundation(ServerLevel level, int x, int startY, int z, int minY, BlockState block) {
        for (int y = startY; y >= minY; y--) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState existing = level.getBlockState(p);
            if (!existing.isAir() && existing.getFluidState().isEmpty() && y <= startY - 1) {
                break;
            }
            level.setBlock(p, block, 2);
        }
    }

    static void placeSkyBeacon(ServerLevel level, int bx, int baseY, int bz, BlockState glassLens) {
        BlockState iron = Blocks.IRON_BLOCK.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(new BlockPos(bx + dx, baseY, bz + dz), iron, 2);
            }
        }
        level.setBlock(new BlockPos(bx, baseY + 1, bz), Blocks.BEACON.defaultBlockState(), 2);
        level.setBlock(new BlockPos(bx, baseY + 2, bz), glassLens, 2);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 3; dy <= 10; dy++) {
                    level.setBlock(new BlockPos(bx + dx, baseY + dy, bz + dz), air, 2);
                }
            }
        }
    }

    static void placeTerminal(ServerLevel level, BlockPos pos, Direction facing, TerminalRole role,
                              BlockState plinth, BlockState accentLamp) {
        level.setBlock(pos.below(), plinth, 2);
        level.setBlock(pos, ModBlocks.COMMAND_TERMINAL.get().defaultBlockState()
                .setValue(CommandTerminalBlock.FACING, facing)
                .setValue(CommandTerminalBlock.ROLE, role), 3);
        level.setBlock(pos.relative(facing.getOpposite()).above(2), accentLamp, 2);
    }

    static void placeTvScreen(ServerLevel level, BlockPos bottomLeft, Direction facing,
                              int width, int height, TvChannel channel) {
        // Horizontal axis from viewer's left -> viewer's right when facing the screen
        Direction right = facing.getClockWise().getOpposite();
        if (facing == Direction.NORTH) right = Direction.WEST;
        else if (facing == Direction.SOUTH) right = Direction.EAST;
        else if (facing == Direction.EAST) right = Direction.NORTH;
        else if (facing == Direction.WEST) right = Direction.SOUTH;

        int cx = (width - 3) / 2;
        int cy = Math.max(0, (height - 2) / 2);

        for (int r = 0; r < height; r++) {
            for (int c = 0; c < width; c++) {
                TvTile tile = TvTile.PLAIN;
                if (width >= 3 && height >= 2 && c >= cx && c < cx + 3 && r >= cy && r < cy + 2) {
                    int tc = c - cx;
                    int tr = (cy + 1) - r; // top row = 0, bottom row = 1
                    tile = switch (tr * 3 + tc) {
                        case 0 -> TvTile.C00;
                        case 1 -> TvTile.C10;
                        case 2 -> TvTile.C20;
                        case 3 -> TvTile.C01;
                        case 4 -> TvTile.C11;
                        case 5 -> TvTile.C21;
                        default -> TvTile.PLAIN;
                    };
                }
                BlockPos p = bottomLeft.relative(right, c).above(r);
                BlockState tv = ModBlocks.ALPHA_TV_SCREEN.get().defaultBlockState()
                        .setValue(AlphaTvBlock.FACING, facing)
                        .setValue(AlphaTvBlock.CHANNEL, channel)
                        .setValue(AlphaTvBlock.TILE, tile);
                level.setBlock(p, tv, 3);
            }
        }
    }

    static void discardOldNpcs(ServerLevel level, int bx, int by, int bz, int halfX, int maxH, int halfZ) {
        for (Entity old : level.getEntitiesOfClass(BaseNpcEntity.class,
                new AABB(bx - halfX, by - 2, bz - halfZ, bx + halfX, by + maxH, bz + halfZ))) {
            old.discard();
        }
    }

    static CharacterDef firstAvailable(String... ids) {
        for (String id : ids) {
            CharacterDef d = CharacterRegistry.byIdOrNull(id);
            if (d != null && d.isAvailable()) return d;
        }
        return CharacterRegistry.byId("titan_astro_duchess");
    }

    static void spawnNpc(ServerLevel level, BlockPos baseCenter, int buildGen, String landmarkKey,
                         double x, double y, double z, float visualHeight, String role, float yaw,
                         String prefix, boolean alwaysShowName, String... preferredForms) {
        BaseNpcEntity npc = ModEntities.BASE_NPC.get().create(level);
        if (npc == null) return;
        CharacterDef def = firstAvailable(preferredForms);
        npc.setPos(x, y, z);
        npc.configure(def.id, visualHeight, role, yaw);
        npc.setBuildMeta(baseCenter, buildGen, landmarkKey);
        npc.setCustomName(Component.literal(prefix).append(def.displayName()));
        npc.setCustomNameVisible(alwaysShowName);
        level.addFreshEntity(npc);
    }

    // --- 1. CAMERA BASE (29x27x16 Auckland Islands Titan Repair Hangar) ---
    public static void buildCameraBase(ServerLevel level, BlockPos center, int buildGen) {
        int bx = center.getX(), by = center.getY(), bz = center.getZ();
        BlockState quartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState lightBlue = Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState();
        BlockState cyan = Blocks.CYAN_CONCRETE.defaultBlockState();
        BlockState deepslateBrick = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState darkBrick = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState iron = Blocks.IRON_BLOCK.defaultBlockState();
        BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState blueGlass = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
        BlockState ironBars = Blocks.IRON_BARS.defaultBlockState();
        BlockState andesite = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState black = Blocks.BLACK_CONCRETE.defaultBlockState();
        BlockState endRodDown = Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN);
        BlockState endRodUp = Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP);
        BlockState air = Blocks.AIR.defaultBlockState();

        clearBox(level, bx, by, bz, -15, 15, 1, 18, -14, 19);

        // Foundation & hangar floor with blue/white runway strips
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -13; dz <= 13; dz++) {
                fillFoundation(level, bx + dx, by - 1, bz + dz, by - 18, deepslateBrick);
                boolean ring = Math.hypot(dx, dz + 3.5) >= 4.3 && Math.hypot(dx, dz + 3.5) <= 5.4;
                boolean runway = Math.abs(dx) <= 1 && dz >= 3;
                BlockState floor;
                if (ring) floor = (Math.abs(dx + dz) % 2 == 0) ? lantern : cyan;
                else if (runway) floor = (dx == 0 && dz % 2 == 0) ? lantern : lightBlue;
                else if (Math.abs(dx) == 13 || Math.abs(dz) == 12) floor = darkBrick;
                else floor = ((dx + dz) % 4 == 0) ? quartz : andesite;
                level.setBlock(new BlockPos(bx + dx, by, bz + dz), floor, 2);
            }
        }
        // South landing apron + parked Mini Camera Dropship on East apron pad!
        for (int dx = -10; dx <= 11; dx++) {
            for (int dz = 14; dz <= 18; dz++) {
                fillFoundation(level, bx + dx, by - 1, bz + dz, by - 18, deepslateBrick);
                boolean padMark = (Math.abs(dx) == 5 && dz == 15) || ((dx == 6 || dx == 10) && (dz == 15 || dz == 18));
                level.setBlock(new BlockPos(bx + dx, by, bz + dz), padMark ? lantern : andesite, 2);
            }
        }
        // Parked Mini Camera Dropship (dx: +7..+10, dz: +15..+18, dy: 1..3)
        level.setBlock(new BlockPos(bx + 7, by + 1, bz + 15), ironBars, 3);
        level.setBlock(new BlockPos(bx + 9, by + 1, bz + 15), ironBars, 3);
        level.setBlock(new BlockPos(bx + 7, by + 1, bz + 17), ironBars, 3);
        level.setBlock(new BlockPos(bx + 9, by + 1, bz + 17), ironBars, 3);
        for (int dx = 7; dx <= 9; dx++) {
            for (int dz = 15; dz <= 17; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 2, bz + dz), (dx == 8 && dz == 17) ? blueGlass : iron, 2);
            }
        }
        level.setBlock(new BlockPos(bx + 6, by + 2, bz + 16), darkBrick, 2);
        level.setBlock(new BlockPos(bx + 10, by + 2, bz + 16), darkBrick, 2);
        level.setBlock(new BlockPos(bx + 8, by + 3, bz + 16), quartz, 2);
        level.setBlock(new BlockPos(bx + 8, by + 3, bz + 17), blueGlass, 2);
        level.setBlock(new BlockPos(bx + 8, by + 2, bz + 14), lantern, 2);
        level.setBlock(new BlockPos(bx + 6, by + 2, bz + 17), endRodUp, 2);
        level.setBlock(new BlockPos(bx + 10, by + 2, bz + 17), endRodUp, 2);

        // Walls (white quartz armored panels + cyan bands + deepslate corners)
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -13; dz <= 13; dz++) {
                if (Math.abs(dx) != 14 && Math.abs(dz) != 13) continue;
                boolean corner = Math.abs(dx) >= 13 && Math.abs(dz) >= 12;
                boolean rib = (Math.abs(dz) == 13 && Math.abs(dx) % 6 == 0)
                        || (Math.abs(dx) == 14 && Math.abs(dz) % 6 == 0);
                for (int dy = 1; dy <= 14; dy++) {
                    BlockState w;
                    if (corner || dy == 1 || dy == 14) w = deepslateBrick;
                    else if (dy == 5 || dy == 10) w = lightBlue;
                    else if (rib) w = darkBrick;
                    else if (dy >= 6 && dy <= 9 && (Math.abs(dx) == 14 || dz == -13) && Math.abs(dx) % 4 != 0) w = blueGlass;
                    else w = quartz;
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), w, 2);
                }
            }
        }

        // Huge 11x10 South Titan Hangar Gate
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = 1; dy <= 10; dy++) {
                level.setBlock(new BlockPos(bx + dx, by + dy, bz + 13), (dy == 10 ? ironBars : air), 3);
            }
        }
        // Camera lens crest above gate
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = 11; dy <= 13; dy++) {
                boolean rim = Math.abs(dx) == 3 || dy == 11 || dy == 13;
                level.setBlock(new BlockPos(bx + dx, by + dy, bz + 14),
                        rim ? black : (dx == 0 && dy == 12 ? lantern : lightBlue), 2);
            }
        }

        // Roof deck + LIGHT_BLUE sky beacon + radar dish + 4 laser turrets
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -13; dz <= 13; dz++) {
                boolean trim = Math.abs(dx) == 14 || Math.abs(dz) == 13 || dx == 0 || dz == 0;
                level.setBlock(new BlockPos(bx + dx, by + 15, bz + dz), trim ? deepslateBrick : andesite, 2);
            }
        }
        placeSkyBeacon(level, bx, by + 15, bz, blueGlass);
        // Radar dish tower
        for (int dy = 16; dy <= 19; dy++) level.setBlock(new BlockPos(bx - 9, by + dy, bz - 8), iron, 2);
        for (int rx = -11; rx <= -7; rx++) level.setBlock(new BlockPos(bx + rx, by + 20, bz - 8), quartz, 2);
        level.setBlock(new BlockPos(bx - 9, by + 21, bz - 8), lantern, 2);
        for (int[] c : new int[][]{{-12, -11}, {12, -11}, {-12, 11}, {12, 11}}) {
            level.setBlock(new BlockPos(bx + c[0], by + 16, bz + c[1]), darkBrick, 2);
            level.setBlock(new BlockPos(bx + c[0], by + 17, bz + c[1]), lightBlue, 2);
            level.setBlock(new BlockPos(bx + c[0], by + 18, bz + c[1]), endRodUp, 2);
        }

        // Central Titan Cameraman Gantry Repair Crane (dx:-5..+5, dz:-7..0)
        for (int side : new int[]{-5, 5}) {
            for (int pz : new int[]{-7, 0}) {
                for (int dy = 1; dy <= 12; dy++) {
                    level.setBlock(new BlockPos(bx + side, by + dy, bz + pz), (dy % 3 == 0 ? cyan : iron), 2);
                }
            }
            for (int dz = -7; dz <= 0; dz++) {
                level.setBlock(new BlockPos(bx + side, by + 12, bz + dz), iron, 2);
            }
        }
        for (int dx = -5; dx <= 5; dx++) {
            level.setBlock(new BlockPos(bx + dx, by + 12, bz - 7), iron, 2);
            level.setBlock(new BlockPos(bx + dx, by + 12, bz), iron, 2);
            if (dx == -3 || dx == 3) {
                level.setBlock(new BlockPos(bx + dx, by + 11, bz - 3), endRodDown, 2);
                level.setBlock(new BlockPos(bx + dx, by + 10, bz - 3), endRodDown, 2);
            }
        }
        // Overhead hangar lights
        for (int lx : new int[]{-9, 0, 9}) {
            for (int lz : new int[]{-8, 4, 9}) {
                level.setBlock(new BlockPos(bx + lx, by + 14, bz + lz), lantern, 2);
            }
        }

        // West medical/command console with 5 Alliance Command Terminals
        TerminalRole[] roles = {TerminalRole.HEAL, TerminalRole.KIT, TerminalRole.BATTLE, TerminalRole.INVASION, TerminalRole.DUMMY};
        int[] tzs = {-4, -2, 0, 2, 4};
        BlockState[] lamps = {lantern, Blocks.EMERALD_BLOCK.defaultBlockState(), Blocks.GOLD_BLOCK.defaultBlockState(),
                Blocks.REDSTONE_LAMP.defaultBlockState(), Blocks.AMETHYST_BLOCK.defaultBlockState()};
        for (int i = 0; i < roles.length; i++) {
            placeTerminal(level, new BlockPos(bx - 12, by + 2, bz + tzs[i]), Direction.EAST, roles[i], darkBrick, lamps[i]);
        }

        // East tactical briefing wall with 3x2 interactive AlphaTvBlock screen
        for (int dz = -3; dz <= 0; dz++) {
            for (int dy = 2; dy <= 5; dy++) {
                level.setBlock(new BlockPos(bx + 13, by + dy, bz + dz), black, 2);
            }
        }
        placeTvScreen(level, new BlockPos(bx + 13, by + 3, bz - 2), Direction.WEST, 3, 2, TvChannel.TITAN_CAM);

        // Non-duplicating NPC cast
        discardOldNpcs(level, bx, by, bz, 16, 18, 15);
        String key = LandmarkKind.CAMERA_BASE.id;
        spawnNpc(level, center, buildGen, key, bx + 0.5, by + 1.0, bz - 3.5, 9.2f, "titan_camera", 0.0f,
                "§b★ ", true, "titan_cameraman_2", "titan_cameraman_astro", "titan_cameraman_1", "titan_cameraman_dnz", "titan_astro_duchess");
        spawnNpc(level, center, buildGen, key, bx - 7.5, by + 1.0, bz - 1.5, 2.1f, "assistant", 45.0f,
                "§b", false, "plungerman", "cameraman", "astro_interceptor");
        spawnNpc(level, center, buildGen, key, bx + 8.5, by + 1.0, bz - 1.5, 2.0f, "assistant", -45.0f,
                "§b", false, "camera_woman", "cameraman", "astro_interceptor");
        spawnNpc(level, center, buildGen, key, bx - 8.5, by + 1.0, bz + 4.5, 2.1f, "assistant", 25.0f,
                "§b", false, "scientist_cameraman", "cameraman", "astro_interceptor");
        spawnNpc(level, center, buildGen, key, bx + 8.5, by + 1.0, bz + 4.5, 2.1f, "assistant", -25.0f,
                "§b", false, "engineer_cameraman", "cameraman", "astro_interceptor");
    }

    // --- 2. TV BASE (29x27x17 Megalophobic Underground TV Men Sanctuary) ---
    public static void buildTvBase(ServerLevel level, BlockPos center, int buildGen) {
        int bx = center.getX(), by = center.getY(), bz = center.getZ();
        BlockState tile = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState obs = Blocks.OBSIDIAN.defaultBlockState();
        BlockState cryObs = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        BlockState purple = Blocks.PURPLE_CONCRETE.defaultBlockState();
        BlockState purpleGlass = Blocks.PURPLE_STAINED_GLASS.defaultBlockState();
        BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState();
        BlockState black = Blocks.BLACK_CONCRETE.defaultBlockState();
        BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState ironBars = Blocks.IRON_BARS.defaultBlockState();
        BlockState endRodUp = Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP);
        BlockState endRodDown = Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN);
        BlockState air = Blocks.AIR.defaultBlockState();

        clearBox(level, bx, by, bz, -15, 15, 1, 19, -14, 16);

        // Foundation & dark metallic floor + glowing Purple Teleport Warp Pad in South atrium
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -13; dz <= 13; dz++) {
                fillFoundation(level, bx + dx, by - 1, bz + dz, by - 18, obs);
                double padDist = Math.hypot(dx, dz - 5.5);
                BlockState floor;
                if (padDist <= 1.6) floor = lantern;
                else if (padDist <= 3.0) floor = amethyst;
                else if (padDist <= 4.1) floor = cryObs;
                else if (Math.abs(dx) <= 2 && dz < 2) floor = purple;
                else floor = ((dx + dz) % 3 == 0) ? obs : tile;
                level.setBlock(new BlockPos(bx + dx, by, bz + dz), floor, 2);
            }
        }
        // Warp pad pylons + glowing purple power conduits linking warp pad to Titan TV dock!
        for (int[] pp : new int[][]{{-4, 3}, {4, 3}, {-4, 8}, {4, 8}}) {
            level.setBlock(new BlockPos(bx + pp[0], by + 1, bz + pp[1]), cryObs, 2);
            level.setBlock(new BlockPos(bx + pp[0], by + 2, bz + pp[1]), endRodUp, 2);
        }
        for (int dz = -8; dz <= 1; dz++) {
            level.setBlock(new BlockPos(bx, by - 1, bz + dz), lantern, 2);
            level.setBlock(new BlockPos(bx, by, bz + dz), (dz % 2 == 0) ? purpleGlass : amethyst, 2);
            level.setBlock(new BlockPos(bx - 1, by, bz + dz), cryObs, 2);
            level.setBlock(new BlockPos(bx + 1, by, bz + dz), cryObs, 2);
        }

        // Walls with vertical black steel I-beams
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -13; dz <= 13; dz++) {
                if (Math.abs(dx) != 14 && Math.abs(dz) != 13) continue;
                boolean beam = Math.abs(dx) % 5 == 0 || Math.abs(dz) % 5 == 0;
                for (int dy = 1; dy <= 15; dy++) {
                    BlockState w = (beam || dy == 1 || dy == 15) ? obs : (dy == 8 ? purple : tile);
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), w, 2);
                }
            }
        }
        // South portal arch entrance
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = 1; dy <= 10; dy++) {
                level.setBlock(new BlockPos(bx + dx, by + dy, bz + 13), (dy == 10 ? cryObs : air), 2);
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            level.setBlock(new BlockPos(bx + dx, by + 12, bz + 14), (Math.abs(dx) == 3 ? cryObs : purpleGlass), 2);
        }

        // Roof + PURPLE sky beacon
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -13; dz <= 13; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 16, bz + dz),
                        (Math.abs(dx) == 14 || Math.abs(dz) == 13 || dx == 0) ? obs : tile, 2);
            }
        }
        placeSkyBeacon(level, bx, by + 16, bz, purpleGlass);

        // Elevated East & West catwalks with iron_bars railings
        for (int dz = -11; dz <= 9; dz++) {
            for (int dx : new int[]{-13, -12, -11, 11, 12, 13}) {
                level.setBlock(new BlockPos(bx + dx, by + 7, bz + dz), tile, 2);
            }
            level.setBlock(new BlockPos(bx - 11, by + 8, bz + dz), ironBars, 3);
            level.setBlock(new BlockPos(bx + 11, by + 8, bz + dz), ironBars, 3);
        }
        // Purple holding dock reactor pillars behind Titan TV Man
        for (int side : new int[]{-5, 5}) {
            for (int dy = 1; dy <= 13; dy++) {
                level.setBlock(new BlockPos(bx + side, by + dy, bz - 9), (dy % 2 == 0 ? amethyst : cryObs), 2);
            }
        }
        // Hanging vertical TV lamps
        for (int lx : new int[]{-7, 0, 7}) {
            for (int lz : new int[]{-5, 5}) {
                level.setBlock(new BlockPos(bx + lx, by + 15, bz + lz), endRodDown, 2);
                level.setBlock(new BlockPos(bx + lx, by + 14, bz + lz), purpleGlass, 2);
            }
        }

        // Signature Walls of Interactive Animated TVs!
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = 9; dy <= 13; dy++) {
                level.setBlock(new BlockPos(bx + dx, by + dy, bz - 12), black, 2);
            }
        }
        placeTvScreen(level, new BlockPos(bx - 2, by + 10, bz - 12), Direction.SOUTH, 5, 3, TvChannel.GMAN_SIGNAL);
        placeTvScreen(level, new BlockPos(bx - 13, by + 9, bz - 1), Direction.EAST, 3, 2, TvChannel.STATIC);
        placeTvScreen(level, new BlockPos(bx + 13, by + 9, bz + 1), Direction.WEST, 3, 2, TvChannel.TITAN_CAM);

        // 5 Command Terminals along lower West deck
        TerminalRole[] roles = {TerminalRole.BATTLE, TerminalRole.INVASION, TerminalRole.KIT, TerminalRole.HEAL, TerminalRole.DUMMY};
        int[] tzs = {-4, -2, 0, 2, 4};
        BlockState[] lamps = {Blocks.GOLD_BLOCK.defaultBlockState(), Blocks.REDSTONE_LAMP.defaultBlockState(),
                Blocks.EMERALD_BLOCK.defaultBlockState(), lantern, amethyst};
        for (int i = 0; i < roles.length; i++) {
            placeTerminal(level, new BlockPos(bx - 12, by + 2, bz + tzs[i]), Direction.EAST, roles[i], obs, lamps[i]);
        }

        // Non-duplicating NPC cast
        discardOldNpcs(level, bx, by, bz, 16, 19, 15);
        String key = LandmarkKind.TV_BASE.id;
        spawnNpc(level, center, buildGen, key, bx + 0.5, by + 1.0, bz - 4.5, 9.5f, "titan_tv", 0.0f,
                "§d★ ", true, "titan_tvman_3", "titan_tvman_2", "titan_tvman_1", "infected_titan_tv", "titan_astro_duchess");
        spawnNpc(level, center, buildGen, key, bx - 5.5, by + 1.0, bz + 2.5, 2.2f, "assistant", 30.0f,
                "§d", false, "tv_woman", "tvman", "astro_duchess");
        spawnNpc(level, center, buildGen, key, bx + 6.0, by + 1.0, bz + 1.5, 3.8f, "assistant", -35.0f,
                "§d", false, "polycephaly_3", "large_tvman", "tvman", "astro_duchess");
        spawnNpc(level, center, buildGen, key, bx - 6.0, by + 1.0, bz + 7.5, 2.1f, "assistant", 40.0f,
                "§d", false, "tvman", "astro_interceptor");
        spawnNpc(level, center, buildGen, key, bx + 6.5, by + 1.0, bz + 7.5, 2.1f, "assistant", -40.0f,
                "§d", false, "tvman", "astro_interceptor");
    }

    // --- 3. SPEAKER BASE (27x25x16 Crimson Sonic Rave Stronghold) ---
    public static void buildSpeakerBase(ServerLevel level, BlockPos center, int buildGen) {
        int bx = center.getX(), by = center.getY(), bz = center.getZ();
        BlockState black = Blocks.BLACK_CONCRETE.defaultBlockState();
        BlockState darkBrick = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState red = Blocks.RED_CONCRETE.defaultBlockState();
        BlockState redGlass = Blocks.RED_STAINED_GLASS.defaultBlockState();
        BlockState redstone = Blocks.REDSTONE_BLOCK.defaultBlockState();
        BlockState noteBlock = Blocks.NOTE_BLOCK.defaultBlockState();
        BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        clearBox(level, bx, by, bz, -14, 14, 1, 18, -13, 15);

        // Foundation & crimson-black rave arena floor
        for (int dx = -13; dx <= 13; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                fillFoundation(level, bx + dx, by - 1, bz + dz, by - 18, darkBrick);
                boolean checker = ((dx + dz) & 1) == 0;
                boolean border = Math.abs(dx) == 12 || Math.abs(dz) == 11;
                BlockState floor = border ? red : (checker ? darkBrick : black);
                if (Math.abs(dx) <= 6 && dz >= -1 && dz <= 7 && (dx % 4 == 0 && dz % 4 == 0)) {
                    level.setBlock(new BlockPos(bx + dx, by - 1, bz + dz), redstone, 2);
                    floor = redGlass;
                }
                level.setBlock(new BlockPos(bx + dx, by, bz + dz), floor, 2);
            }
        }
        // Raised DJ / Titan stage (North center)
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -9; dz <= -2; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 1, bz + dz), (Math.abs(dx) == 6 || dz == -2) ? red : black, 2);
            }
        }
        // Playable DJ mixing deck (Note blocks + Jukebox) + glowing disco floor lamps!
        level.setBlock(new BlockPos(bx, by + 2, bz + 1), Blocks.JUKEBOX.defaultBlockState(), 2);
        for (int dx : new int[]{-2, -1, 1, 2}) {
            level.setBlock(new BlockPos(bx + dx, by + 2, bz + 1), noteBlock, 2);
        }
        BlockState[] discoGlass = {
                redGlass,
                Blocks.MAGENTA_STAINED_GLASS.defaultBlockState(),
                Blocks.YELLOW_STAINED_GLASS.defaultBlockState(),
                Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState()
        };
        for (int dx = -4; dx <= 4; dx += 2) {
            for (int dz = 3; dz <= 7; dz += 2) {
                level.setBlock(new BlockPos(bx + dx, by - 1, bz + dz), lantern, 2);
                level.setBlock(new BlockPos(bx + dx, by, bz + dz), discoGlass[Math.abs(dx + dz) % discoGlass.length], 2);
            }
        }
        for (int sx : new int[]{-9, 9}) {
            level.setBlock(new BlockPos(bx + sx, by + 1, bz + 9), redstone, 2);
            level.setBlock(new BlockPos(bx + sx, by + 2, bz + 9), noteBlock, 2);
            level.setBlock(new BlockPos(bx + sx, by + 3, bz + 9),
                    Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP), 2);
        }

        // Walls
        for (int dx = -13; dx <= 13; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                if (Math.abs(dx) != 13 && Math.abs(dz) != 12) continue;
                for (int dy = 1; dy <= 14; dy++) {
                    BlockState w = (dy == 1 || dy == 14) ? darkBrick : ((dy == 6 || dy == 10) ? red : black);
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), w, 2);
                }
            }
        }
        // Huge 9x9 South crimson gate
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = 1; dy <= 9; dy++) {
                level.setBlock(new BlockPos(bx + dx, by + dy, bz + 12), air, 2);
            }
        }
        for (int dx = -5; dx <= 5; dx++) level.setBlock(new BlockPos(bx + dx, by + 10, bz + 12), red, 2);
        for (int dy = 1; dy <= 10; dy++) {
            level.setBlock(new BlockPos(bx - 5, by + dy, bz + 12), red, 2);
            level.setBlock(new BlockPos(bx + 5, by + dy, bz + 12), red, 2);
        }

        // Massive 5x5 Wall-Mounted Subwoofer Arrays on East & West walls!
        for (int side : new int[]{-12, 12}) {
            for (int scz : new int[]{-5, 4}) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = -2; dy <= 2; dy++) {
                        int dMax = Math.max(Math.abs(dz), Math.abs(dy));
                        BlockState sb;
                        if (dMax == 0) sb = redGlass;
                        else if (dMax == 1) sb = (Math.abs(dz) + Math.abs(dy) == 1) ? redstone : red;
                        else sb = noteBlock;
                        level.setBlock(new BlockPos(bx + side, by + 6 + dy, bz + scz + dz), sb, 2);
                    }
                }
            }
        }

        // Roof + RED sky beacon
        for (int dx = -13; dx <= 13; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 15, bz + dz),
                        (Math.abs(dx) == 13 || Math.abs(dz) == 12 || dz == 0) ? red : darkBrick, 2);
            }
        }
        placeSkyBeacon(level, bx, by + 15, bz, redGlass);
        for (int lx : new int[]{-8, 0, 8}) {
            level.setBlock(new BlockPos(bx + lx, by + 14, bz - 6), lantern, 2);
            level.setBlock(new BlockPos(bx + lx, by + 14, bz + 6), lantern, 2);
        }

        // 5 Command Terminals along North wall behind stage
        TerminalRole[] roles = {TerminalRole.INVASION, TerminalRole.BATTLE, TerminalRole.KIT, TerminalRole.HEAL, TerminalRole.DUMMY};
        int[] txs = {-4, -2, 0, 2, 4};
        BlockState[] lamps = {redstone, Blocks.GOLD_BLOCK.defaultBlockState(),
                Blocks.EMERALD_BLOCK.defaultBlockState(), lantern, Blocks.AMETHYST_BLOCK.defaultBlockState()};
        for (int i = 0; i < roles.length; i++) {
            placeTerminal(level, new BlockPos(bx + txs[i], by + 2, bz - 10), Direction.SOUTH, roles[i], darkBrick, lamps[i]);
        }

        // Non-duplicating NPC cast
        discardOldNpcs(level, bx, by, bz, 15, 18, 14);
        String key = LandmarkKind.SPEAKER_BASE.id;
        spawnNpc(level, center, buildGen, key, bx + 0.5, by + 2.0, bz - 4.5, 9.0f, "titan_speaker", 0.0f,
                "§c★ ", true, "titan_speakerman_2", "titan_speakerman_1", "titan_speakerman_craft", "titan_astro_duchess");
        spawnNpc(level, center, buildGen, key, bx - 4.5, by + 2.0, bz - 5.5, 2.2f, "assistant", 25.0f,
                "§c", false, "dark_speakerman", "speakerman", "astro_interceptor");
        spawnNpc(level, center, buildGen, key, bx + 5.0, by + 2.0, bz - 5.5, 2.1f, "assistant", -25.0f,
                "§c", false, "speaker_woman", "speakerman", "astro_interceptor");
        spawnNpc(level, center, buildGen, key, bx - 7.5, by + 1.0, bz + 4.5, 3.5f, "assistant", 45.0f,
                "§c", false, "large_speakerman", "speakerman", "astro_interceptor");
        spawnNpc(level, center, buildGen, key, bx + 8.0, by + 1.0, bz + 4.5, 3.2f, "assistant", -45.0f,
                "§c", false, "strider_speaker", "speakerman", "astro_interceptor");
    }

    // --- 4. ASTRO CITADEL (29x29x19 Imperial Astro Warp Dock) ---
    public static void buildAstroCitadel(ServerLevel level, BlockPos center, int buildGen) {
        int bx = center.getX(), by = center.getY(), bz = center.getZ();
        BlockState darkBrick = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState gilded = Blocks.GILDED_BLACKSTONE.defaultBlockState();
        BlockState redNether = Blocks.RED_NETHER_BRICKS.defaultBlockState();
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState orangeGlass = Blocks.ORANGE_STAINED_GLASS.defaultBlockState();
        BlockState shroomlight = Blocks.SHROOMLIGHT.defaultBlockState();
        BlockState magma = Blocks.MAGMA_BLOCK.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        clearBox(level, bx, by, bz, -15, 15, 1, 21, -15, 16);

        // Foundation & octagonal warp deck + Orbital Beam Core Pit in center
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > 22) continue;
                fillFoundation(level, bx + dx, by - 1, bz + dz, by - 18, darkBrick);
                double r = Math.hypot(dx, dz);
                BlockState floor;
                if (r <= 1.5) {
                    level.setBlock(new BlockPos(bx + dx, by - 1, bz + dz), shroomlight, 2);
                    floor = orangeGlass;
                } else if (r <= 2.6) {
                    floor = magma;
                } else if (r <= 3.6) {
                    floor = gold;
                } else {
                    floor = ((dx + dz) % 4 == 0) ? gilded : darkBrick;
                }
                level.setBlock(new BlockPos(bx + dx, by, bz + dz), floor, 2);
            }
        }
        // Elevated Imperial Dais (North side)
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -10; dz <= -4; dz++) {
                if (Math.abs(dx) + Math.abs(dz + 7) <= 10) {
                    level.setBlock(new BlockPos(bx + dx, by + 1, bz + dz), (Math.abs(dx) == 8 || dz == -4) ? gold : redNether, 2);
                }
            }
        }

        // Octagonal towering fortress walls
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                int man = Math.abs(dx) + Math.abs(dz);
                boolean wall = (Math.abs(dx) == 14 || Math.abs(dz) == 14) && man <= 22 || man == 22;
                if (!wall) continue;
                for (int dy = 1; dy <= 16; dy++) {
                    BlockState w;
                    if (dy == 1 || dy == 16) w = redNether;
                    else if (dy == 6 || dy == 12) w = gold;
                    else if (dy >= 7 && dy <= 11 && (dx + dz) % 4 == 0) w = orangeGlass;
                    else w = (dy % 3 == 0) ? gilded : darkBrick;
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), w, 2);
                }
            }
        }
        // Grand South Warp Gate
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = 1; dy <= 10; dy++) {
                level.setBlock(new BlockPos(bx + dx, by + dy, bz + 14), air, 2);
            }
        }
        for (int dx = -5; dx <= 5; dx++) level.setBlock(new BlockPos(bx + dx, by + 11, bz + 14), gold, 2);

        // Suspended floating golden-orange Warp Ring Halo at dy=12!
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                double r = Math.hypot(dx, dz);
                if (r >= 6.0 && r <= 7.8) {
                    BlockState halo = (r >= 6.6 && r <= 7.2) ? shroomlight : ((Math.abs(dx + dz) % 2 == 0) ? gold : orangeGlass);
                    level.setBlock(new BlockPos(bx + dx, by + 12, bz + dz), halo, 2);
                }
            }
        }

        // Roof deck + ORANGE sky beacon
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > 22) continue;
                level.setBlock(new BlockPos(bx + dx, by + 17, bz + dz),
                        (Math.abs(dx) == 0 || Math.abs(dz) == 0) ? gold : darkBrick, 2);
            }
        }
        placeSkyBeacon(level, bx, by + 17, bz, orangeGlass);

        // 5 Command Terminals along Imperial Dais
        TerminalRole[] roles = {TerminalRole.INVASION, TerminalRole.BATTLE, TerminalRole.KIT, TerminalRole.HEAL, TerminalRole.DUMMY};
        int[] txs = {-4, -2, 0, 2, 4};
        BlockState[] lamps = {shroomlight, gold, Blocks.EMERALD_BLOCK.defaultBlockState(),
                Blocks.SEA_LANTERN.defaultBlockState(), Blocks.AMETHYST_BLOCK.defaultBlockState()};
        for (int i = 0; i < roles.length; i++) {
            placeTerminal(level, new BlockPos(bx + txs[i], by + 2, bz - 9), Direction.SOUTH, roles[i], darkBrick, lamps[i]);
        }

        // Non-duplicating NPC cast (all custom Astro bosses work 100% standalone!)
        discardOldNpcs(level, bx, by, bz, 16, 20, 16);
        String key = LandmarkKind.ASTRO_CITADEL.id;
        spawnNpc(level, center, buildGen, key, bx - 4.5, by + 2.0, bz - 5.5, 7.4f, "astro_boss", 15.0f,
                "§c★ ", true, "titan_astro_duchess", "astro_duchess");
        spawnNpc(level, center, buildGen, key, bx + 5.5, by + 2.0, bz - 5.5, 8.2f, "astro_boss", -15.0f,
                "§6★ ", true, "astro_juggernaut", "astro_mothership", "titan_astro_duchess");
        spawnNpc(level, center, buildGen, key, bx - 8.0, by + 1.0, bz + 2.0, 6.2f, "astro_boss", 50.0f,
                "§6", false, "astro_detainer", "astro_obliterator");
        spawnNpc(level, center, buildGen, key, bx + 8.5, by + 1.0, bz + 2.0, 4.5f, "astro_boss", -50.0f,
                "§6", false, "astro_carrier");
        spawnNpc(level, center, buildGen, key, bx - 6.0, by + 1.0, bz + 8.0, 2.8f, "assistant", 30.0f,
                "§6", false, "astro_interceptor");
        spawnNpc(level, center, buildGen, key, bx + 6.5, by + 1.0, bz + 8.0, 2.8f, "assistant", -30.0f,
                "§6", false, "astro_interceptor");
    }
}
