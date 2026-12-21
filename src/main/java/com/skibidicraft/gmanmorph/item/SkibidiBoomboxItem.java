package com.skibidicraft.gmanmorph.item;

import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.morph.GManAbilities;
import com.skibidicraft.gmanmorph.morph.GManSounds;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SkibidiBoomboxItem extends Item {
    private static final String TAG_TRACK = "Track";
    private static final int TRACK_COUNT = 4;

    public SkibidiBoomboxItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC));
    }

    private static int getTrack(ItemStack stack) {
        return stack.hasTag() ? Math.floorMod(stack.getTag().getInt(TAG_TRACK), TRACK_COUNT) : 0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            if (sp.isShiftKeyDown()) {
                int next = (getTrack(stack) + 1) % TRACK_COUNT;
                stack.getOrCreateTag().putInt(TAG_TRACK, next);
                sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                        SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 1.0f, 1.15f + next * 0.1f);
                sp.displayClientMessage(Component.translatable("msg.gman_morph.boombox_track_" + next), true);
                return InteractionResultHolder.sidedSuccess(stack, false);
            }

            sp.getCooldowns().addCooldown(this, 60);
            int track = getTrack(stack);
            Vec3 pos = sp.position();
            // Always make all nearby base NPCs break into a celebratory dance!
            BaseNpcEntity.triggerNearbyDance(sl, pos, 24.0, 140);
            AABB aura = AABB.ofSize(pos, 26.0, 14.0, 26.0);

            switch (track) {
                case 0 -> { // Speakerman Bass Drop
                    GManSounds.playSpeakerBass(sl, sp.getX(), sp.getY(), sp.getZ(), sp.tickCount, 1.35f);
                    S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, pos.add(0, 0.4, 0), sp.getYRot(), 13.0f, 0xFF3344, 22);
                    sl.sendParticles(ParticleTypes.NOTE, sp.getX(), sp.getY() + 1.5, sp.getZ(), 24, 3.0, 1.2, 3.0, 1.0);
                    sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
                    sp.addEffect(new MobEffectInstance(MobEffects.JUMP, 200, 1));
                    for (Mob m : sl.getEntitiesOfClass(Mob.class, aura, ent ->
                            !(ent instanceof BaseNpcEntity) && !ent.getTags().contains(GManAbilities.ALLY_TAG)
                                    && !(ent instanceof TamableAnimal ta && ta.isTame()))) {
                        Vec3 push = m.position().subtract(pos);
                        if (push.lengthSqr() > 0.01) {
                            Vec3 n = push.normalize();
                            m.push(n.x * 1.4, 0.55, n.z * 1.4);
                            m.hurtMarked = true;
                        }
                    }
                }
                case 1 -> { // Skibidi Dop Dop Anthem
                    GManSounds.playSkibidiSong(sl, sp.getX(), sp.getY(), sp.getZ(), 1.3f, 1.05f);
                    S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, pos.add(0, 0.4, 0), sp.getYRot(), 11.0f, 0x55FF66, 20);
                    sl.sendParticles(ParticleTypes.NOTE, sp.getX(), sp.getY() + 1.6, sp.getZ(), 28, 3.5, 1.4, 3.5, 1.0);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aura, ent ->
                            ent != sp && !(ent instanceof BaseNpcEntity))) {
                        e.push(0.0, 0.55, 0.0);
                        e.hurtMarked = true;
                    }
                }
                case 2 -> { // Holy Cathedral Choir
                    GManSounds.playHolyChoir(sl, sp.getX(), sp.getY(), sp.getZ(), 1.3f);
                    sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.3f, 0.9f);
                    S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, pos.add(0, 0.4, 0), sp.getYRot(), 12.0f, 0xFFDD44, 24);
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 1.2, sp.getZ(), 24, 2.5, 1.2, 2.5, 0.25);
                    sp.heal(10.0f);
                    sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
                    for (Player p : sl.getEntitiesOfClass(Player.class, aura)) {
                        p.heal(8.0f);
                        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
                    }
                }
                default -> { // TV Screen Flash
                    GManSounds.playTvHum(sl, sp.getX(), sp.getY(), sp.getZ(), 1.3f);
                    S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, pos.add(0, 0.5, 0), sp.getYRot(), 13.0f, 0xBB55FF, 22);
                    sl.sendParticles(ParticleTypes.WITCH, sp.getX(), sp.getY() + 1.2, sp.getZ(), 26, 3.0, 1.2, 3.0, 0.15);
                    for (Mob m : sl.getEntitiesOfClass(Mob.class, aura, ent ->
                            !(ent instanceof BaseNpcEntity) && !ent.getTags().contains(GManAbilities.ALLY_TAG)
                                    && !(ent instanceof TamableAnimal ta && ta.isTame()))) {
                        m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 3));
                        m.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 140, 1));
                    }
                }
            }
            sp.displayClientMessage(Component.translatable("msg.gman_morph.boombox_play_" + track), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.gman_morph.skibidi_boombox.tip"));
    }
}
