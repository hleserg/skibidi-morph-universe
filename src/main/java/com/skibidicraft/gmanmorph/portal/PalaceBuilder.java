package com.skibidicraft.gmanmorph.portal;

import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static net.minecraft.world.level.block.Blocks.*;

/** A floating fortress. The two assembly halls face each other across the east-west avenue. */
final class PalaceBuilder {
    private static final int W = LandmarkKind.PALACE.halfX, D = LandmarkKind.PALACE.halfZ;
    private static final Block DARK = POLISHED_BLACKSTONE_BRICKS, WHITE = SMOOTH_QUARTZ, GOLD = GOLD_BLOCK;
    private final ServerLevel level;
    private final BlockPos origin;
    private final int generation;
    private final PalaceBattle battle;

    PalaceBuilder(ServerLevel level, BlockPos origin, int generation) {
        this.level = level;
        this.origin = origin;
        this.generation = generation;
        this.battle = new PalaceBattle(level, origin, generation);
    }

    private BlockPos at(int x, int y, int z) { return origin.offset(x,y,z); }

    private void put(int x, int y, int z, BlockState state) {
        level.setBlock(at(x,y,z), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
    }

    private void put(int x, int y, int z, Block block) {
        put(x,y,z,block.defaultBlockState());
    }

    private void fill(int x, int y, int z, int x2, int y2, int z2, Block block) {
        for (int i=Math.min(x,x2); i<=Math.max(x,x2); i++)
            for (int k=Math.min(z,z2); k<=Math.max(z,z2); k++)
                for (int h=y; h<=y2; h++) put(i,h,k,block);
    }

    void build() {
        // findFloor leaves the whole deck clear of the existing world. Only a repair clears blocks.
        if (generation > 1) repair();
        deck();
        for (int s : new int[]{-1,1}) {
            tower(s*75,-59,9,83);
            tower(s*75,59,9,73);
            tower(s*34,-46,7,67);
            tower(s*24,55,6,46);
            arcade(s);
            factory(s);
        }
        hall();
        laboratory();
        throne();
        battle.gates(true);
    }

    private void repair() {
        for (int x=-W;x<=W;x++) for (int z=-D;z<=D;z++) {
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE,origin.getX()+x,origin.getZ()+z)-origin.getY()-1;
            for (int y=Math.min(top, LandmarkKind.PALACE.maxHeight);y>=-2;y--) {
                BlockPos pos = at(x,y,z);
                if (level.isEmptyBlock(pos)) continue;
                if (level.getBlockEntity(pos) instanceof Container storage) storage.clearContent();
                put(x,y,z,AIR);
            }
        }
        AABB box = new AABB(at(-W,0,-D),at(W+1,12,D+1));
        for (BaseNpcEntity npc : level.getEntitiesOfClass(BaseNpcEntity.class,box,
                n -> PalaceBattle.isPalaceNpc(n) && origin.equals(n.station()))) npc.discard();
        for (ArmorStand stand : level.getEntitiesOfClass(ArmorStand.class,box,
                a -> a.getTags().contains("palace_"+origin.asLong()))) stand.discard();
        PalaceWings.removeLabels(level, origin);
    }

    private void deck() {
        for (int x=-W;x<=W;x++) for (int z=-D;z<=D;z++) {
            int a=Math.abs(x), b=Math.abs(z);
            int edge = Math.min(Math.min(W-a,D-b),W+D-14-a-b);
            if (edge < 0) continue;
            put(x,-1,z,edge==0 ? GOLD : DARK);
            Block floor = (Math.floorDiv(x+2,5)+Math.floorDiv(z+2,5))%2==0 ? STONE_BRICKS : SMOOTH_STONE;
            if (a<=8 || b<=8) floor = DARK;
            if (a==9 || b==9) floor = GOLD;
            if (a<=5 && z<-9) floor = a==5 ? GOLD : RED_NETHER_BRICKS;
            if (b<=7 && a>=10 && a<=58) {
                if (b==7 || (b<6 && (a-b)%8==0)) floor = x<0 ? LIGHT_BLUE_CONCRETE : RED_CONCRETE;
                if (b==6 && a%4==0) floor = SEA_LANTERN;
            }
            int r = (int)Math.round(Math.hypot(x,z));
            if (r<=10) floor = r==10 || r==6 ? GOLD : r==9 ? SEA_LANTERN : r<3 ? GILDED_BLACKSTONE : POLISHED_DEEPSLATE;
            if (edge == 0) {
                floor = DARK;
                put(x,1,z, DARK);
                if ((a+b)%4==0) put(x,2,z,SEA_LANTERN);
            } else if (edge == 2) floor = GOLD;
            put(x,0,z,floor);
        }
        for (int s : new int[]{-1,1}) {
            // Reflecting pools, with the water sealed below the path.
            for (int x=13;x<=64;x++) for(int z=25;z<=43;z++) {
                int rim=Math.min(Math.min(x-13,64-x),Math.min(z-25,43-z));
                put(s*x,0,z,rim==0 ? WHITE : rim==1 ? PRISMARINE_BRICKS : WATER);
                if (rim>=2 && (x+z)%8==0) put(s*x,-1,z,SEA_LANTERN);
            }
            for (int z=16;z<=64;z+=8) {
                fill(s*8,1,z,s*8,3,z,CHISELED_QUARTZ_BLOCK);
                put(s*8,4,z,SEA_LANTERN);
                put(s*8,5,z,GOLD);
            }
        }
    }

