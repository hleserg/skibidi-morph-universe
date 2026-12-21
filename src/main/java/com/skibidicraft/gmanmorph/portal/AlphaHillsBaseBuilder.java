package com.skibidicraft.gmanmorph.portal;

import com.skibidicraft.gmanmorph.block.AlphaTvBlock;
import com.skibidicraft.gmanmorph.block.AlphaTvBlock.TvChannel;
import com.skibidicraft.gmanmorph.block.AlphaTvBlock.TvTile;
import com.skibidicraft.gmanmorph.block.CommandTerminalBlock;
import com.skibidicraft.gmanmorph.block.CommandTerminalBlock.TerminalRole;
import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.morph.CharacterDef;
import com.skibidicraft.gmanmorph.morph.CharacterRegistry;
import com.skibidicraft.gmanmorph.morph.GManSounds;
import com.skibidicraft.gmanmorph.morph.MorphManager;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import com.skibidicraft.gmanmorph.registry.ModBlocks;
import com.skibidicraft.gmanmorph.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AlphaHillsBaseBuilder {
    public static final int ALPHA_VERSION = 1;

    private AlphaHillsBaseBuilder() {}

    /**
     * Builds the massive Alpha Hills Base (31x29x15 armored bunker + secret back Scientist lab),
     * featuring a 7x4 interactive animated wall TV, upper Scientist balcony, stepped prismarine
     * anvil mound, smooth-quartz console deck with 5 Command Terminals, roof lime beacon & antenna,
     * and stationary interactive GeckoLib BaseNpcEntity cast (G-Man, Scientist, Assistants, Spider, Parasite).
     */
    public static void buildBase(ServerLevel level, BlockPos baseCenter) {
        buildBase(level, baseCenter, 0);
    }

    public static void buildBase(ServerLevel level, BlockPos baseCenter, int buildGen) {
        int bx = baseCenter.getX();
        int by = baseCenter.getY();
        int bz = baseCenter.getZ();

        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState stoneBrick = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState crackedBrick = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        BlockState chiseledBrick = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
        BlockState deepslateBrick = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState polishedDeepslate = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState deepslateTile = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState darkBrick = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState polishedAndesite = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState quartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState quartzSlab = Blocks.QUARTZ_SLAB.defaultBlockState();
        BlockState prismarine = Blocks.PRISMARINE_BRICKS.defaultBlockState();
        BlockState blackConcrete = Blocks.BLACK_CONCRETE.defaultBlockState();
        BlockState yellowConcrete = Blocks.YELLOW_CONCRETE.defaultBlockState();
        BlockState limeConcrete = Blocks.LIME_CONCRETE.defaultBlockState();
        BlockState limeGlass = Blocks.LIME_STAINED_GLASS.defaultBlockState();
        BlockState grayGlass = Blocks.GRAY_STAINED_GLASS.defaultBlockState();
        BlockState ironBars = Blocks.IRON_BARS.defaultBlockState();
        BlockState ironBlock = Blocks.IRON_BLOCK.defaultBlockState();
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState netherFence = Blocks.NETHER_BRICK_FENCE.defaultBlockState();
        BlockState darkOakFence = Blocks.DARK_OAK_FENCE.defaultBlockState();
        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState endRodDown = Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN);
        BlockState endRodUp = Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP);
        BlockState lampShade = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP);
        BlockState consolePanel = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.BOTTOM);

        // 1. Clear interior & approach footprint cleanly
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -15; dz <= 15; dz++) {
                for (int dy = 1; dy <= 16; dy++) {
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), air, 2);
                }
            }
        }
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -22; dz <= -15; dz++) {
                for (int dy = 7; dy <= 15; dy++) {
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), air, 2);
                }
            }
        }
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = 15; dz <= 18; dz++) {
                for (int dy = 1; dy <= 15; dy++) {
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), air, 2);
                }
            }
        }
        // Clear beacon sky beam column & antenna airspace so combat rubble never blocks them
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 17; dy <= 24; dy++) {
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), air, 2);
                }
            }
        }
        for (int dx = 9; dx <= 11; dx++) {
            for (int dz = -11; dz <= -9; dz++) {
                for (int dy = 15; dy <= 24; dy++) {
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), air, 2);
                }
            }
        }

        // 2. Solid foundation down to natural terrain + main floor pit
        for (int dx = -15; dx <= 15; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                fillFoundation(level, bx + dx, by - 1, bz + dz, by - 18, deepslateBrick);
                boolean inCenterCrest = Math.abs(dx) <= 2 && Math.abs(dz - 1) <= 2;
                boolean edgeCornerGlow = (Math.abs(dx) == 5 && Math.abs(dz) == 5);
                BlockState floor;
                if (edgeCornerGlow) {
                    level.setBlock(new BlockPos(bx + dx, by - 1, bz + dz), seaLantern, 2);
                    floor = grayGlass;
                } else if (inCenterCrest && (Math.abs(dx) == 2 || Math.abs(dz - 1) == 2)) {
                    floor = ((dx + dz) % 2 == 0) ? limeConcrete : gold;
                } else if ((dx + dz) % 3 == 0 && Math.abs(dx) < 14 && Math.abs(dz) < 13) {
                    floor = chiseledBrick;
                } else {
                    floor = polishedAndesite;
                }
                level.setBlock(new BlockPos(bx + dx, by, bz + dz), floor, 2);
            }
        }
        // Foundation under South apron
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = 15; dz <= 18; dz++) {
                fillFoundation(level, bx + dx, by - 1, bz + dz, by - 18, deepslateBrick);
                boolean strip = Math.abs(dx) == 4 && (dz == 16 || dz == 18);
                boolean hazard = dz == 15 && Math.abs(dx) <= 5;
                BlockState apron = strip ? seaLantern
                        : (hazard ? ((dx & 1) == 0 ? yellowConcrete : blackConcrete) : polishedAndesite);
                level.setBlock(new BlockPos(bx + dx, by, bz + dz), apron, 2);
            }
        }
        // Foundation under Secret Back Scientist Lab
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -21; dz <= -15; dz++) {
                fillFoundation(level, bx + dx, by + 6, bz + dz, by - 18, deepslateBrick);
            }
        }

        // 3. Exterior armored bunker walls (dx=+-15, dz=+-14, dy=1..14) + interior pilasters
        for (int dx = -15; dx <= 15; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                boolean isWall = Math.abs(dx) == 15 || Math.abs(dz) == 14;
                if (!isWall) continue;
                boolean corner = Math.abs(dx) >= 14 && Math.abs(dz) >= 13;
                boolean rib = (Math.abs(dz) == 14 && (dx == -10 || dx == -5 || dx == 5 || dx == 10))
                        || (Math.abs(dx) == 15 && (dz == -8 || dz == -2 || dz == 4 || dz == 10));
                for (int dy = 1; dy <= 14; dy++) {
                    BlockState wall = (corner || dy == 1 || dy == 14) ? deepslateBrick
                            : (rib ? polishedDeepslate : weatheredBrick(dx, dy, dz, stoneBrick, crackedBrick));
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), wall, 2);
                }
            }
        }

        // Grand 9x9 South entrance arch (dx:-4..+4, dy:1..9, dz=+14)
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = 1; dy <= 10; dy++) {
                if (Math.abs(dx) <= 4 && dy <= 8) {
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + 14), air, 2);
                } else if (Math.abs(dx) <= 4 && dy == 9) {
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + 14), ironBars, 3);
                } else {
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + 14), polishedDeepslate, 2);
                }
            }
        }
        // Hazard gate jamb pillars & South landing bollards with red warning beacons
        BlockState redGlass = Blocks.RED_STAINED_GLASS.defaultBlockState();
        for (int side : new int[]{-5, 5}) {
            level.setBlock(new BlockPos(bx + side, by + 1, bz + 15), yellowConcrete, 2);
            level.setBlock(new BlockPos(bx + side, by + 2, bz + 15), blackConcrete, 2);
            level.setBlock(new BlockPos(bx + side, by + 3, bz + 15), yellowConcrete, 2);
            level.setBlock(new BlockPos(bx + side, by + 4, bz + 15), polishedDeepslate, 2);
            level.setBlock(new BlockPos(bx + side, by + 5, bz + 15), seaLantern, 2);
            level.setBlock(new BlockPos(bx + side, by + 6, bz + 15), redGlass, 2);
        }

        // Glowing lime-green & gold 'G' bunker crest above the South gate (dy: 11..15, dz = +15)
        String[] crest = {
                "GGGGG",
                "G...G",
                "G.LLL",
                "G...L",
                "GGGGG"
        };
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 5; c++) {
                char ch = crest[r].charAt(c);
                BlockState b = switch (ch) {
                    case 'G' -> gold;
                    case 'L' -> limeConcrete;
                    default -> blackConcrete;
                };
                level.setBlock(new BlockPos(bx - 2 + c, by + 15 - r, bz + 15), b, 2);
            }
        }
        level.setBlock(new BlockPos(bx - 3, by + 13, bz + 15), seaLantern, 2);
        level.setBlock(new BlockPos(bx + 3, by + 13, bz + 15), seaLantern, 2);

        // 4. Flat stone interior ceiling (dy=13) + deepslate rooftop deck (dy=14) + parapet
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -13; dz <= 13; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 13, bz + dz), stone, 2);
                boolean roofTrim = Math.abs(dx) == 14 || Math.abs(dz) == 13 || dx == 0 || dz == 0;
                level.setBlock(new BlockPos(bx + dx, by + 14, bz + dz), roofTrim ? polishedDeepslate : deepslateTile, 2);
            }
        }
        for (int dx = -15; dx <= 15; dx++) {
            level.setBlock(new BlockPos(bx + dx, by + 15, bz - 14), deepslateBrick, 2);
            if (Math.abs(dx) >= 3) {
                level.setBlock(new BlockPos(bx + dx, by + 15, bz + 14), deepslateBrick, 2);
            }
        }
        for (int dz = -14; dz <= 14; dz++) {
            level.setBlock(new BlockPos(bx - 15, by + 15, bz + dz), deepslateBrick, 2);
            level.setBlock(new BlockPos(bx + 15, by + 15, bz + dz), deepslateBrick, 2);
        }

        // Working lime-green sky BEACON centered on roof
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 14, bz + dz), ironBlock, 2);
            }
        }
        level.setBlock(new BlockPos(bx, by + 15, bz), Blocks.BEACON.defaultBlockState(), 2);
        level.setBlock(new BlockPos(bx, by + 16, bz), limeGlass, 2);
        level.setBlock(new BlockPos(bx, by + 17, bz), air, 2);

        // Tall broadcast antenna mast on roof corner (+10, 15..22, -10)
        for (int ay = 15; ay <= 22; ay++) {
            BlockState mast = (ay <= 17) ? polishedDeepslate : (ay == 22 ? seaLantern : ironBars);
            level.setBlock(new BlockPos(bx + 10, by + ay, bz - 10), mast, 3);
        }
        level.setBlock(new BlockPos(bx + 10, by + 23, bz - 10), endRodUp, 2);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            level.setBlock(new BlockPos(bx + 10 + d.getStepX(), by + 20, bz - 10 + d.getStepZ()), ironBars, 3);
        }
        // 4 corner roof floodlights
        for (int[] c : new int[][]{{-13, -12}, {13, -12}, {-13, 12}, {13, 12}}) {
            level.setBlock(new BlockPos(bx + c[0], by + 15, bz + c[1]), seaLantern, 2);
            level.setBlock(new BlockPos(bx + c[0], by + 16, bz + c[1]), endRodUp, 2);
        }

        // Interior pilasters & West cobblestone ladder column
        for (int pz : new int[]{-6, 0, 6}) {
            for (int dy = 1; dy <= 12; dy++) {
                level.setBlock(new BlockPos(bx - 14, by + dy, bz + pz), stoneBrick, 2);
                level.setBlock(new BlockPos(bx + 14, by + dy, bz + pz), stoneBrick, 2);
            }
        }
        for (int px : new int[]{-10, -5, 5, 10}) {
            for (int dy = 1; dy <= 12; dy++) {
                level.setBlock(new BlockPos(bx + px, by + dy, bz - 13), stoneBrick, 2);
            }
        }
        for (int dy = 1; dy <= 12; dy++) {
            level.setBlock(new BlockPos(bx - 14, by + dy, bz - 5), cobble, 2);
        }

        // Hanging industrial pendant lamps (END_ROD + IRON_TRAPDOOR shade)
        for (int lx : new int[]{-9, -3, 3, 9}) {
            for (int lz : new int[]{-4, 2, 8}) {
                level.setBlock(new BlockPos(bx + lx, by + 12, bz + lz), endRodDown, 2);
                level.setBlock(new BlockPos(bx + lx, by + 11, bz + lz), endRodDown, 2);
                level.setBlock(new BlockPos(bx + lx, by + 10, bz + lz), lampShade, 2);
            }
        }
        for (int lx : new int[]{-10, -4, 4, 10}) {
            level.setBlock(new BlockPos(bx + lx, by + 12, bz - 11), endRodDown, 2);
            level.setBlock(new BlockPos(bx + lx, by + 11, bz - 11), lampShade, 2);
        }

        // 5. Upper Scientist Toilet Balcony (dz:-13..-9, dy=7) + Giant Wall TV beneath it (dz=-9, dy:2..5)
        for (int dx = -14; dx <= 14; dx++) {
            // Balcony front facade
            for (int dy = 1; dy <= 7; dy++) {
                level.setBlock(new BlockPos(bx + dx, by + dy, bz - 9), stoneBrick, 2);
            }
            // Balcony floor
            for (int dz = -13; dz <= -9; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 7, bz + dz),
                        ((dx + dz) % 2 == 0) ? polishedAndesite : stoneBrick, 2);
            }
            // Continuous iron_bars railing along balcony edge
            level.setBlock(new BlockPos(bx + dx, by + 8, bz - 9), ironBars, 3);
        }
        // Subtle recessed alcove behind the facade beneath the balcony
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -13; dz <= -10; dz++) {
                for (int dy = 1; dy <= 6; dy++) {
                    level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz), darkBrick, 2);
                }
            }
        }

        // 9x6 black concrete bezel & backing for Giant Wall TV
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = 1; dy <= 6; dy++) {
                level.setBlock(new BlockPos(bx + dx, by + dy, bz - 9), blackConcrete, 2);
                level.setBlock(new BlockPos(bx + dx, by + dy, bz - 10), blackConcrete, 2);
            }
        }
        // 7x4 Interactive Animated AlphaTvBlock screen (facing South, default STATIC)
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = 2; dy <= 5; dy++) {
                TvTile tile = TvTile.PLAIN;
                if (dy == 4 && dx == -1) tile = TvTile.C00;
                else if (dy == 4 && dx == 0) tile = TvTile.C10;
                else if (dy == 4 && dx == 1) tile = TvTile.C20;
                else if (dy == 3 && dx == -1) tile = TvTile.C01;
                else if (dy == 3 && dx == 0) tile = TvTile.C11;
                else if (dy == 3 && dx == 1) tile = TvTile.C21;
                BlockState tv = ModBlocks.ALPHA_TV_SCREEN.get().defaultBlockState()
                        .setValue(AlphaTvBlock.FACING, Direction.SOUTH)
                        .setValue(AlphaTvBlock.CHANNEL, TvChannel.STATIC)
                        .setValue(AlphaTvBlock.TILE, tile);
                level.setBlock(new BlockPos(bx + dx, by + dy, bz - 9), tv, 3);
            }
        }

        // Scientist balcony quartz desks & nether brick fence chair-backs
        for (int sx : new int[]{-9, -6, 6, 9}) {
            level.setBlock(new BlockPos(bx + sx, by + 8, bz - 11), quartz, 2);
            level.setBlock(new BlockPos(bx + sx, by + 9, bz - 11), netherFence, 3);
        }

        // Center rear 3x3 doorway topped with sea_lantern into Secret Back Scientist Lab
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 8; dy <= 10; dy++) {
                level.setBlock(new BlockPos(bx + dx, by + dy, bz - 14), air, 2);
            }
        }
        level.setBlock(new BlockPos(bx, by + 11, bz - 13), seaLantern, 2);
        level.setBlock(new BlockPos(bx, by + 11, bz - 14), seaLantern, 2);

        // 6. Secret Back Scientist Lab (dx:-8..+8, dz:-21..-15, dy:7..13)
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -21; dz <= -15; dz++) {
                boolean wall = Math.abs(dx) == 8 || dz == -21;
                level.setBlock(new BlockPos(bx + dx, by + 7, bz + dz),
                        ((dx + dz) % 2 == 0) ? polishedDeepslate : polishedAndesite, 2);
                level.setBlock(new BlockPos(bx + dx, by + 13, bz + dz), deepslateTile, 2);
                for (int dy = 8; dy <= 12; dy++) {
                    if (wall) {
                        level.setBlock(new BlockPos(bx + dx, by + dy, bz + dz),
                                (dy == 8 || dy == 12) ? deepslateBrick : stoneBrick, 2);
                    }
                }
            }
        }
        // Overhead lab lighting
        for (int lx : new int[]{-4, 0, 4}) {
            level.setBlock(new BlockPos(bx + lx, by + 12, bz - 18), seaLantern, 2);
        }
        // Left green specimen cylinder (glowing core)
        for (int dx = -5; dx <= -3; dx++) {
            for (int dz = -19; dz <= -17; dz++) {
                boolean edge = dx == -5 || dx == -3 || dz == -19 || dz == -17;
                if (edge) {
                    level.setBlock(new BlockPos(bx + dx, by + 8, bz + dz), polishedDeepslate, 2);
                    level.setBlock(new BlockPos(bx + dx, by + 9, bz + dz), limeGlass, 2);
                    level.setBlock(new BlockPos(bx + dx, by + 10, bz + dz), limeGlass, 2);
                    level.setBlock(new BlockPos(bx + dx, by + 11, bz + dz), polishedDeepslate, 2);
                } else {
                    level.setBlock(new BlockPos(bx + dx, by + 8, bz + dz), seaLantern, 2);
                    level.setBlock(new BlockPos(bx + dx, by + 9, bz + dz), limeConcrete, 2);
                    level.setBlock(new BlockPos(bx + dx, by + 10, bz + dz), air, 2);
                    level.setBlock(new BlockPos(bx + dx, by + 11, bz + dz), seaLantern, 2);
                }
            }
        }
        // Right specimen glass chamber housing live Parasite Toilet at (bx+4.5, by+8.0, bz-17.5)
        for (int dx = 3; dx <= 5; dx++) {
            for (int dz = -19; dz <= -17; dz++) {
                boolean edge = dx == 3 || dx == 5 || dz == -19 || dz == -17;
                if (edge) {
                    level.setBlock(new BlockPos(bx + dx, by + 8, bz + dz), polishedDeepslate, 2);
                    level.setBlock(new BlockPos(bx + dx, by + 9, bz + dz), limeGlass, 2);
                    level.setBlock(new BlockPos(bx + dx, by + 10, bz + dz), limeGlass, 2);
                    level.setBlock(new BlockPos(bx + dx, by + 11, bz + dz), polishedDeepslate, 2);
                } else {
                    level.setBlock(new BlockPos(bx + dx, by + 7, bz + dz), seaLantern, 2);
                    level.setBlock(new BlockPos(bx + dx, by + 8, bz + dz), air, 2);
                    level.setBlock(new BlockPos(bx + dx, by + 9, bz + dz), air, 2);
                    level.setBlock(new BlockPos(bx + dx, by + 10, bz + dz), air, 2);
                    level.setBlock(new BlockPos(bx + dx, by + 11, bz + dz), seaLantern, 2);
                }
            }
        }
        // Center quartz lab bench with brewing stand, glowing boiling green acid cauldron & lectern
        for (int dx = -1; dx <= 1; dx++) {
            level.setBlock(new BlockPos(bx + dx, by + 8, bz - 19), dx == 0 ? limeGlass : quartz, 2);
            if (dx != 0) level.setBlock(new BlockPos(bx + dx, by + 9, bz - 19), consolePanel, 2);
        }
        level.setBlock(new BlockPos(bx, by + 7, bz - 19), seaLantern, 2);
        level.setBlock(new BlockPos(bx, by + 9, bz - 19),
                Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3), 2);
        level.setBlock(new BlockPos(bx - 1, by + 9, bz - 19), Blocks.BREWING_STAND.defaultBlockState(), 2);
        level.setBlock(new BlockPos(bx + 1, by + 9, bz - 19), Blocks.LECTERN.defaultBlockState(), 2);
        level.setBlock(new BlockPos(bx, by + 10, bz - 20), Blocks.REDSTONE_LAMP.defaultBlockState(), 2);

        // 7. West Upper Catwalk + cobblestone ladder column
        for (int dx = -14; dx <= -11; dx++) {
            for (int dz = -8; dz <= -5; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 7, bz + dz), stoneBrick, 2);
                if (dx == -11) {
                    level.setBlock(new BlockPos(bx + dx, by + 8, bz + dz), ironBars, 3);
                }
            }
        }
        BlockState ladderEast = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
        for (int dy = 1; dy <= 7; dy++) {
            level.setBlock(new BlockPos(bx - 13, by + dy, bz - 5), ladderEast, 3);
        }

        // 8. East Side (+X): Stepped Prismarine & Stone-Brick Mound with 3 Anvils + Oak Door + Spider Alcove
        BlockState stairEast = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
        // Tier 1 (dy=1): prismarine front band
        for (int dx = 7; dx <= 14; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                BlockState b = (dx == 7) ? (Math.abs(dz) == 6 ? stairEast : prismarine) : stoneBrick;
                level.setBlock(new BlockPos(bx + dx, by + 1, bz + dz), b, 2);
            }
        }
        // Tier 2 (dy=2): stone brick step
        for (int dx = 8; dx <= 14; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 2, bz + dz), (dx == 8 && dz % 2 == 0) ? stairEast : stoneBrick, 2);
            }
        }
        // Tier 3 (dy=3): signature bright prismarine terrace
        for (int dx = 9; dx <= 14; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 3, bz + dz), prismarine, 2);
            }
        }
        // Tier 4 (dy=4): stone brick plateau
        for (int dx = 10; dx <= 14; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 4, bz + dz), stoneBrick, 2);
            }
        }
        // Iron bars border along plateau edge + ladder up to balcony
        for (int dz = -5; dz <= 5; dz++) {
            if (dz != -5) {
                level.setBlock(new BlockPos(bx + 10, by + 5, bz + dz), ironBars, 3);
            }
        }
        // Ladder from plateau up to upper Scientist balcony
        for (int dy = 5; dy <= 7; dy++) {
            level.setBlock(new BlockPos(bx + 13, by + dy, bz - 8),
                    Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH), 3);
        }
        // Bridge step from plateau to balcony ladder
        for (int dz = -8; dz <= -6; dz++) {
            level.setBlock(new BlockPos(bx + 13, by + 4, bz + dz), stoneBrick, 2);
        }
        // 3 Anvils spaced evenly along the ridge
        BlockState anvil = Blocks.ANVIL.defaultBlockState().setValue(net.minecraft.world.level.block.AnvilBlock.FACING, Direction.SOUTH);
        for (int az : new int[]{-3, 0, 3}) {
            level.setBlock(new BlockPos(bx + 12, by + 5, bz + az), anvil, 2);
        }
        // Recessed oak door in East wall (backed securely with stone brick)
        placeBunkerDoor(level, new BlockPos(bx + 15, by + 5, bz), Direction.WEST, Blocks.OAK_DOOR.defaultBlockState(), stoneBrick);

        // South-East Spider Toilet fenced alcove (dx:+8..+14, dz:+8..+13)
        for (int dx = 8; dx <= 14; dx++) {
            for (int dz = 8; dz <= 13; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 1, bz + dz), polishedAndesite, 2);
                boolean borderW = dx == 8;
                boolean borderN = dz == 8;
                if (borderW || borderN) {
                    if (dx == 8 && dz == 10) {
                        level.setBlock(new BlockPos(bx + dx, by + 2, bz + dz),
                                Blocks.DARK_OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.WEST), 3);
                    } else {
                        level.setBlock(new BlockPos(bx + dx, by + 2, bz + dz), darkOakFence, 3);
                    }
                }
            }
        }

        // 9. West Side (-X): Smooth Quartz Console Deck + L-Shaped Overhead Scanner Arm + 5 Command Terminals
        BlockState stairWest = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST);
        for (int dx = -8; dx <= -6; dx++) {
            for (int dz = -6; dz <= 8; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 1, bz + dz), (dx == -6 && (dz == 5 || dz == 6)) ? stairWest : stoneBrick, 2);
                if (dx == -6 && dz != 5 && dz != 6) {
                    level.setBlock(new BlockPos(bx + dx, by + 2, bz + dz), ironBars, 3);
                }
            }
        }
        // Raised smooth quartz deck
        for (int dx = -14; dx <= -9; dx++) {
            for (int dz = -6; dz <= 8; dz++) {
                level.setBlock(new BlockPos(bx + dx, by + 1, bz + dz), stoneBrick, 2);
                level.setBlock(new BlockPos(bx + dx, by + 2, bz + dz), (dx == -9) ? quartzSlab : quartz, 2);
            }
        }
        // Control panels & nether brick monitor posts along deck
        for (int dz = -5; dz <= 7; dz++) {
            if (dz == -4 || dz == -2 || dz == 0 || dz == 2 || dz == 4) {
                level.setBlock(new BlockPos(bx - 10, by + 3, bz + dz), consolePanel, 2);
            } else if (dz == -3 || dz == -1 || dz == 1 || dz == 3 || dz == 5) {
                level.setBlock(new BlockPos(bx - 10, by + 3, bz + dz), netherFence, 3);
            }
        }
        // Iconic white L-shaped smooth quartz overhead scanner arm over console deck (placed at dz=+5 to clear all 5 terminals!)
        for (int dy = 3; dy <= 6; dy++) {
            level.setBlock(new BlockPos(bx - 12, by + dy, bz + 5), quartz, 2);
        }
        for (int dx = -11; dx <= -9; dx++) {
            level.setBlock(new BlockPos(bx + dx, by + 6, bz + 5), quartz, 2);
        }
        level.setBlock(new BlockPos(bx - 9, by + 5, bz + 5), seaLantern, 2);

        // Recessed dark oak door on West wall
        placeBunkerDoor(level, new BlockPos(bx - 15, by + 3, bz + 6), Direction.EAST, Blocks.DARK_OAK_DOOR.defaultBlockState(), stoneBrick);

        // 5 Interactive Alliance Command Terminals inlaid along West console wall (facing East)
        TerminalRole[] roles = {
                TerminalRole.INVASION, TerminalRole.BATTLE, TerminalRole.KIT, TerminalRole.HEAL, TerminalRole.DUMMY
        };
        int[] tzs = {-4, -2, 0, 2, 4};
        BlockState[] accentLamps = {
                Blocks.REDSTONE_LAMP.defaultBlockState(),
                gold,
                Blocks.EMERALD_BLOCK.defaultBlockState(),
                seaLantern,
                Blocks.AMETHYST_BLOCK.defaultBlockState()
        };
        for (int i = 0; i < roles.length; i++) {
            int tz = tzs[i];
            level.setBlock(new BlockPos(bx - 13, by + 2, bz + tz), darkBrick, 2);
            BlockState term = ModBlocks.COMMAND_TERMINAL.get().defaultBlockState()
                    .setValue(CommandTerminalBlock.FACING, Direction.EAST)
                    .setValue(CommandTerminalBlock.ROLE, roles[i]);
            level.setBlock(new BlockPos(bx - 13, by + 3, bz + tz), term, 3);
            level.setBlock(new BlockPos(bx - 14, by + 5, bz + tz), accentLamps[i], 2);
        }

        // 10. Non-duplicating interactive GeckoLib Base NPC cast
        for (Entity old : level.getEntitiesOfClass(BaseNpcEntity.class,
                new AABB(bx - 17, by - 2, bz - 22, bx + 17, by + 16, bz + 16))) {
            old.discard();
        }
        spawnNpc(level, baseCenter, buildGen, bx + 3.5, by + 1.0, bz + 0.5, 7.2f, "gman", 32.0f,
                "gman_4_0", "gman_3_5_dnz", "gman_1_rage", "gman_1_0", "gman_5_0", "titan_astro_duchess");
        spawnNpc(level, baseCenter, buildGen, bx + 0.5, by + 8.0, bz - 10.2, 3.2f, "scientist", 0.0f,
                "scientist_dnz", "scientist_toilet_3", "scientist_toilet_1", "astro_duchess");
        spawnNpc(level, baseCenter, buildGen, bx - 4.0, by + 8.0, bz - 10.5, 2.2f, "assistant", 0.0f,
                "skibidi_toilet", "big_toilet", "astro_interceptor");
        spawnNpc(level, baseCenter, buildGen, bx + 5.0, by + 8.0, bz - 10.5, 2.2f, "assistant", 0.0f,
                "skibidi_toilet", "big_toilet", "astro_interceptor");
        spawnNpc(level, baseCenter, buildGen, bx + 11.2, by + 2.0, bz + 10.5, 3.4f, "spider", 135.0f,
                "spider_toilet", "astro_interceptor");
        spawnNpc(level, baseCenter, buildGen, bx + 4.5, by + 8.0, bz - 17.5, 1.5f, "parasite", 0.0f,
                "parasite_toilet", "astro_interceptor");
    }

    private static void placeBunkerDoor(ServerLevel level, BlockPos lowerPos, Direction facing, BlockState doorBase, BlockState backing) {
        BlockPos backLower = lowerPos.relative(facing.getOpposite());
        level.setBlock(backLower, backing, 2);
        level.setBlock(backLower.above(), backing, 2);
        level.setBlock(lowerPos, doorBase.setValue(DoorBlock.FACING, facing).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 3);
        level.setBlock(lowerPos.above(), doorBase.setValue(DoorBlock.FACING, facing).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
    }

    private static void fillFoundation(ServerLevel level, int x, int startY, int z, int minY, BlockState block) {
        for (int y = startY; y >= minY; y--) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState existing = level.getBlockState(p);
            if (!existing.isAir() && existing.getFluidState().isEmpty() && y <= startY - 1) {
                break;
            }
            level.setBlock(p, block, 2);
        }
    }

    private static BlockState weatheredBrick(int dx, int dy, int dz, BlockState main, BlockState cracked) {
        int h = Math.abs(dx * 31 + dy * 17 + dz * 13);
        return (h % 9 == 0) ? cracked : main;
    }

    private static CharacterDef firstAvailable(String... ids) {
        for (String id : ids) {
            CharacterDef d = CharacterRegistry.byIdOrNull(id);
            if (d != null && d.isAvailable()) return d;
        }
        return CharacterRegistry.byId("titan_astro_duchess");
    }

    private static void spawnNpc(ServerLevel level, BlockPos baseCenter, int buildGen,
                                 double x, double y, double z,
                                 float visualHeight, String role, float yaw, String... preferredForms) {
        BaseNpcEntity npc = ModEntities.BASE_NPC.get().create(level);
        if (npc == null) return;
        CharacterDef def = firstAvailable(preferredForms);
        npc.setPos(x, y, z);
        npc.configure(def.id, visualHeight, role, yaw);
        npc.setBuildMeta(baseCenter, buildGen);
        String prefix = "gman".equals(role) ? "§6★ " : ("scientist".equals(role) ? "§a✦ " : "§7");
        npc.setCustomName(Component.literal(prefix).append(def.displayName()));
        npc.setCustomNameVisible("gman".equals(role) || "scientist".equals(role));
        level.addFreshEntity(npc);
    }

    public static BlockPos buildNearPlayer(ServerPlayer sp) {
        ServerLevel sl = (ServerLevel) sp.level();
        Vec3 lookH = new Vec3(sp.getLookAngle().x, 0, sp.getLookAngle().z);
        if (lookH.lengthSqr() < 0.01) lookH = new Vec3(0, 0, -1);
        Vec3 ahead = sp.position().add(lookH.normalize().scale(22.0));
        int x = (int) Math.floor(ahead.x);
        int z = (int) Math.floor(ahead.z);
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y < sl.getMinBuildHeight() + 4) y = (int) Math.floor(sp.getY());
        BlockPos base = new BlockPos(x, y, z);
        CityPortalSavedData data = CityPortalSavedData.get(sp.server.overworld());
        data.alphaResetGen++;
        buildBase(sl, base, data.alphaResetGen);
        data.alphaBase = base;
        data.alphaInCity = sl.dimension().equals(CityPortalManager.LOST_CITY_DIM);
        data.alphaVersion = ALPHA_VERSION;
        data.setDirty();
        CityPortalManager.syncLocationsToAll(sp.server);

        S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                new Vec3(base.getX() + 0.5, base.getY() + 2.5, base.getZ() + 0.5),
                sp.getYRot(), 20.0f, 0x55FF66, 28);
        GManSounds.playMorph(sp, MorphManager.get(sp).def());
        sp.sendSystemMessage(Component.translatable("msg.gman_morph.alpha_built", base.getX(), base.getY(), base.getZ()));
        return base;
    }
}
