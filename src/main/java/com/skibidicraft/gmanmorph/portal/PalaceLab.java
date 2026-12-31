package com.skibidicraft.gmanmorph.portal;

import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import org.joml.Vector3f;

/** The experiment runs on the scientist, so other palaces and unloaded chunks need no global timers. */
public final class PalaceLab {
    public static final String PROFESSOR = "palace_scientist";
    private static final String REMAINING = "mix_ticks", RECIPE = "mix_recipe", VISITOR = "mix_visitor";
    private static final int TIME = 60;
    private static final Potion[] SAMPLES = {Potions.NIGHT_VISION, Potions.STRONG_HEALING, Potions.FIRE_RESISTANCE};
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(.85f,.1f,1),1.6f);
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(.3f,1,.05f),1.6f);

    private PalaceLab() {}

    public static void start(ServerPlayer player, BaseNpcEntity scientist) {
        if (player.isSpectator()) return;
        var data = scientist.getPersistentData();
        if (data.getInt(REMAINING)>0) {
            player.displayClientMessage(Component.translatable("palace.gman_morph.mixing"),true);
            return;
        }
        data.putInt(REMAINING,TIME);
        data.putUUID(VISITOR,player.getUUID());
        scientist.triggerPose(TIME);
        player.displayClientMessage(Component.translatable("palace.gman_morph.experiment"),true);
        player.serverLevel().playSound(null, scientist.blockPosition(), SoundEvents.BREWING_STAND_BREW,
                SoundSource.BLOCKS,1.3f,.85f);
    }

    public static void tick(ServerLevel level, BaseNpcEntity scientist) {
        BlockPos base = scientist.station();
        if (base==null) return;
        var data = scientist.getPersistentData();
        int remaining = data.getInt(REMAINING);
        if (remaining<=0) {
            if (scientist.tickCount%10==0 && level.getNearestPlayer(scientist,24)!=null) {
                for (int s : new int[]{-1,1}) level.sendParticles(ParticleTypes.WITCH,
                        base.getX()+.5+2*s,base.getY()+2.55,base.getZ()-37.5,2,.1,.15,.1,.02);
            }
            return;
        }
        data.putInt(REMAINING,--remaining);
        double t = (TIME-remaining)/(double) TIME;
        double x = base.getX()+.5, y = base.getY(), z = base.getZ()+.5;
        for (int s : new int[]{-1,1}) {
            double spread = 5*(1-t)+Math.sin(t*Math.PI)*.8;
            level.sendParticles(s<0?VIOLET:GREEN,x+s*spread,y+2.6+4*(1-t)+Math.sin(t*10)*.35,
                    z-41.4+3.4*t+s*Math.sin(t*16)*.45,12,.14,.15,.14,.02);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,x+s*5,y+2+8*t,z-41.6,5,.4,.2,.1,.025);
        }
        if (remaining%12==0) level.playSound(null,scientist.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.BLOCKS,1, (float)(.65+t));
        if (remaining!=0) return;
        level.sendParticles(ParticleTypes.END_ROD,x,y+2.6,z-38,50,.4,.35,.3,.1);
        int index = Math.floorMod(data.getInt(RECIPE),SAMPLES.length);
        ItemStack sample = PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), SAMPLES[index]);
        data.putInt(RECIPE,(index+1)%SAMPLES.length);
        ServerPlayer visitor = data.hasUUID(VISITOR) ? level.getServer().getPlayerList().getPlayer(data.getUUID(VISITOR)) : null;
        data.remove(VISITOR);
        if (visitor != null && visitor.level()==level && visitor.distanceTo(scientist)<16) {
            visitor.displayClientMessage(Component.translatable("palace.gman_morph.sample",sample.getHoverName()),true);
            if (visitor.addItem(sample)) return;
        }
        net.minecraft.world.Containers.dropItemStack(level,x,y+2.7,z-37,sample);
    }
}
