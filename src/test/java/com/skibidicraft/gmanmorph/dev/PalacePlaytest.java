package com.skibidicraft.gmanmorph.dev;

import com.skibidicraft.gmanmorph.client.gui.LocationsScreen;
import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.portal.*;
import com.skibidicraft.gmanmorph.registry.ModItems;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** Opt-in test client only. Always creates a disposable creative world. */
@Mod.EventBusSubscriber(modid="gman_morph",value=Dist.CLIENT)
public class PalacePlaytest {
    static final Minecraft mc = Minecraft.getInstance();
    static int tick, step, wait;
    static volatile boolean busy;
    static ServerLevel level;
    static ServerPlayer player;
    static BlockPos base;
    static List<Vec3> initial;

    static void check(String name, boolean ok) {
        System.out.println("PALACE " + (ok ? "OK " : "FAIL ") + name);
    }

    static void snap(String name) {
        Screenshot.grab(mc.gameDirectory, "ivan-" + name + ".png", mc.getMainRenderTarget(), c -> {});
    }

    static void run(Runnable task) {
        busy = true;
        var srv = mc.getSingleplayerServer();
        srv.execute(() -> {
            try {
                level = srv.overworld();
                player = srv.getPlayerList().getPlayers().get(0);
                task.run();
            } catch (Throwable t) {
                t.printStackTrace();
                check("server exception", false);
            } finally { busy = false; }
        });
    }

    static void view(double x, double y, double z, float yaw, float pitch) {
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(level,base.getX()+x+.5,base.getY()+y,base.getZ()+z+.5,yaw,pitch);
    }

    static List<BaseNpcEntity> troops() {
        return level.getEntitiesOfClass(BaseNpcEntity.class, new AABB(base).inflate(55),
                m -> m.isAlive() && PalaceBattle.isPalaceNpc(m));
    }

