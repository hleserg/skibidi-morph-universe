package com.skibidicraft.gmanmorph.portal;

import com.skibidicraft.gmanmorph.block.BanquetBlock;
import com.skibidicraft.gmanmorph.block.BanquetBlock.Dish;
import com.skibidicraft.gmanmorph.registry.ModBlocks;
import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.morph.CharacterRegistry;
import com.skibidicraft.gmanmorph.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static net.minecraft.world.level.block.Blocks.*;

/** Two walk-in wings on the unused deck. The existing throne, consoles and lab tanks stay in place. */
final class PalaceWings {
    private static final String BUILT = "gman_palace_wings";
    private static final String SERVED = "gman_palace_banquet";
    private static final Block GOLD = GOLD_BLOCK, DARK = POLISHED_BLACKSTONE_BRICKS;
    private static final int ROOM = 37;
    private final ServerLevel level;
    private final BlockPos base;
    private final int generation;
    private final PalaceBattle battle;

    PalaceWings(ServerLevel level, BlockPos base, int generation) {
        this.level=level;
        this.base=base;
        this.generation=generation;
        this.battle=new PalaceBattle(level,base,generation);
    }

    // The marshal belongs to one generation of one site, including old copies made with "+".
    static void upgrade(ServerLevel level, BlockPos base, BaseNpcEntity marshal) {
        if (marshal.getPersistentData().getBoolean(SERVED) || level.getNearestPlayer(marshal,60)==null) return;
        var current = CityPortalSavedData.get(level.getServer().overworld()).landmarks.get(LandmarkKind.PALACE.id);
        if (current!=null && current.pos.equals(base) && current.resetGen>marshal.generation()) return;
        new PalaceWings(level,base,marshal.generation()).build(marshal);
    }

    void build(BaseNpcEntity marshal) {
        var data=marshal.getPersistentData();
        if (!data.getBoolean(BUILT)) {
            shell(-1);
            shell(1);
            suite();
            barracks();
            laboratory();
            directions();
            data.putBoolean(BUILT,true);
        }
        // A 3.20 palace already has its residents, lab and supplies. Add only the banquet.
        if (!data.getBoolean(SERVED) && banquet()) data.putBoolean(SERVED,true);
    }

