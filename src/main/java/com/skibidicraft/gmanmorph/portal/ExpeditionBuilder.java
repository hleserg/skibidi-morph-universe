package com.skibidicraft.gmanmorph.portal;

import com.skibidicraft.gmanmorph.entity.AstroEntity;
import com.skibidicraft.gmanmorph.morph.GManAbilities;
import com.skibidicraft.gmanmorph.registry.ModEntities;
import com.skibidicraft.gmanmorph.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import static net.minecraft.world.level.block.Blocks.*;

/** All coordinates are relative to the floor. Arrivals face north (negative Z). */
final class ExpeditionBuilder {
    private final ServerLevel level;
    private final BlockPos origin;
    private final LandmarkKind kind;
    private final String tag;
    private final int generation;

    private ExpeditionBuilder(ServerLevel level, BlockPos origin, LandmarkKind kind, int generation) {
        this.generation = generation;
        this.level = level;
        this.origin = origin;
        this.kind = kind;
        this.tag = "gman_site_" + kind.id + "_" + origin.asLong();
    }

    /** Put the entire site above existing structures, including the roots of the floating islands. */
    @Nullable
    static BlockPos findFloor(ServerLevel level, BlockPos center, LandmarkKind kind) {
        int y = center.getY();
        for (int x = -kind.halfX; x <= kind.halfX; x++) {
            for (int z = -kind.halfZ; z <= kind.halfZ; z++) {
                int wx = center.getX() + x, wz = center.getZ() + z;
                if (!level.getWorldBorder().isWithinBounds(new BlockPos(wx, y, wz))) return null;
                y = Math.max(y, level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz));
            }
        }
        y += kind == LandmarkKind.SKY_CITY ? 68 : 3;
        return y + kind.maxHeight < level.getMaxBuildHeight() ? center.atY(y) : null;
    }

    static void build(ServerLevel level, BlockPos pos, LandmarkKind kind, int generation) {
        ExpeditionBuilder site = new ExpeditionBuilder(level, pos, kind, generation);
        site.prepare();
        switch (kind) {
            case RED_CANYON -> site.canyon();
            case SKY_CITY -> site.citadel();
            case FIRE_CRATER -> site.crater();
            case TITAN_VALLEY -> site.valley();
            default -> throw new IllegalArgumentException(kind.id);
        }
    }

    private void prepare() {
        int w = kind.halfX, d = kind.halfZ;
        AABB bounds = new AABB(origin.offset(-w,-18,-d), origin.offset(w+1,kind.maxHeight+1,d+1));
        for (Mob mob : level.getEntitiesOfClass(Mob.class, bounds.inflate(12), m -> m.getTags().contains(tag))) {
            mob.discard();
        }
        boolean floating = kind == LandmarkKind.SKY_CITY;
        for (int x = -w; x <= w; x++) for (int z = -d; z <= d; z++) {
            int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x+origin.getX(), z+origin.getZ()) - origin.getY();
            for (int y = Math.min(kind.maxHeight, surface); y >= (floating ? -17 : -2); y--) {
                BlockPos p = origin.offset(x,y,z);
                if (!level.isEmptyBlock(p)) {
                    if (level.getBlockState(p).is(BARREL) && level.getBlockEntity(p) instanceof Container c) {
                        c.clearContent();
                    }
                    put(x,y,z,AIR);
                }
            }
            if (!floating) {
                for (int y = -3; y > -48 && level.isEmptyBlock(origin.offset(x,y,z)); y--) {
                    put(x,y,z,kind == LandmarkKind.RED_CANYON ? TERRACOTTA : STONE);
                }
                line(x,-2,z,x,-1,z,STONE);
            }
        }
    }

    private void put(int x,int y,int z,Block block) {
        level.setBlock(origin.offset(x,y,z), block.defaultBlockState(),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
    }

    private void line(int x,int y,int z,int x2,int y2,int z2,Block b) {
        for (int i=x; i<=x2; i++) for (int k=z; k<=z2; k++) for (int h=y; h<=y2; h++) put(i,h,k,b);
    }

    private void disk(int x,int y,int z,int r,Block b) {
        for (int i=-r; i<=r; i++) for (int k=-r; k<=r; k++)
            if (i*i+k*k <= r*r+r) put(x+i,y,z+k,b);
    }

    private void supplies(int x, int y, int z, Item... items) {
        put(x,y,z,BARREL);
        if (level.getBlockEntity(origin.offset(x,y,z)) instanceof Container c) {
            for (int i=0; i<items.length; i++) c.setItem(i,new ItemStack(items[i]));
            c.setChanged();
        }
    }

    private void markResident(Mob mob) {
        mob.addTag(tag);
        var data = mob.getPersistentData();
        data.putString("gman_site", kind.id);
        data.putLong("gman_site_pos", origin.asLong());
        data.putInt("gman_site_gen", generation);
    }

    private void spawn(EntityType<AstroEntity> type, int x, int y, int z, int radius) {
        AstroEntity mob = type.create(level);
        if (mob == null) return;
        mob.moveTo(origin.getX()+x+0.5,origin.getY()+y,origin.getZ()+z+0.5,0,0);
        mob.setPersistenceRequired();
        markResident(mob);
        if (type == ModEntities.SENTRY.get()) mob.addTag(GManAbilities.ALLY_TAG);
        mob.restrictTo(mob.blockPosition(),radius);
        level.addFreshEntity(mob);
    }

    private void tree(int x, int y, int z) {
        line(x,y,z,x,y+4,z,OAK_LOG);
        for (int h=3; h<=6; h++) {
            int r = h == 6 ? 1 : 2;
            for (int i=-r;i<=r;i++) for (int k=-r;k<=r;k++) {
                if (i*i+k*k > r*r+1 || (h<5 && i==0 && k==0)) continue;
                level.setBlock(origin.offset(x+i,y+h,z+k),
                        OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true),18);
            }
        }
    }

    private void canyon() {
        for (int x=-35;x<=35;x++) for (int z=-33;z<=33;z++) {
            int a=Math.abs(x), b=Math.abs(z);
            double edge=Math.max(a-23+2*Math.cos(z*.32+x*.12), b-24+3*Math.sin(x*.31));
            int height = edge<=0 ? 0 : (int)Math.min(31, 2+Math.floor(edge/2)*5+3*Math.sin(z*.28+x*.31));
            if (z>=20 && a<=7) height=0;
            put(x,0,z, (x*x+z*13+z*z)%11<2 ? SMOOTH_SANDSTONE : SANDSTONE);
            for (int h=1;h<=height;h++) {
                Block layer = switch (h%14) {
                    case 3, 10 -> TERRACOTTA;
                    case 4, 5 -> RED_TERRACOTTA;
                    case 11 -> RED_SANDSTONE;
                    default -> ORANGE_TERRACOTTA;
                };
                put(x,h,z,layer);
            }
            if (height>0 && (a*89+b*23+x+z)%67==0) {
                put(x,height+1,z,RED_SAND);
                line(x,height+2,z,x,height+3,z,CACTUS);
            }
        }

        // A striped upper walkway and a service gallery are cut into the east cliff.
        for(int z=-27;z<=-5;z++) {
            line(26,11,z,30,11,z,DARK_PRISMARINE);
            line(26,12,z,30,17,z,AIR);
            for (int x:new int[]{25,31}) {
                line(x,11,z,x,18,z,SMOOTH_STONE);
                put(x,13,z,BLUE_CONCRETE);
                put(x,17,z,BLUE_CONCRETE);
            }
            line(26,18,z,30,18,z,z%4==0 ? SEA_LANTERN : IRON_BLOCK);
        }
        line(1,11,-29,30,11,-25,DARK_PRISMARINE);
        line(1,18,-29,30,18,-25,SMOOTH_STONE);
        for (int z:new int[]{-30,-24}) {
            line(1,11,z,31,18,z,SMOOTH_STONE);
            line(1,13,z,31,13,z,BLUE_CONCRETE);
            line(1,17,z,31,17,z,BLUE_CONCRETE);
            line(2,14,z,10,16,z,LIGHT_BLUE_STAINED_GLASS);
        }
        line(1,12,-29,30,17,-25,AIR);
        line(26,12,-25,30,17,-23,AIR);
        line(0,11,-30,0,18,-24,IRON_BLOCK);
        for(int x=2;x<30;x+=4) put(x,18,-27,SEA_LANTERN);
        supplies(2,12,-27,ModItems.GMAN_SHIELD.get(),ModItems.GMAN_ASTRO_GAUNTLET.get());

        // Rail bridge, access ladders and two service tunnels in the cliffs.
        for(int x=-33;x<=33;x++) {
            line(x,11,-7,x,11,-3,DEEPSLATE_TILES);
            for (int z : new int[]{-7,-3}) {
                put(x,11,z,(x&2)==0 ? YELLOW_CONCRETE : BLACK_CONCRETE);
                level.setBlock(origin.offset(x,12,z),IRON_BARS.defaultBlockState()
                        .setValue(CrossCollisionBlock.EAST,true).setValue(CrossCollisionBlock.WEST,true),18);
                int sag=14+(x*x/180);
                put(x,sag,z,BLACKSTONE);
                if (x%5==0) line(x,13,z,x,sag-1,z,CHAIN);
            }
            if (Math.abs(x)>19) {
                line(x,12,-7,x,17,-3,AIR);
                line(x,18,-7,x,18,-3,x%4==0 ? SEA_LANTERN : POLISHED_DEEPSLATE);
                for (int z : new int[]{-8,-2}) line(x,12,z,x,17,z,DEEPSLATE_BRICKS);
            }
        }
        for (int s : new int[]{-1,1}) {
            int x=18*s;
            for (int z : new int[]{-7,-3}) {
                line(x,1,z,x,17,z,POLISHED_BLACKSTONE_BRICKS);
                put(x,18,z,REDSTONE_BLOCK);
            }
            line(x,1,-4,x,10,-4,IRON_BLOCK);
            for(int y=1;y<=12;y++) level.setBlock(origin.offset(x,y,-3),
                    LADDER.defaultBlockState().setValue(LadderBlock.FACING,Direction.SOUTH),18);
            put(x,11,-4,IRON_BLOCK);
            put(x,12,-4,IRON_BLOCK);
        }
        line(26,12,-8,30,17,-7,AIR);
        for (int z:new int[]{-7,-3}) {
            for(int x : new int[]{-19,19}) put(x,12,z,AIR);
        }
        container(-19,1,7,BLUE_CONCRETE,LIGHT_BLUE_TERRACOTTA);
        container(-12,1,2,YELLOW_CONCRETE,ORANGE_CONCRETE);
        container(11,1,11,ORANGE_CONCRETE,YELLOW_CONCRETE);
        container(15,1,-16,LIME_TERRACOTTA,GREEN_CONCRETE);
        container(-18,1,-18,RED_CONCRETE,RED_TERRACOTTA);
        container(-18,6,-18,YELLOW_CONCRETE,ORANGE_CONCRETE);
        for (int i=0;i<4;i++) {
            line(11+i,6,14,11+i,6,16,BARREL);
            if(i%2==0) put(11+i,7,15,BARREL);
        }
        for(int x=-19;x<=19;x+=3) {
            for(int z : new int[]{-21,20}) {
                if(Math.abs(x)<6) continue;
                put(x,1,z,DEAD_BUSH);
                put(x+1,1,z,MOSS_BLOCK);
            }
        }
        // Sand drifts, storage stacks and tire marks frame the open fighting lane.
        for(int s:new int[]{-1,1}) {
            for(int z=-17;z<=18;z++) {
                int x=s*(4+Math.round(1.7f*(float)Math.sin(z*.28)));
                if(z%5!=0) put(x,0,z,SMOOTH_SANDSTONE);
                if(z%3==0) put(x+s,0,z,CUT_SANDSTONE);
                if(z%4==0) {
                    int edge=s*(20+Math.abs(z%3));
                    put(edge,1,z,RED_SANDSTONE_SLAB);
                    put(edge,1,z+1,DEAD_BUSH);
                }
            }
            line(s*8-1,1,-1,s*8+1,2,1,BARREL);
            line(s*8,3,0,s*8+1,3,1,BARREL);
            line(s*13-2,0,-1,s*13+2,0,0,POLISHED_ANDESITE);
        }
        for(int z=-14;z<=-8;z++) {
            put(15,2,z,z%3==0 ? SEA_LANTERN : PURPLE_STAINED_GLASS);
            put(15,3,z,BLUE_STAINED_GLASS);
        }
        lab();
        spawn(ModEntities.REAPER.get(),0,5,3,21);
        spawn(ModEntities.WALKER.get(),6,1,-16,16);
    }

    private void container(int x,int y,int z,Block body,Block rib) {
        line(x,y,z,x+4,y+4,z+10,body);
        for(int k=0;k<=10;k+=2) {
            line(x,y,z+k,x,y+4,z+k,rib);
            line(x+4,y,z+k,x+4,y+4,z+k,rib);
        }
        line(x+1,y+1,z+1,x+3,y+3,z+10,AIR);
        line(x,y,z+10,x+4,y,z+10,POLISHED_ANDESITE);
        line(x,y+4,z+10,x+4,y+4,z+10,POLISHED_ANDESITE);
        put(x+2,y+3,z+1,SEA_LANTERN);
        supplies(x+2,y+1,z+2,Items.GOLDEN_APPLE,Items.CROSSBOW,Items.ARROW);
    }

    private void lab() {
        line(-13,0,-32,13,9,-20,SMOOTH_STONE);
        line(-12,1,-31,12,8,-21,AIR);
        line(-12,0,-31,12,0,-21,DEEPSLATE_TILES);
        line(-4,1,-21,4,6,-20,AIR);
        for(int x=-5;x<=5;x++) put(x,7,-19,(x&1)==0 ? YELLOW_CONCRETE : BLACK_CONCRETE);
        for(int s : new int[]{-1,1}) {
            line(s*5,1,-19,s*5,6,-19,POLISHED_BLACKSTONE);
            line(s*5,2,-19,s*5,5,-19,SEA_LANTERN);
            line(s*4,1,-31,s*4,4,-25,LIGHT_BLUE_STAINED_GLASS);
            line(s*4,5,-31,s*4,5,-21,BLUE_CONCRETE);
            for(int z=-30;z<=-22;z+=3) {
                put(s*3,8,z,SEA_LANTERN);
                put(s*10,1,z,IRON_BLOCK);
                put(s*10,2,z,BREWING_STAND);
            }
            line(s*10-1,2,-20,s*10+1,5,-20,CYAN_STAINED_GLASS);
        }
        line(-3,2,-31,3,5,-31,BLACK_CONCRETE);
        line(-2,3,-30,2,4,-30,LIME_STAINED_GLASS);
        put(0,4,-31,SEA_LANTERN);
        supplies(0,1,-29,ModItems.REAPER_EGG.get(),ModItems.WALKER_EGG.get(),ModItems.GMAN_LASER_CANNON.get());
        put(2,1,-29,CRAFTING_TABLE);
        put(-2,1,-29,SMITHING_TABLE);
    }

    private void island(int cz, int radius, Block top) {
        for(int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++) {
            double dist=Math.hypot(x,z);
            if (dist>radius) continue;
            int depth=(int)(2+(radius-dist)*.47 + Math.sin(x*.68)*Math.cos(z*.52));
            line(x,-depth,z+cz,x,-2,z+cz,DEEPSLATE);
            put(x,-1,z+cz,DIRT);
            put(x,0,z+cz,dist>radius-1 ? QUARTZ_BRICKS : top);
            if (dist>radius-1 && Math.abs(x)>2) put(x,1,z+cz,QUARTZ_SLAB);
        }
    }

    private void citadel() {
        island(9,26,GRASS_BLOCK);
        island(-32,13,END_STONE_BRICKS);
        for (int s : new int[]{-1,1}) {
            for (int z : new int[]{-4,9,21}) {
                tree(19*s,1,z);
                tree(15*s,1,z+3);
            }
            for (int z=13;z<=28;z+=4) {
                put(5*s,1,z,QUARTZ_PILLAR);
                put(5*s,2,z,SEA_LANTERN);
                put(5*s,3,z,AMETHYST_CLUSTER);
            }
            for(int x=11; x<=17; x+=2) {
                for(int z=19;z<=25;z+=2) {
                    if(x*x+(z-9)*(z-9)<490) put(s*x,1,z,(x+z)%4==0 ? ALLIUM : WHITE_TULIP);
                }
            }
            line(7*s,1,14,7*s,1,23,FLOWERING_AZALEA);
            line(9*s,1,14,9*s,1,23,FLOWERING_AZALEA);
            line(8*s,0,14,8*s,0,23,WATER);
        }
        line(-3,0,-12,3,0,32,SMOOTH_QUARTZ);
        line(-1,0,-9,1,0,31,PURPLE_CONCRETE);
        for (int z=12;z<=30;z+=3) {
            for (int s : new int[]{-1,1}) put(s*2,0,z,GOLD_BLOCK);
        }
        // Open, usable great hall with two gates and a raised lantern dome.
        line(-11,0,-8,11,0,10,QUARTZ_BRICKS);
        for (int s : new int[]{-1,1}) {
            for (int z=-8;z<=10;z++) {
                line(11*s,1,z,11*s,11,z,z%4==0 ? QUARTZ_PILLAR : LIGHT_BLUE_STAINED_GLASS);
            }
            for (int x=-10;x<=10;x++) {
                int z=1+s*9;
                int gap=Math.abs(x)<=3 ? 9-Math.abs(x) : 1;
                line(x,gap,z,x,11,z,QUARTZ_BRICKS);
                if (Math.abs(x)==4 || Math.abs(x)==8) line(x,1,z+s,x,12,z+s,QUARTZ_PILLAR);
                if (gap>1) put(x,gap,z+s,GOLD_BLOCK);
            }
            tower(s*11,9,4,14);
            tower(s*11,-7,4,18);
            tower(s*20,13,3,10);
            tower(s*6,-4,2,23);
        }
        line(-12,12,-9,12,12,11,SMOOTH_QUARTZ);
        for (int i=0;i<6;i++) {
            int w=11-i;
            for (int s : new int[]{-1,1}) {
                line(-w,13+i,1+s*(w-2),w,13+i,1+s*(w-2),PURPLE_CONCRETE);
                line(s*w,13+i,3-w,s*w,13+i,w-1,PURPLE_CONCRETE);
            }
        }
        tower(0,1,5,24);
        line(-3,1,-9,3,10,10,AIR);
        // Keep both gates clear under the towers, with a bright arch on the outside.
        line(-1,0,-8,1,0,10,PURPLE_CONCRETE);
        for(int s:new int[]{-1,1}) {
            for(int x=-3;x<=3;x++) {
                int gap=9-Math.abs(x);
                line(x,gap,1+s*9,x,11,1+s*9,QUARTZ_BRICKS);
                put(x,gap,1+s*10,x==0 ? SEA_LANTERN : GOLD_BLOCK);
            }
            for (int h:new int[]{3,9}) {
                line(s*6,h,10,s*6,h+1,10,PURPLE_STAINED_GLASS);
                put(s*6,h-1,11,QUARTZ_SLAB);
            }
            line(s*6,4,11,s*6,8,11,PURPLE_CONCRETE);
            put(s*6,6,12,GOLD_BLOCK);
        }
        for(int z=-6;z<=6;z+=4) for(int s:new int[]{-1,1}) {
            line(s*4,1,z,s*4,9,z,QUARTZ_PILLAR);
            put(s*4,10,z,SEA_LANTERN);
            put(s*4,11,z,GOLD_BLOCK);
        }
        for(int x=-4;x<=4;x++) for(int z=11;z<=13;z++) {
            if (Math.abs(x)>1) put(x,0,z,DIAMOND_BLOCK);
        }
        for(int s:new int[]{-1,1}) {
            put(s*3,1,12,GOLD_BLOCK);
            put(s*3,2,12,SEA_LANTERN);
            put(s*3,3,12,AMETHYST_CLUSTER);
        }
        supplies(0,1,12,ModItems.DIVINE_PICKAXE.get(),ModItems.DIVINE_BLADE.get(),ModItems.VOID_SHARD.get(),
                Items.ENCHANTED_GOLDEN_APPLE,ModItems.SENTRY_EGG.get());
        line(-2,1,6,-2,1,8,BOOKSHELF);
        put(-2,1,5,ENCHANTING_TABLE);
        put(2,1,5,ENDER_CHEST);
        put(2,1,6,CRAFTING_TABLE);
        put(2,1,7,ANVIL);
        put(2,1,8,BLAST_FURNACE);
        for (int s : new int[]{-1,1}) {
            var bed = PURPLE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
            level.setBlock(origin.offset(2*s,1,-2), bed.setValue(BedBlock.PART, BedPart.HEAD), 18);
            level.setBlock(origin.offset(2*s,1,-1), bed.setValue(BedBlock.PART, BedPart.FOOT), 18);
            put(2*s,1,-3,CHEST);
        }
        spawn(ModEntities.SENTRY.get(),-12,3,16,12);
        spawn(ModEntities.SENTRY.get(),12,3,16,12);
        trial();
    }

    private void tower(int x,int z,int r,int h) {
        for (int i=-r;i<=r;i++) for (int k=-r;k<=r;k++) {
            double d=Math.hypot(i,k);
            if(d>r+.35 || d<=r-.85) continue;
            for(int y=1;y<h;y++) {
                boolean window=y%6>=2 && y%6<=4 && (i==0 || k==0);
                put(x+i,y,z+k,window ? CYAN_STAINED_GLASS : (i==0 || k==0) ? QUARTZ_PILLAR : QUARTZ_BRICKS);
            }
        }
        disk(x,h,z,r+1,SMOOTH_QUARTZ);
        disk(x,h+1,z,r,GOLD_BLOCK);
        for(int n=0;n<r*2;n++) disk(x,h+2+n,z,r-n/2,n%2==0 ? PURPLE_CONCRETE : AMETHYST_BLOCK);
        line(x,h+2+r*2,z,x,h+3+r*2,z,END_ROD);
        put(x,h+4+r*2,z,GOLD_BLOCK);
    }

    private void trial() {
        // Stepping stones over lava. A narrow side walkway lets non-flying players return.
        line(-4,-1,-24,4,-1,-12,OBSIDIAN);
        for (int z=-24;z<=-12;z++) {
            line(-3,0,z,3,0,z,LAVA);
            for (int s:new int[]{-1,1}) {
                put(s*4,0,z,OBSIDIAN);
                if(z%3==0) put(s*4,0,z,SEA_LANTERN);
            }
        }
        for(int i=0;i<=6;i++) {
            int x=(i%3)-1;
            line(x,1,-12-i*2,x+1,1,-12-i*2,CRYING_OBSIDIAN);
        }
        for(int k=0;k<12;k++) {
            int x=(int)Math.round(11*Math.cos(Math.PI*k/6));
            int z=-32+(int)Math.round(11*Math.sin(Math.PI*k/6));
            if(z>-25 && Math.abs(x)<6) continue;
            line(x,1,z,x,6,z,PURPUR_PILLAR);
            put(x,7,z,SEA_LANTERN);
            put(x,8,z,AMETHYST_BLOCK);
        }
        disk(0,0,-32,7,PURPUR_BLOCK);
        disk(0,0,-32,5,OBSIDIAN);
        disk(0,0,-32,3,CRYING_OBSIDIAN);
        spawn(ModEntities.PRISM.get(),0,4,-32,10);
        for (int s:new int[]{-1,1}) {
            Zombie guard=EntityType.ZOMBIE.create(level);
            if (guard==null) continue;
            guard.setCustomName(Component.translatable("entity.gman_morph.void_guard"));
            guard.moveTo(origin.getX()+s*6+.5,origin.getY()+1,origin.getZ()-30+.5,0,0);
            markResident(guard);
            guard.addTag("gman_void_guard");
            guard.setPersistenceRequired();
            guard.restrictTo(guard.blockPosition(),11);
            guard.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.NETHERITE_HELMET));
            guard.getItemBySlot(EquipmentSlot.HEAD).getOrCreateTag().putBoolean("Unbreakable",true);
            guard.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.NETHERITE_CHESTPLATE));
            guard.setItemSlot(EquipmentSlot.LEGS,new ItemStack(Items.NETHERITE_LEGGINGS));
            guard.setItemSlot(EquipmentSlot.FEET,new ItemStack(Items.NETHERITE_BOOTS));
            guard.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.NETHERITE_SWORD));
            for (EquipmentSlot slot:EquipmentSlot.values()) if (!guard.getItemBySlot(slot).isEmpty()) {
                guard.getItemBySlot(slot).enchant(Enchantments.UNBREAKING,3);
                guard.setDropChance(slot,0);
            }
            level.addFreshEntity(guard);
        }
        supplies(0,1,-42,ModItems.PRISM_EGG.get(),Items.NETHER_STAR,Items.ELYTRA,Items.FIREWORK_ROCKET);
    }

    private void crater() {
        for(int x=-33;x<=33;x++) for(int z=-33;z<=33;z++) {
            double r=Math.hypot(x,z)+1.4*Math.cos(x*.45)*Math.cos(z*.32);
            int h = r<14 ? -1 : Math.max(0,(int)((r-21)*.83+2*Math.sin(x*.3)+1));
            if (Math.abs(x)<=4 || Math.abs(z)<=3) h=Math.min(h,0);
            line(x,0,z,x,h,z,RED_SANDSTONE);
            if (h<0) put(x,0,z,(x*x+z*z)%7==0 ? MAGMA_BLOCK : LAVA);
            else put(x,h,z,r<16 ? BLACKSTONE : ORANGE_TERRACOTTA);
        }
        disk(0,1,0,6,POLISHED_BLACKSTONE_BRICKS);
        disk(0,1,0,4,IRON_BLOCK);
        disk(0,1,0,3,BLACK_CONCRETE);
        for (int i=-21;i<=21;i++) {
            line(i,1,-1,i,1,1,DEEPSLATE_TILES);
            line(-1,1,i,1,1,i,DEEPSLATE_TILES);
            if (Math.abs(i)>5) for(int s:new int[]{-1,1}) {
                put(i,1,s*2,i%4==0 ? SHROOMLIGHT : YELLOW_CONCRETE);
                put(s*2,1,i,i%4==0 ? SHROOMLIGHT : YELLOW_CONCRETE);
            }
        }
        for(int s:new int[]{-1,1}) for(int t:new int[]{-1,1}) {
            int x=s*17, z=t*16;
            disk(x,6,z,5,POLISHED_DEEPSLATE);
            for(int i=-2;i<=2;i+=4) for(int k=-2;k<=2;k+=4)
                line(x+i,1,z+k,x+i,16,z+k,IRON_BARS);
            for(int h=8;h<=16;h+=4) disk(x,h,z,3,h==12 ? WHITE_CONCRETE : RED_CONCRETE);
            line(x,16,z,x,24,z,IRON_BARS);
            put(x,25,z,REDSTONE_BLOCK);
            for(int i=-3;i<=3;i++) {
                int y=19+Math.abs(i)/2;
                line(x+i,y,z-1,x+i,y,z+1,QUARTZ_BLOCK);
            }
        }
        for (int s : new int[]{-1,1}) {
            // Communications trucks on the two service roads.
            int z=s*30;
            line(-3,1,z-1,3,2,z+1,IRON_BLOCK);
            line(-3,3,z-1,1,4,z+1,WHITE_CONCRETE);
            line(2,3,z-1,3,3,z+1,BLACK_STAINED_GLASS);
            line(2,4,z-1,3,4,z+1,SMOOTH_STONE_SLAB);
            for(int t:new int[]{-1,1}) {
                put(-2,1,z+2*t,BLACK_CONCRETE);
                put(2,1,z+2*t,BLACK_CONCRETE);
                put(3,2,z+t,SEA_LANTERN);
            }
            put(0,5,z,LIGHTNING_ROD);
        }
        for(int s:new int[]{-1,1}) {
            spawn(ModEntities.WALKER.get(),s*17,2,0,16);
            spawn(ModEntities.ASTRO_INTERCEPTOR.get(),s*12,10,-10,20);
        }
        supplies(0,2,0,ModItems.WALKER_EGG.get(),ModItems.GMAN_ORB_LAUNCHER.get(),Items.NETHERITE_INGOT);
    }

    private void valley() {
        for(int x=-35;x<=35;x++) for(int z=-33;z<=33;z++) {
            double edge=Math.max(Math.abs(x)-18,Math.abs(z)-25);
            int h=Math.max(0,(int)(edge*(1.15+.34*Math.cos(z*.25)+.14*Math.sin(x*.65))));
            h=(int)(h*Math.min(1,Math.max(0,Math.abs(z)-5)/7.0));
            if (Math.abs(x)<=3 && z>18) h=0;
            line(x,0,z,x,h,z,STONE);
            put(x,h,z,h>18 ? SNOW_BLOCK : h>12 ? ANDESITE : GRASS_BLOCK);
            if (Math.abs(z-2*Math.sin(x*.21))<=3) put(x,0,z,WATER);
            else if (h>2 && h<11 && x%6==0 && z%8==0) tree(x,h+1,z);
        }
        line(-3,1,-9,3,1,9,SPRUCE_PLANKS);
        for(int s:new int[]{-1,1}) {
            for(int z=-8;z<=8;z++) {
                level.setBlock(origin.offset(s*3,2,z),SPRUCE_FENCE.defaultBlockState()
                        .setValue(CrossCollisionBlock.NORTH,true).setValue(CrossCollisionBlock.SOUTH,true),18);
                if (z%4==0) {
                    line(s*3,0,z,s*3,3,z,SPRUCE_LOG);
                    put(s*3,4,z,LANTERN);
                }
            }
            int x=13*s;
            line(x-3,1,-23,x+3,16,-20,BLACK_CONCRETE);
            for(int h=4;h<=14;h+=5) {
                line(x-2,h-2,-19,x+2,h+2,-19,GRAY_CONCRETE);
                line(x-1,h-1,-18,x+1,h+1,-18,BLACKSTONE);
                put(x,h,-17,REDSTONE_BLOCK);
            }
            line(x-3,17,-23,x+3,17,-20,RED_CONCRETE);
            supplies(s*6,1,21,ModItems.WATCHMAN_EGG.get(),ModItems.SENTRY_EGG.get(),ModItems.DIVINE_BLADE.get());
        }
        for(int z=10;z<=26;z++) line(-2,0,z,2,0,z,COARSE_DIRT);
        for(int x:new int[]{-15,-9,9,15}) for(int z:new int[]{11,18,24}) tree(x,1,z);
        disk(0,0,-16,8,DEEPSLATE_TILES);
        disk(0,0,-16,6,RED_CONCRETE);
        disk(0,0,-16,5,POLISHED_BLACKSTONE);
        spawn(ModEntities.WATCHMAN.get(),0,1,-16,32);
    }
}