    private void tower(int x, int z, int r, int h) {
        // Octagonal ribs, luminous window slits, a stepped blue roof and a gilded needle.
        for(int i=-r-1;i<=r+1;i++) for(int k=-r-1;k<=r+1;k++) {
            int a=Math.abs(i), b=Math.abs(k);
            int d=Math.max(Math.max(a,b),(a+b+1)*2/3);
            if (d>r+1) continue;
            boolean rib=a==0 || b==0 || a==b;
            if (d==r) {
                for(int y=1;y<=h;y++) {
                    Block wall = rib ? WHITE : DARK;
                    if ((a==2 || b==2) && y%16>4) wall = y%16==5 ? SEA_LANTERN : CYAN_STAINED_GLASS;
                    if (y%16==2 || y==h) wall=GOLD;
                    put(x+i,y,z+k,wall);
                }
            }
            if (d==r+1) for (int y=2;y<=h;y+=16) put(x+i,y,z+k,rib?SEA_LANTERN:GOLD);
            put(x+i,h,z+k,GOLD);
            if (d>0) {
                int y=h+1+(r+1-d)*2;
                fill(x+i,y,z+k,x+i,y+1,z+k,rib ? GOLD : BLUE_CONCRETE);
            }
        }
        fill(x,h+1,z,x,h+r*2+9,z,GOLD);
        put(x,h+r*2+10,z,SEA_LANTERN);
        put(x,h+r*2+11,z,LIGHTNING_ROD);
    }

    private void column(int x,int z,int height) {
        for (int y=1;y<=height;y++) {
            int w=y<=2 || y>=height-2 ? 2 : 1;
            Block block = y==2 || y==height-2 ? GOLD : w==2 ? DARK : QUARTZ_PILLAR;
            fill(x-w,y,z-w,x+w,y,z+w,block);
            if (y%6==4) for(int s : new int[]{-1,1}) {
                put(x+s,y,z,SEA_LANTERN);
                put(x,y,z+s,SEA_LANTERN);
            }
        }
    }

    private void arcade(int s) {
        for (int z : new int[]{-51,51}) {
            for(int x=46;x<=66;x+=10) column(s*x,z,17);
            fill(s*44,18,z-2,s*68,18,z+2,GOLD);
            fill(s*43,19,z-3,s*69,20,z+3,DARK);
            for (int x=44;x<=68;x+=4) put(s*x,21,z,SEA_LANTERN);
        }
        for (int z=-36;z<=36;z+=12) column(s*82,z,19);
        fill(s*80,20,-38,s*84,20,38,GOLD);
        fill(s*79,21,-39,s*85,22,39,DARK);
    }