    static void click(int x, int z) {
        var pos = base.offset(x,1,z);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false);
        player.gameMode.useItemOn(player,level, ItemStack.EMPTY,InteractionHand.MAIN_HAND,hit);
    }

    static void start() {
        level.setDayTime(4200);
        level.setWeatherParameters(6000,0,false,false);
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,level.getServer());
        base = CityPortalSavedData.get(level).landmarks.get("palace").pos;
        check("arrival",player.blockPosition().closerThan(base.offset(0,1,-21),2));
        check("spire", level.getBlockState(base.offset(0,127,-59)).is(Blocks.SEA_LANTERN));
        check("guard pair",troops().size()==2);
        player.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.DIAMOND_HELMET));
        click(-2,-24);
        check("helmet protected",player.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET));
        player.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
        click(-2,-24);
        check("wear crown",player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.ROYAL_CROWN.get()));
        check("guards bow",troops().stream().allMatch(m -> m.getDanceTicks()>0));
        view(0,1,-23,180,4);
        click(0,-25);
        check("seated",player.isPassenger());
    }

    @SubscribeEvent public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase!=TickEvent.Phase.END) return;
        if (++tick>3200) { check("timeout",false); mc.stop(); return; }
        if (tick<wait || mc.getOverlay()!=null || busy) return;
        if (step==0 && mc.screen instanceof TitleScreen) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.pauseOnLostFocus=false;
            mc.createWorldOpenFlows().createFreshLevel("IvanTest"+System.currentTimeMillis(),
                    new LevelSettings("Palace test",GameType.CREATIVE,false,Difficulty.NORMAL,true,new GameRules(),WorldDataConfiguration.DEFAULT),
                    WorldOptions.defaultWithRandomSeed(),WorldPresets::createNormalWorldDimensions);
            step++; wait=tick+80; return;
        }
        if (mc.player==null || mc.level==null || step==0) return;
        int delay=24;
        System.out.println("PALACE STEP "+step);
        switch (step++) {
            case 1 -> {
                var screen = new LocationsScreen();
                mc.setScreen(screen);
                check("worlds tab",screen.mouseClicked(screen.width/2+142,screen.height/2-92,0));
            }
            case 2 -> {
                snap("menu");
                var screen=mc.screen;
                check("world button",screen.mouseClicked(screen.width/2-30,screen.height/2-70,0));
                delay=120;
            }
            case 3 -> {
                if (!mc.player.blockPosition().closerThan(mc.level.getSharedSpawnPos(),300)) {
                    mc.options.hideGui=true;
                    delay=88;
                } else { step--; delay=20; }
            }
            case 4 -> { snap("arrival"); run(PalacePlaytest::start); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); delay=20; }
            case 5 -> {
                snap("king"); mc.options.setCameraType(CameraType.FIRST_PERSON);
                run(() -> { player.stopRiding(); view(0,1,-22,0,9); click(3,-19); click(2,-24); });
            }
            case 6 -> {
                snap("buttons");
                run(() -> {
                    check("one side waits",troops().size()==5 && troops().stream().noneMatch(m -> m.getPersistentData().getBoolean("palace_battle")));
                    click(6,-19); click(-3,-19);
                    view(17,4,-3,-81,6);
                });
            }
            case 7 -> {
                snap("factory");
                run(() -> {
                    click(-3,-19);
                    var army=troops();
                    check("two six-member teams",army.size()==14);
                    check("camera count",army.stream().filter(m->m.getRole().equals("camera")).count()==6);
                    check("astro count",army.stream().filter(m->m.getRole().equals("astro")).count()==3);
                    initial=army.stream().map(m->m.position()).toList();
                    view(0,4,-22,0,10);
                });
                delay=52;
            }
            case 8 -> {
                snap("before");
                run(() -> {
                    check("no drift",troops().stream().allMatch(m -> initial.contains(m.position())));
                    click(0,-25);
                    click(2,-24);
                    var red=troops().stream().filter(m->m.getRole().equals("skibidi")).findFirst().orElseThrow();
                    var astro=troops().stream().filter(m->m.getRole().equals("astro")).findFirst().orElseThrow();
                    check("no friendly fire", !red.hurt(astro.damageSources().mobAttack(astro),10));
                    check("battle order",red.getPersistentData().getBoolean("palace_battle"));
                    player.stopRiding();
                    view(0,8,-17,0,18);
                }); delay=75;
            }
            case 9 -> {
                snap("march");
                run(() -> {
                    check("breach",level.isEmptyBlock(base.offset(17,1,0)) && level.isEmptyBlock(base.offset(-17,1,0)));
                    view(0,4,-11,0,12);
                }); delay=54;
            }
            case 10 -> {
                snap("clash");
                run(() -> {
                    check("met at center",troops().stream().anyMatch(m -> m.blockPosition().closerThan(base,6)));
                    check("combat",troops().size()<14 || troops().stream().anyMatch(m -> m.getHealth()<m.getMaxHealth()));
                    check("player safe",player.getHealth()==player.getMaxHealth());
                }); delay=225;
            }
            case 11 -> run(() -> {
                var army=troops();
                check("one winner",army.size()>2 && army.stream().noneMatch(m -> m.getPersistentData().getBoolean("palace_battle")));
                check("automatic repair",level.getBlockState(base.offset(17,1,0)).is(Blocks.CRACKED_DEEPSLATE_TILES));
                view(0,2,-32,180,2);
                click(-6,-19);
                check("reset army",troops().size()==2);
                click(6,-35); click(-6,-35);
                check("lab experiments",player.hasEffect(MobEffects.LEVITATION) && player.hasEffect(MobEffects.MOVEMENT_SPEED));
            });
            case 12 -> {
                snap("lab"); mc.options.hideGui=true;
                run(() -> { player.removeAllEffects(); view(-5,47,63,183,0); });
                delay=60;
            }
            case 13 -> {
                snap("palace");
                run(() -> { view(0,19,32,180,4); });
                delay=55;
            }
            case 14 -> {
                snap("court");
                run(() -> {
                    CityPortalManager.teleportToLandmark(player,LandmarkKind.PALACE);
                    check("return",base.equals(CityPortalSavedData.get(level).landmarks.get("palace").pos));
                    CityPortalManager.resetLandmark(player,LandmarkKind.PALACE);
                    check("repair",troops().size()==2 && troops().stream().allMatch(m->m.generation()==2));
                });
            }
            default -> { mc.options.hideGui=false; mc.stop(); }
        }
        wait=tick+delay;
    }
}
