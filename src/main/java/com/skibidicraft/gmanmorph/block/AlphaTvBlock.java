package com.skibidicraft.gmanmorph.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

public class AlphaTvBlock extends Block {
    public enum TvChannel implements StringRepresentable {
        STATIC("static"),
        TITAN_CAM("titan_cam"),
        GMAN_SIGNAL("gman_signal"),
        OFF("off");

        private final String name;

        TvChannel(String name) {
            this.name = name;
        }

        public TvChannel next() {
            return switch (this) {
                case STATIC -> TITAN_CAM;
                case TITAN_CAM -> GMAN_SIGNAL;
                case GMAN_SIGNAL -> OFF;
                case OFF -> STATIC;
            };
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public enum TvTile implements StringRepresentable {
        PLAIN("plain"),
        C00("c00"),
        C10("c10"),
        C20("c20"),
        C01("c01"),
        C11("c11"),
        C21("c21");

        private final String name;

        TvTile(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<TvChannel> CHANNEL = EnumProperty.create("channel", TvChannel.class);
    public static final EnumProperty<TvTile> TILE = EnumProperty.create("tile", TvTile.class);

    public AlphaTvBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_BLACK)
                .strength(-1.0F, 3600000.0F)
                .sound(SoundType.GLASS)
                .lightLevel(s -> switch (s.getValue(CHANNEL)) {
                    case OFF -> 0;
                    case TITAN_CAM -> 13;
                    default -> 14;
                }));
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.SOUTH)
                .setValue(CHANNEL, TvChannel.STATIC)
                .setValue(TILE, TvTile.PLAIN));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CHANNEL, TILE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState()
                .setValue(FACING, ctx.getHorizontalDirection().getOpposite())
                .setValue(CHANNEL, TvChannel.STATIC)
                .setValue(TILE, TvTile.PLAIN);
    }

    public static @Nullable TvChannel cycleConnectedTv(Level level, BlockPos origin, @Nullable ServerPlayer notifier) {
        if (level.isClientSide) return null;
        BlockState startState = level.getBlockState(origin);
        if (!(startState.getBlock() instanceof AlphaTvBlock)) return null;

        TvChannel next = startState.getValue(CHANNEL).next();
        Deque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        queue.add(origin);
        visited.add(origin);

        int changed = 0;
        while (!queue.isEmpty() && changed < 64) {
            BlockPos p = queue.poll();
            BlockState bs = level.getBlockState(p);
            if (!(bs.getBlock() instanceof AlphaTvBlock)) continue;
            level.setBlock(p, bs.setValue(CHANNEL, next), 3);
            changed++;
            for (Direction dir : Direction.values()) {
                BlockPos nb = p.relative(dir);
                if (visited.add(nb) && level.getBlockState(nb).getBlock() instanceof AlphaTvBlock) {
                    queue.add(nb);
                }
            }
        }

        float pitch = switch (next) {
            case STATIC -> 1.35f;
            case TITAN_CAM -> 1.05f;
            case GMAN_SIGNAL -> 0.8f;
            case OFF -> 0.6f;
        };
        level.playSound(null, origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5,
                next == TvChannel.OFF ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.BEACON_ACTIVATE,
                SoundSource.BLOCKS, 0.7f, pitch);
        level.playSound(null, origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5,
                SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.9f, pitch);

        if (notifier != null) {
            notifier.displayClientMessage(
                    Component.translatable("msg.gman_morph.tv_channel_" + next.getSerializedName()), true);
        }
        return next;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer sp) {
            cycleConnectedTv(level, pos, sp);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