    private boolean banquet() {
        // Leave the central rug, passage, bed and barrels accessible. Try the other side if occupied.
        for (int x : new int[]{-31,-30,-44}) {
            BlockPos start=at(x,2,-29), end=at(x+1,3,-25);
            if (!level.getEntitiesOfClass(ServerPlayer.class,new AABB(start,end.offset(1,1,1))).isEmpty()) continue;
            if (!BlockPos.betweenClosedStream(start,end).allMatch(level::isEmptyBlock)) continue;
            fill(x,2,-29,x+1,2,-25,ModBlocks.PALACE_TABLE.get());
            int front=x==-44?x+1:x, back=x==-44?x:x+1;
            BlockState serving=ModBlocks.BANQUET.get().defaultBlockState();
            Dish[] menu={Dish.LEMONADE,Dish.PIZZA,Dish.BURGER,Dish.ROLLS,Dish.JUICE};
            for(int i=0;i<menu.length;i++) {
                place(front,3,i-29,serving.setValue(BanquetBlock.DISH,menu[i]));
            }
            // Keep each can visible over a low dish, clear of the taller burger.
            for(int z : new int[]{-28,-26}) place(back,3,z,serving.setValue(BanquetBlock.DISH,Dish.COLA));
            put(back,3,-27,POTTED_RED_TULIP);
            for(int z : new int[]{-29,-25}) {
                place(back,3,z,YELLOW_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES,3)
                        .setValue(CandleBlock.LIT,true));
            }
            label(back,4.7,-27,"banquet",1.65f,ChatFormatting.YELLOW,9);
            return true;
        }
        return false;
    }

    private BlockPos at(int x,int y,int z) { return base.offset(x,y,z); }

    private boolean place(int x,int y,int z,BlockState state) {
        BlockPos p=at(x,y,z);
        return level.isEmptyBlock(p) && level.setBlock(p,state,Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private boolean put(int x,int y,int z,Block block) { return place(x,y,z,block.defaultBlockState()); }

    private void fill(int x,int y,int z,int x2,int y2,int z2,Block b) {
        for(int i=Math.min(x,x2);i<=Math.max(x,x2);i++)
            for(int k=Math.min(z,z2);k<=Math.max(z,z2);k++)
                for(int h=y;h<=y2;h++) put(i,h,k,b);
    }

    private void stock(int x,int y,int z,Item... items) {
        // Never refill or replace a player's storage on an existing deck.
        if (!place(x,y,z,BARREL.defaultBlockState().setValue(BarrelBlock.FACING,Direction.UP))
                || !(level.getBlockEntity(at(x,y,z)) instanceof Container c)) return;
        for(int i=0;i<items.length;i++) c.setItem(i,new ItemStack(items[i],Math.min(items[i].getMaxStackSize(),32)));
        c.setChanged();
    }

    private void bed(int x,int z,Block color) {
        if (!level.isEmptyBlock(at(x,2,z)) || !level.isEmptyBlock(at(x,2,z+1))) return;
        var bed=color.defaultBlockState().setValue(BedBlock.FACING,Direction.NORTH);
        place(x,2,z,bed.setValue(BedBlock.PART,BedPart.HEAD));
        place(x,2,z+1,bed.setValue(BedBlock.PART,BedPart.FOOT));
    }

    private void shell(int side) {
        boolean royal=side<0;
        Block trim=royal?GOLD:RED_NETHER_BRICKS;
        Block wall=royal?GOLD:DARK;
        // The extra floor sits on top of the original deck. Enter through the wide aisle between columns.
        for(int u=-12;u<=12;u++) for(int v=-9;v<=9;v++) {
            int x=side*(ROOM+u), z=v-28;
            boolean edge=Math.abs(u)==12 || Math.abs(v)==9;
            boolean rib=edge && (Math.abs(u)==12 ? v%4==0 : u%5==0);
            boolean opening=u==-12 && v>=5 && v<=8;
            put(x,1,z,royal?GOLD:Math.abs(u)==6?GOLD:POLISHED_DEEPSLATE);
            put(x,13,z,(Math.abs(u)==10 || Math.abs(v)==7) && (u+v)%3==0 ? SEA_LANTERN : trim);
            if (!edge) continue;
            for(int y=2;y<=12;y++) {
                if (opening && y<=6) continue;
                Block material = rib && (y==4 || y==10) ? SEA_LANTERN : y==3 || y==11 ? trim : wall;
                put(x,y,z,material);
            }
            put(x,14,z,trim);
            if (rib) put(x,15,z,royal ? LANTERN : SOUL_LANTERN);
        }
        for(int z=-23;z<=-20;z++) place(side*24,1,z,QUARTZ_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING,royal?Direction.WEST:Direction.EAST));
        for(int s : new int[]{-1,1}) {
            for(int u=-10;u<=10;u+=5) {
                if(u==-10 && s==1) continue; // Leave the doorway clear from the stairs to the room.
                int x=side*(ROOM+u);
                fill(x,2,-28+8*s,x,11,-28+8*s,royal?GOLD:IRON_BLOCK);
                put(x,12,-28+8*s,SHROOMLIGHT);
                put(x,6,-28+7*s,royal?GLOWSTONE:REDSTONE_BLOCK);
            }
        }
        // The tall hall columns used to hide the ends of the names. Hang them in front.
        fill(side*20,6,-24,side*21,8,-16,wall);
        fill(side*20,7,-24,side*21,7,-16,trim);
        for(int z : new int[]{-24,-16}) {
            put(side*20,5,z,SEA_LANTERN);
            put(side*20,9,z,royal?LANTERN:SOUL_LANTERN);
        }
        console(side*28,2,-24,DARK,"throne");
        label(side*19,6.8,-20,royal?"bedroom":"barracks",3.3f,royal?ChatFormatting.GOLD:ChatFormatting.RED,26);
    }

    private void suite() {
        int cx=-ROOM;
        // A crown mosaic, four-poster bed with red drapes and three usable mattresses.
        for(int dx=-4;dx<=4;dx++) {
            int top=dx%4==0?10:dx%2==0?9:7;
            fill(cx+dx,6,-35,cx+dx,top,-35,RED_WOOL);
            if (top>7) put(cx+dx,top+1,-35,DIAMOND_BLOCK);
            put(cx+dx,5,-35,GOLD);
        }
        for(int s : new int[]{-1,1}) {
            for(int z : new int[]{-35,-31}) {
                int x=cx+2*s;
                fill(x,2,z,x,6,z,GOLD);
                put(x,7,z,LANTERN);
            }
            fill(cx+2*s,6,-34,cx+2*s,6,-32,RED_WOOL);
            put(cx+4*s,2,-34,GOLD);
            put(cx+4*s,3,-34,POTTED_RED_TULIP);
            put(cx+5*s,2,-34,GLOWSTONE);
            put(cx+5*s,3,-34,LANTERN);
            for (int z : new int[]{-31,-25,-22}) {
                if (s==1 && z==-22) continue; // Three clear lanes behind the west staircase.
                fill(cx+11*s,2,z,cx+11*s,9,z,GOLD);
                put(cx+10*s,6,z,AMETHYST_BLOCK);
                put(cx+10*s,7,z,LANTERN);
            }
        }
        for(int u=-1;u<=1;u++) {
            bed(cx+u,-34,RED_BED);
            fill(cx+u,2,-35,cx+u,4,-35,u==0 ? RED_WOOL : RED_NETHER_BRICKS);
            if(u!=0) place(cx+u,4,-34,RED_WALL_BANNER.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.WallBannerBlock.FACING,Direction.SOUTH));
            put(cx+u,6,-31,GOLD);
            fill(cx+u,6,-34,cx+u,6,-32,RED_WOOL);
        }
        for(int x=-5;x<=5;x++) for(int z=-31;z<=-21;z++) {
            int d=Math.abs(x)+Math.abs(z+26);
            if (d<=6) put(cx+x,2,z,d==6 || d==2 ? YELLOW_CARPET : RED_CARPET);
        }
        // Three tiers of hanging lights.
        fill(cx,10,-26,cx,12,-26,CHAIN);
        for(int x=-3;x<=3;x++) for(int z=-3;z<=3;z++) {
            int r=Math.abs(x)+Math.abs(z);
            if(r>3) continue;
            if(r==3 || x==0 || z==0) put(cx+x,9,-26+z,GOLD);
            if(r==3 || r==0) {
                put(cx+x,8,-26+z,GLOWSTONE);
                if(x==0 || z==0) put(cx+x,7,-26+z,END_ROD);
            }
        }
        // A usable enchanting alcove, worktables, rare gear and projectiles.
        for(int z=-30;z<=-26;z++) fill(-48,2,z,-48,4,z,BOOKSHELF);
        for(int z : new int[]{-30,-26}) fill(-47,2,z,-45,3,z,BOOKSHELF);
        put(-46,2,-28,ENCHANTING_TABLE);
        Block[] work={CRAFTING_TABLE,SMITHING_TABLE,ANVIL,CARTOGRAPHY_TABLE,LOOM,FLETCHING_TABLE};
        for(int i=0;i<work.length;i++) put(-45+i,2,-21,work[i]);
        stock(-30,2,-32,Items.GOLDEN_APPLE,Items.ENCHANTED_GOLDEN_APPLE,Items.GOLDEN_CARROT,Items.COOKED_BEEF,
                Items.TOTEM_OF_UNDYING,Items.EXPERIENCE_BOTTLE,Items.LAPIS_LAZULI,Items.DIAMOND,Items.EMERALD);
        stock(-30,2,-31,Items.NETHERITE_HELMET,Items.NETHERITE_CHESTPLATE,Items.NETHERITE_LEGGINGS,Items.NETHERITE_BOOTS,
                Items.NETHERITE_PICKAXE,Items.NETHERITE_SWORD,Items.ELYTRA,Items.FIREWORK_ROCKET,Items.SPYGLASS);
        stock(-30,2,-30,ModItems.GMAN_ORB_LAUNCHER.get(),Items.FIRE_CHARGE,Items.FIRE_CHARGE,Items.FIRE_CHARGE,
                Items.DISPENSER,Items.LEVER,Items.ENDER_PEARL,Items.FIREWORK_STAR,Items.SNOWBALL);
        label(-30,3.8,-31,"treasury",2f,ChatFormatting.GOLD,12);
        label(-43,3.8,-21,"workshop",2f,ChatFormatting.YELLOW,12);
    }

    private void barracks() {
        String form = CharacterRegistry.byId("skibidi_toilet").isAvailable() ? "skibidi_toilet" : "canyon_reaper";
        for(int i=0;i<6;i++) {
            int x=28+i*3;
            bed(x,-35,RED_BED);
            stock(x+1,2,-34,Items.SHIELD,Items.IRON_SWORD,Items.BREAD,Items.CROSSBOW,Items.ARROW);
            put(x+1,3,-34,LANTERN);
            fill(x,4,-35,x,9,-35,RED_WOOL);
            put(x,10,-35,GOLD);
            if(level.isEmptyBlock(at(x,2,-32))) {
                battle.deploy("resident",form,2.4f,Vec3.atBottomCenterOf(at(x,2,-32)),0);
            }
        }
        fill(32,2,-27,42,2,-26,SPRUCE_PLANKS);
        for(int x=33;x<=41;x+=2) {
            place(x,2,-28,SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.NORTH));
            place(x,2,-25,SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.SOUTH));
            put(x,3,-27,x%4==1?CAKE:LANTERN);
            fill(x,9,-27,x,12,-27,CHAIN);
            put(x,8,-27,SHROOMLIGHT);
        }
        fill(47,2,-32,47,2,-23,IRON_BLOCK);
        for (int z=-32;z<=-23;z+=3) {
            put(47,3,z,TARGET);
            put(47,4,z,RED_BANNER);
        }
        console(33,2,-22,RED_CONCRETE,"skibidi");
        console(38,2,-22,ORANGE_CONCRETE,"astro");
        label(37,6,-34,"bunks",3f,ChatFormatting.GOLD,17);
    }

    private void laboratory() {
        // Glass clean room behind the throne, with three open doorways.
        for(int x=-18;x<=18;x++) {
            if (Math.abs(x)<=3 || (Math.abs(x)>=12 && Math.abs(x)<=15)) continue;
            boolean frame=Math.abs(x)==4 || Math.abs(x)==11 || Math.abs(x)==16;
            fill(x,1,-33,x,8,-33,frame?QUARTZ_PILLAR:LIGHT_BLUE_STAINED_GLASS);
            if (frame) for(int y=2;y<=8;y+=3) put(x,y,-32,SEA_LANTERN);
        }
        fill(-18,9,-33,18,9,-33,SMOOTH_QUARTZ);
        fill(-18,10,-33,18,10,-33,SEA_LANTERN);
        for(int s : new int[]{-1,1}) {
            fill(s*18,1,-49,s*18,9,-34,WHITE_STAINED_GLASS);
            fill(s*18,10,-49,s*18,10,-34,QUARTZ_PILLAR);
            // Branches of the reaction column and the two sample wells.
            fill(s*2,3,-44,s*2,11,-44,COPPER_BLOCK);
            fill(s*2,11,-44,s*4,11,-44,COPPER_BLOCK);
            for(int y=4;y<=10;y+=2) put(s*2,y,-43,SEA_LANTERN);
            put(s*2,1,-38,IRON_BLOCK);
            put(s*2,2,-38,s<0?MAGENTA_STAINED_GLASS:LIME_STAINED_GLASS);
            fill(s*16,1,-46,s*16,1,-39,IRON_BLOCK);
            for(int z=-46;z<=-39;z+=2) put(s*16,2,z,z%4==0?BREWING_STAND:WATER_CAULDRON);
            stock(s*16,1,-37,Items.GLASS_BOTTLE,Items.REDSTONE,Items.GLOWSTONE_DUST,Items.GLISTERING_MELON_SLICE,
                    Items.MAGMA_CREAM,Items.GOLDEN_CARROT,Items.SPIDER_EYE,Items.GUNPOWDER);
        }
        fill(-1,1,-38,1,1,-38,SEA_LANTERN);
        // Keep a direct line of sight from the entrance to the scientist's hitbox.
        put(-1,2,-38,BREWING_STAND);
        put(1,2,-38,BREWING_STAND);
        for(int y=2;y<=12;y++) {
            int dx=(int)Math.round(1.6*Math.cos(y*.68)), dz=(int)Math.round(1.6*Math.sin(y*.68));
            put(dx,y,-47+dz,MAGENTA_CONCRETE);
            put(-dx,y,-47-dz,LIME_CONCRETE);
            put(0,y,-47,y%2==0?END_ROD:SEA_LANTERN);
        }
        String form=CharacterRegistry.byId("scientist_toilet_1").isAvailable() ? "scientist_toilet_1"
                : CharacterRegistry.byId("scientist_dnz").isAvailable() ? "scientist_dnz" : "astro_duchess";
        BaseNpcEntity scientist=battle.deploy(PalaceLab.PROFESSOR,form,4.3f,Vec3.atBottomCenterOf(at(0,1,-40)),0);
        if (scientist!=null) scientist.setCustomName(Component.translatable("palace.gman_morph.sign.scientist"));
        label(0,5.5,-41,"scientist",2.15f,ChatFormatting.AQUA,14);
        label(0,10.5,-31,"laboratory",4f,ChatFormatting.AQUA,27);
        console(10,1,-35,DARK,"throne");
    }

    private void console(int x,int y,int z,Block block,String action) {
        if (!put(x,y,z,block) || !put(x,y+1,z,WARPED_SIGN)) return;
        PalaceControls.link(level,at(x,y+1,z),base,generation,action);
        for(Direction face : new Direction[]{Direction.NORTH,Direction.SOUTH}) {
            place(x,y,z+face.getStepZ(),STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACING,face));
        }
        label(x,y+2.1,z,action,1.65f,ChatFormatting.WHITE,10);
    }

    private void directions() {
        console(-9,1,-24,GOLD,"bedroom");
        console(9,1,-24,RED_CONCRETE,"barracks");
        console(5,1,-30,DIAMOND_BLOCK,"laboratory");
        label(-2,3,-25,"crown",1.65f,ChatFormatting.GOLD,9);
        label(2,3,-25,"attack",1.65f,ChatFormatting.YELLOW,9);
        label(3,3,-18,"skibidi",1.5f,ChatFormatting.RED,12);
        label(6,3,-18,"astro",1.5f,ChatFormatting.GOLD,12);
        label(-3,3,-18,"camera",1.5f,ChatFormatting.AQUA,12);
        label(-6,3,-18,"clear",1.5f,ChatFormatting.WHITE,12);
        label(6,3,-36,"speed",1.7f,ChatFormatting.GREEN,10);
        label(-6,3,-36,"lift",1.7f,ChatFormatting.LIGHT_PURPLE,10);
        label(28,3,-11,"skibidi",1.5f,ChatFormatting.RED,12);
        label(31,3,-11,"astro",1.5f,ChatFormatting.GOLD,12);
        label(-28,3,-11,"camera",1.5f,ChatFormatting.AQUA,12);
        label(24,8,0,"red_factory",4.4f,ChatFormatting.RED,42);
        label(-24,8,0,"blue_factory",4.4f,ChatFormatting.AQUA,42);
    }

    private void label(int x,double y,int z,String key,float size,ChatFormatting color,int range) {
        Display.TextDisplay text=EntityType.TEXT_DISPLAY.create(level);
        if(text==null) return;
        CompoundTag tag=text.saveWithoutId(new CompoundTag());
        tag.putString("text",Component.Serializer.toJson(Component.translatable("palace.gman_morph.label."+key).withStyle(color)));
        tag.putString("billboard","vertical");
        tag.putInt("background",0xe2111b28);
        tag.putBoolean("shadow",true);
        tag.putFloat("view_range",range/64f);
        tag.putInt("line_width",300);
        CompoundTag light=new CompoundTag();
        light.putInt("block",15);
        light.putInt("sky",15);
        tag.put("brightness",light);
        ListTag scale=new ListTag();
        for(int i=0;i<16;i++) scale.add(FloatTag.valueOf(i==15?1:i%5==0?size:0));
        tag.put("transformation",scale);
        text.load(tag);
        text.setPos(base.getX()+x+.5,base.getY()+y,base.getZ()+z+.5);
        text.addTag("palace_sign_"+base.asLong());
        level.addFreshEntity(text);
    }

    static void removeLabels(ServerLevel level,BlockPos base) {
        for(Display.TextDisplay text : level.getEntitiesOfClass(Display.TextDisplay.class,new AABB(base).inflate(55),
                t->t.getTags().contains("palace_sign_"+base.asLong()))) text.discard();
    }

    static void travel(ServerPlayer player,BlockPos base,String action) {
        BlockPos p=switch(action) {
            case "bedroom" -> base.offset(-ROOM,2,-23);
            case "barracks" -> base.offset(ROOM,2,-24);
            case "laboratory" -> base.offset(0,1,-36);
            default -> base.offset(0,1,-21);
        };
        ServerLevel level=player.serverLevel();
        boolean lab = "laboratory".equals(action);
        Vec3 dest = Vec3.atBottomCenterOf(p).add(0,.1,lab ? -.4 : 0);
        if (!level.noCollision(player,player.getBoundingBox().move(dest.subtract(player.position())))) {
            player.displayClientMessage(Component.translatable("palace.gman_morph.blocked"),true);
            return;
        }
        player.stopRiding();
        player.teleportTo(level,dest.x,dest.y,dest.z,180,lab ? -10 : 4);
        player.fallDistance=0;
        level.playSound(null,p,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,1.2f,1);
    }
}
