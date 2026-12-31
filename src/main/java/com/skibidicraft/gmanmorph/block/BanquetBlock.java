package com.skibidicraft.gmanmorph.block;

import com.skibidicraft.gmanmorph.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.RegistryObject;

/** Each place setting serves the dish shown on it. It stays ready for the next guest. */
public final class BanquetBlock extends Block {
    public enum Dish implements StringRepresentable {
        PIZZA(ModItems.PIZZA, 0, 4), BURGER(ModItems.BURGER, 1, 11), ROLLS(ModItems.ROLLS, 0, 6),
        COLA(ModItems.COLA, 3, 15), LEMONADE(ModItems.LEMONADE, 3, 15), JUICE(ModItems.JUICE, 3, 15);

        public final RegistryObject<Item> portion;
        final VoxelShape shape;

        Dish(RegistryObject<Item> portion, int inset, int height) {
            this.portion = portion;
            shape = Block.box(inset, 0, inset, 16-inset, height, 16-inset);
        }

        @Override public String getSerializedName() { return portion.getId().getPath(); }
    }

    public static final EnumProperty<Dish> DISH = EnumProperty.create("dish", Dish.class);

    public BanquetBlock() {
        super(Properties.of().noOcclusion().noCollission().strength(.4f).sound(SoundType.WOOD).noLootTable());
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DISH);
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(DISH).shape;
    }

    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override public BlockState updateShape(BlockState state, Direction side, BlockState adjacent, LevelAccessor level,
                                            BlockPos pos, BlockPos neighbour) {
        return side == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                            InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) return InteractionResult.PASS;
        Item item = state.getValue(DISH).portion.get();
        // Continuing to hold use with the same dish in hand starts eating or drinking it.
        if (player.getItemInHand(hand).is(item)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            ItemStack serving = new ItemStack(item);
            boolean empty = player.getMainHandItem().isEmpty();
            if (empty) player.setItemInHand(hand, serving);
            else if (!player.addItem(serving)) {
                player.displayClientMessage(Component.translatable("palace.gman_morph.table_full"), true);
                return InteractionResult.CONSUME;
            }
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, .55f, 1.15f);
            player.displayClientMessage(Component.translatable("palace.gman_morph.served", item.getDescription()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