    private void hall() {
        tower(0,-59,9,99);
        for (int s : new int[]{-1,1}) {
            for (int z=-55;z<=-15;z+=10) column(22*s,z,27);
            column(13*s,-15,27);
            for (int z=-54;z<=-24;z++) {
                fill(s*23,1,z,s*23,26,z,z%5==0 ? WHITE : BLUE_STAINED_GLASS);
            }
            fill(s*7,1,-57,s*23,27,-57,DARK);
            for(int x=10;x<=20;x+=5) {
                fill(s*x,3,-56,s*x,24,-56,GOLD);
                fill(s*x,6,-55,s*x,22,-55,SEA_LANTERN);
            }
            for(int x=10;x<=23;x++) {
                int drop=Math.abs(x-16)/2;
                fill(s*x,23-drop,-15,s*x,27,-15,WHITE);
                put(s*x,22-drop,-15,GOLD);
            }
            fill(s*12,6,-14,s*14,22,-14,RED_CONCRETE);
            fill(s*13,9,-13,s*13,18,-13,GOLD);
            fill(s*12,15,-13,s*14,15,-13,GOLD);
        }
        for(int x=-26;x<=26;x++) {
            int roof=28+(26-Math.abs(x))/2;
            fill(x,27,-55,x,27,-13,Math.abs(x)%6==0 ? SEA_LANTERN : LIGHT_BLUE_STAINED_GLASS);
            fill(x,roof,-55,x,roof,-12,Math.abs(x)%8==0 ? GOLD : BLUE_STAINED_GLASS);
            fill(x,27,-13,x,roof,-13,DARK);
            put(x,roof,-12,GOLD);
            if (Math.abs(x)<=11) {
                int curve = 26-x*x/18;
                fill(x,curve,-15,x,27,-15,WHITE);
                put(x,curve-1,-15,GOLD);
            }
        }
        // Crown silhouette above the open arch.
        for (int x=-8;x<=8;x++) {
            int h = Math.abs(x)%4==0 ? 6 : Math.abs(x)%2==0 ? 2 : 3;
            fill(x,28,-12,x,28+h,-12,GOLD);
            if (h==6) put(x,35,-12,SEA_LANTERN);
            if (x%4==0) put(x,29,-11,REDSTONE_BLOCK);
        }
        for (int z=-47;z<=-23;z+=12) {
            fill(0,20,z,0,26,z,CHAIN);
            for(int x=-3;x<=3;x++) for(int k=-3;k<=3;k++) {
                if (Math.abs(x)+Math.abs(k)==3) {
                    put(x,19,z+k,GOLD);
                    put(x,18,z+k,SEA_LANTERN);
                }
            }
            fill(-3,19,z,3,19,z,GOLD);
            fill(0,19,z-3,0,19,z+3,GOLD);
        }
    }

    private void factory(int s) {
        Block color=s==1 ? RED_CONCRETE : LIGHT_BLUE_CONCRETE;
        Block light=s==1 ? SHROOMLIGHT : SEA_LANTERN;
        for(int sign : new int[]{-1,1}) {
            fill(26*s,1,16*sign,67*s,15,16*sign,DEEPSLATE_TILES);
            fill(27*s,5,16*sign,66*s,11,16*sign,TINTED_GLASS);
            for(int x=26;x<=66;x+=8) {
                fill(s*x,1,15*sign,s*x,17,17*sign,IRON_BLOCK);
                fill(s*x,2,14*sign,s*x,13,14*sign,color);
            }
            for (int x : new int[]{52,62}) {
                for(int y=16;y<=34;y++) {
                    fill(x*s-1,y,sign*11-1,x*s+1,y,sign*11+1,y%6==0 ? color : y%6==1 ? WHITE : DARK);
                }
                put(x*s,35,sign*11,SOUL_CAMPFIRE);
            }
            fill(26*s,1,9*sign,26*s,15,16*sign,DARK);
            fill(25*s,1,9*sign,25*s,12,10*sign,color);
            fill(25*s,1,8*sign,25*s,10,8*sign,light);
            for (int x=34;x<=58;x+=8) {
                fill(x*s-1,1,10*sign-1,x*s+1,6,10*sign+1,IRON_BLOCK);
                fill(x*s-1,2,10*sign-1,x*s+1,5,10*sign+1,color);
                fill(x*s,3,8*sign,x*s,4,8*sign,light);
                fill(x*s,7,10*sign,x*s,12,10*sign,COPPER_BLOCK);
                fill(x*s,12,0,x*s,12,10*sign,COPPER_BLOCK);
                fill(x*s,9,4*sign,x*s,11,4*sign,IRON_BLOCK);
                put(x*s,8,4*sign,light);
            }
        }
        fill(67*s,1,-16,67*s,16,16,DARK);
        fill(26*s,11,-16,26*s,16,16,DARK);
        fill(25*s,11,-8,25*s,11,8,light);
        fill(25*s,12,-16,25*s,13,16,color);
        for(int z=-17;z<=17;z++) {
            fill(25*s,16,z,68*s,16,z,z%4==0 ? IRON_BLOCK : GRAY_STAINED_GLASS);
            if (z%4==0) fill(26*s,15,z,66*s,15,z,light);
        }
        // Distinct factory crests. A sunburst and a cyan camera lens.
        for (int z=-7;z<=7;z++) for (int y=-6;y<=6;y++) {
            int r=(int)Math.round(Math.hypot(z,y));
            if (s==1 ? r<=4 || (r<=6 && (z==0 || y==0 || Math.abs(z)==Math.abs(y))) : Math.abs(y)<=4) {
                put(25*s,19+y,z,r<=2 ? light : r==3 ? DARK : color);
            }
        }
        for(int x=30;x<=58;x+=4) for(int z=-4;z<=4;z+=4) {
            fill(x*s-1,0,z-1,x*s+1,0,z+1,color);
            put(x*s,0,z,light);
        }
        console(s*28, -11, color, s==1 ? "skibidi" : "camera");
        if (s==1) console(31,-11,ORANGE_CONCRETE,"astro");
    }

