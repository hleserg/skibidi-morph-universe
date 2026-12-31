package com.skibidicraft.gmanmorph.portal;

import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The sign binds the physical button to this particular copy of the palace. */
@Mod.EventBusSubscriber(modid = GManMorphMod.MOD_ID)
public final class PalaceControls {
    private static final String LINK = "gman_palace", SEAT = "palace_seat", DISPLAY = "palace_crown";
    private PalaceControls() {}

    static void link(ServerLevel level, BlockPos pos, BlockPos base, int generation, String action) {
        if (!(level.getBlockEntity(pos) instanceof SignBlockEntity sign)) return;
        SignText text = new SignText().setColor(DyeColor.WHITE).setHasGlowingText(true)
                .setMessage(1, Component.translatable("palace.gman_morph.sign." + action))
                .setMessage(2, Component.translatable("palace.gman_morph.sign.use"));
        sign.setText(text, true);
        sign.setText(text, false);
        sign.setWaxed(true);
        CompoundTag tag = sign.getPersistentData();
        tag.putLong(LINK, base.asLong());
        tag.putLong("location", pos.asLong());
        tag.putInt("generation", generation);
        tag.putString("action", action);
        sign.setChanged();
    }

    static void display(ServerLevel level, BlockPos base, boolean seat) {
        ArmorStand stand = new ArmorStand(level, base.getX() + (seat ? .5 : -1.5),
                base.getY() + (seat ? 1.65 : .47), base.getZ() - 24.5);
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Marker", seat);
        tag.putBoolean("Invisible", true);
        tag.putBoolean("Invulnerable", true);
        tag.putBoolean("NoGravity", true);
        tag.putInt("DisabledSlots", 0x3f3f3f);
        stand.readAdditionalSaveData(tag);
        stand.setNoGravity(true);
        stand.setInvulnerable(true);
        stand.addTag("palace_" + base.asLong());
        if (seat) stand.addTag(SEAT);
        else {
            stand.addTag(DISPLAY);
            stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.ROYAL_CROWN.get()));
        }
        level.addFreshEntity(stand);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCrown(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!(event.getTarget() instanceof ArmorStand stand) || !stand.getTags().contains(DISPLAY)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getEntity() instanceof ServerPlayer player && !player.isSpectator()) {
            activate(player, stand.blockPosition().above().south());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND
                || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        BlockPos pos = event.getPos();
        var state = level.getBlockState(pos);
        if (state.is(Blocks.CRIMSON_STAIRS)) {
            for (ArmorStand seat : level.getEntitiesOfClass(ArmorStand.class, new AABB(pos).inflate(.1),
                    s -> s.getTags().contains(SEAT))) {
                if (!seat.isVehicle() && !player.isPassenger()) {
                    player.teleportTo(level, seat.getX(), seat.getY(), seat.getZ(), 0, 0);
                    player.startRiding(seat, true);
                }
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.CONSUME);
                return;
            }
        }
        BlockPos label;
        if (state.is(Blocks.STONE_BUTTON)) {
            if (state.getValue(ButtonBlock.POWERED)) return;
            label = pos.relative(state.getValue(ButtonBlock.FACING).getOpposite()).above();
        } else if (state.is(Blocks.WARPED_SIGN) || state.is(Blocks.WARPED_WALL_SIGN)) {
            label = pos;
        } else if (state.is(Blocks.GOLD_BLOCK) && level.getBlockState(pos.south()).is(Blocks.WARPED_WALL_SIGN)) {
            label = pos.south();
        } else if (level.getBlockState(pos.above()).is(Blocks.WARPED_SIGN)) {
            label = pos.above();
        } else return;
        if (!level.mayInteract(player, pos) || !activate(player, label)) return;
        if (state.is(Blocks.STONE_BUTTON)) ((ButtonBlock) state.getBlock()).press(state, level, pos);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
    }

    private static boolean activate(ServerPlayer player, BlockPos label) {
        ServerLevel level = player.serverLevel();
        if (!(level.getBlockEntity(label) instanceof SignBlockEntity sign)) return false;
        CompoundTag tag = sign.getPersistentData();
        if (!tag.contains(LINK) || label.asLong() != tag.getLong("location") || !level.mayInteract(player, label)) return false;
        BlockPos base = BlockPos.of(tag.getLong(LINK));
        if (!base.closerThan(label, 64)) return false;
        if (tag.getLong("nextUse") > level.getGameTime()) return true;
        tag.putLong("nextUse", level.getGameTime()+8);
        String action = tag.getString("action");
        PalaceBattle battle = new PalaceBattle(level, base, tag.getInt("generation"));
        switch (action) {
            case "bedroom", "barracks", "laboratory", "throne" -> PalaceWings.travel(player, base, action);
            case "crown" -> {
                ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
                if (!head.isEmpty() && !head.is(ModItems.ROYAL_CROWN.get())) {
                    player.displayClientMessage(Component.translatable("palace.gman_morph.helmet"), true);
                    tag.remove("nextUse");
                    return true;
                }
                if (head.isEmpty()) player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.ROYAL_CROWN.get()));
                battle.bow(player);
                level.playSound(null, label, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1, 1.4f);
                level.sendParticles(ParticleTypes.WAX_ON, label.getX()+.5,label.getY()+1.45,label.getZ()-.5,22,.35,.2,.3,.04);
                player.displayClientMessage(Component.translatable("palace.gman_morph.crowned"), true);
            }
            case "speed", "lift" -> {
                boolean lift = action.equals("lift");
                player.addEffect(new MobEffectInstance(lift ? MobEffects.LEVITATION : MobEffects.MOVEMENT_SPEED,
                        lift ? 65 : 600, lift ? 1 : 2));
                if (lift) player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 240, 0));
                level.sendParticles(lift ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.HAPPY_VILLAGER,
                        label.getX()+.5,label.getY()+.8,label.getZ()+.5,65,.65,1,.65,.15);
                level.playSound(null, label, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1, 1);
                player.displayClientMessage(Component.translatable("palace.gman_morph." + action), true);
            }
            default -> battle.order(player, action);
        }
        return true;
    }
}
