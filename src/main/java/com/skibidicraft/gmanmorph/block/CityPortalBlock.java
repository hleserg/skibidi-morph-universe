package com.skibidicraft.gmanmorph.block;

import com.skibidicraft.gmanmorph.morph.GManAbilities;
import com.skibidicraft.gmanmorph.portal.CityPortalManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CityPortalBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape X_SHAPE = Block.box(0.0, 0.0, 6.0, 16.0, 16.0, 10.0);
    private static final VoxelShape Z_SHAPE = Block.box(6.0, 0.0, 0.0, 10.0, 16.0, 16.0);

    public CityPortalBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_CYAN)
                .noCollission()
                .noOcclusion()
                .strength(-1.0F, 3600000.0F)
                .lightLevel(s -> 15)
                .sound(SoundType.GLASS)
                .noLootTable());
        this.registerDefaultState(this.stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(AXIS) == Direction.Axis.Z ? Z_SHAPE : X_SHAPE;
    }

    @Override
    public boolean skipRendering(BlockState state, BlockState adjacentState, Direction dir) {
        return adjacentState.is(this) || super.skipRendering(state, adjacentState, dir);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rand) {
        if (rand.nextInt(120) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 0.35F, rand.nextFloat() * 0.4F + 0.9F, false);
        }
        if (rand.nextInt(3) == 0) {
            double x = pos.getX() + rand.nextDouble();
            double y = pos.getY() + rand.nextDouble();
            double z = pos.getZ() + rand.nextDouble();
            double vx = (rand.nextDouble() - 0.5) * 0.4;
            double vy = (rand.nextDouble() - 0.5) * 0.3;
            double vz = (rand.nextDouble() - 0.5) * 0.4;
            level.addParticle(ParticleTypes.PORTAL, x, y, z, vx, vy, vz);
            if (rand.nextInt(4) == 0) {
                level.addParticle(ParticleTypes.END_ROD, x, y, z, vx * 0.08, 0.03, vz * 0.08);
            }
            if (rand.nextInt(5) == 0) {
                int color = level.dimension().equals(CityPortalManager.LOST_CITY_DIM) ? 0x33FF88 : 0x22DDFF;
                level.addParticle(GManAbilities.dust(color, 1.4f), x, y, z, 0.0, 0.02, 0.0);
            }
        }
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide) return;
        if (!(entity instanceof ServerPlayer sp)) return;
        long now = System.currentTimeMillis();
        long cd = sp.getPersistentData().getLong("gman_city_portal_cd_ms");
        if (cd > now) return;
        if (!sp.canChangeDimensions()) return;
        CityPortalManager.teleportThroughPortal(sp, pos);
    }
}