    private void laboratory() {
        for (int s : new int[]{-1,1}) {
            Block glass=s==1 ? LIME_STAINED_GLASS : MAGENTA_STAINED_GLASS;
            for (int x : new int[]{5,13}) {
                for (int i=-2;i<=2;i++) for (int k=-2;k<=2;k++) {
                    int r=i*i+k*k;
                    if (r>5) continue;
                    int u=x*s+i, z=k-44;
                    put(u,1,z,IRON_BLOCK);
                    fill(u,2,z,u,10,z,r>=4 ? glass : r==0 ? SEA_LANTERN : WATER);
                    put(u,11,z,IRON_BLOCK);
                }
                fill(x*s,12,-44,x*s,14,-44,COPPER_BLOCK);
            }
            fill(5*s,14,-44,13*s,14,-44,COPPER_BLOCK);
            fill(3*s,1,-38,15*s,1,-38,WHITE);
            for (int x=4;x<=14;x+=5) {
                put(x*s,2,-38,BREWING_STAND);
                if (level.getBlockEntity(at(x*s,2,-38)) instanceof Container c) {
                    for (int i=0;i<3;i++) c.setItem(i,PotionUtils.setPotion(new ItemStack(Items.POTION),Potions.WATER));
                }
            }
            put(11*s,2,-38,WATER_CAULDRON);
            put(12*s,1,-38,BARREL);
            if (level.getBlockEntity(at(12*s,1,-38)) instanceof Container c) {
                Item[] kit = {Items.BLAZE_POWDER,Items.NETHER_WART,Items.SUGAR,Items.RABBIT_FOOT,Items.GLASS_BOTTLE};
                for(int i=0;i<kit.length;i++) c.setItem(i,new ItemStack(kit[i],8));
            }
            console(6*s,-36,s==1?LIME_CONCRETE:MAGENTA_CONCRETE,s==1?"speed":"lift");
        }
    }

    private void console(int x,int z,Block block,String action) {
        put(x,1,z,block);
        put(x,2,z,WARPED_SIGN);
        PalaceControls.link(level, at(x,2,z), origin, generation, action);
        for (Direction face : new Direction[]{Direction.SOUTH, Direction.NORTH}) {
            put(x,1,z+face.getStepZ(),STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACING,face));
        }
    }

    private void throne() {
        fill(-2,0,-27,2,0,-23,GOLD);
        fill(-1,0,-26,1,0,-23,RED_WOOL);
        fill(-1,1,-26,1,3,-26,GOLD);
        fill(0,1,-26,0,3,-26,RED_WOOL);
        put(0,4,-26,GOLD);
        put(0,1,-25,CRIMSON_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.NORTH));
        for(int s : new int[]{-1,1}) {
            put(s,1,-25,GOLD);
            put(s,4,-26,SOUL_LANTERN);
            put(s*2,1,-25,GOLD);
            BaseNpcEntity guard = battle.deploy(s==1?PalaceBattle.MARSHAL:"guard",s==1?"astro_bastion":"canyon_reaper",
                    2.8f, Vec3.atBottomCenterOf(at(5*s,1,-27)), s*42);
            if (s==1 && guard!=null) new PalaceWings(level,origin,generation).build(guard);
        }
        put(-2,1,-24,WARPED_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING,Direction.SOUTH));
        PalaceControls.link(level,at(-2,1,-24),origin,generation,"crown");
        PalaceControls.display(level,origin,true);
        PalaceControls.display(level,origin,false);
        console(2,-25,GOLD,"attack");
        console(3,-18,RED_CONCRETE,"skibidi");
        console(6,-18,ORANGE_CONCRETE,"astro");
        console(-3,-18,LIGHT_BLUE_CONCRETE,"camera");
        console(-6,-18,POLISHED_DEEPSLATE,"clear");
    }
}
