package com.skibidicraft.gmanmorph.block;

import com.skibidicraft.gmanmorph.battle.TitanBattleManager;
import com.skibidicraft.gmanmorph.morph.EvolutionManager;
import com.skibidicraft.gmanmorph.morph.GManAbilities;
import com.skibidicraft.gmanmorph.morph.MorphManager;
import com.skibidicraft.gmanmorph.morph.MorphState;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import com.skibidicraft.gmanmorph.network.S2COpenDirectorPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import com.skibidicraft.gmanmorph.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

public class CommandTerminalBlock extends Block {
    public enum TerminalRole implements StringRepresentable {
        INVASION("invasion"),
        BATTLE("battle"),
        KIT("kit"),
        HEAL("heal"),
        DUMMY("dummy");

        private final String name;

        TerminalRole(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<TerminalRole> ROLE = EnumProperty.create("role", TerminalRole.class);

    public CommandTerminalBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(-1.0F, 3600000.0F)
                .lightLevel(s -> 12)
                .sound(SoundType.METAL));
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.SOUTH)
                .setValue(ROLE, TerminalRole.BATTLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ROLE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState()
                .setValue(FACING, ctx.getHorizontalDirection().getOpposite())
                .setValue(ROLE, TerminalRole.BATTLE);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            TerminalRole role = state.getValue(ROLE);
            switch (role) {
                case KIT -> {
                    GManAbilities.giveSkillHotbar(sp);
                    if (!sp.getInventory().contains(new ItemStack(ModItems.BATTLE_DIRECTOR.get()))) {
                        sp.getInventory().add(new ItemStack(ModItems.BATTLE_DIRECTOR.get()));
                    }
                    sp.inventoryMenu.broadcastChanges();
                    sp.displayClientMessage(Component.translatable("msg.gman_morph.kit_terminal"), true);
                }
                case HEAL -> {
                    sp.setHealth(sp.getMaxHealth());
                    sp.removeEffect(MobEffects.POISON);
                    sp.removeEffect(MobEffects.WITHER);
                    sp.removeEffect(MobEffects.BLINDNESS);
                    sp.removeEffect(MobEffects.DARKNESS);
                    sp.removeEffect(MobEffects.WEAKNESS);
                    sp.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    sp.removeEffect(MobEffects.CONFUSION);
                    sp.clearFire();
                    sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 0));
                    sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
                    MorphState ms = MorphManager.get(sp);
                    for (int i = 0; i < 4; i++) ms.slotCooldown[i] = 0;
                    sp.getCooldowns().removeCooldown(ModItems.SKILL_SLOT_1.get());
                    sp.getCooldowns().removeCooldown(ModItems.SKILL_SLOT_2.get());
                    sp.getCooldowns().removeCooldown(ModItems.SKILL_SLOT_3.get());
                    sp.getCooldowns().removeCooldown(ModItems.SKILL_SLOT_4.get());
                    if (ms.evolutionMode) {
                        EvolutionManager.grantEnergy(sp, 25);
                    }
                    MorphManager.sync(sp);
                    if (level instanceof ServerLevel sl) {
                        S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                                Vec3.atBottomCenterOf(pos).add(0, 0.25, 0), sp.getYRot(), 6.5f, 0x22EECC, 18);
                    }
                    level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.1f, 1.25f);
                    sp.displayClientMessage(Component.translatable("msg.gman_morph.heal_station"), true);
                }
                case DUMMY -> TitanBattleManager.spawnTrainingDummy(sp, pos);
                default -> GManNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new S2COpenDirectorPacket());
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
