package packagingprobe;

import com.google.gson.*;
import dev.packaging.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.*;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Disposable scene controller. UI input goes through actual client mouse handlers and packets. */
@Mod(value="packaging_probe",dist=Dist.CLIENT)
public final class PackagingProbe {
    int ticks, worldTicks, exitTicks;
    boolean started, exiting;
    String done="";
    static final BlockPos WOOD=new BlockPos(0,201,0),IRON=new BlockPos(2,201,0),CHEST=new BlockPos(6,201,0),IC2=new BlockPos(8,201,0);
    static final BlockPos PACK=new BlockPos(0,201,3), UNPACK=new BlockPos(2,201,3), AUTO_PACK=new BlockPos(8,203,4), AUTO_UNPACK=new BlockPos(11,203,4);
    Path file(String name){return Minecraft.getInstance().gameDirectory.toPath().resolve(name);}
    public PackagingProbe(){NeoForge.EVENT_BUS.addListener(this::tick);}
    void command(String text){var s=Minecraft.getInstance().getSingleplayerServer();s.getCommands().performPrefixedCommand(s.createCommandSourceStack(),text);}
    void tick(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        try{
            if(exiting){if(mc.level==null&&++exitTicks>60)mc.stop();return;}
            if(!started&&++ticks>100&&mc.gui.overlay()==null){
                started=true;mc.options.pauseOnLostFocus=false;mc.options.renderDistance().set(6);mc.options.guiScale().set(3);
                if(Boolean.getBoolean("packaging.reopen"))mc.createWorldOpenFlows().openWorld("PackagingLocal2",()->{});
                else mc.createWorldOpenFlows().createFreshLevel("PackagingLocal2",new LevelSettings("PackagingLocal2",GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42L,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
            }
            if(mc.gui.screen() instanceof BackupConfirmScreen screen)for(var child:screen.children())if(child instanceof Button b&&b.getMessage().equals(Component.translatable("selectWorld.backupJoinSkipButton"))){b.onPress(null);break;}
            if(mc.player==null||mc.level==null)return;
            if(++worldTicks==100)Files.writeString(file("ready"),"ready");
            if(!Files.exists(file("request.json"))||mc.gui.overlay()!=null)return;
            var req=JsonParser.parseString(Files.readString(file("request.json"))).getAsJsonObject();String id=req.get("id").getAsString();if(id.equals(done))return;done=id;
            String action=req.get("action").getAsString();
            switch(action){
                case "shader" -> { net.irisshaders.iris.Iris.getIrisConfig().setShadersEnabled(req.get("enabled").getAsBoolean()); net.irisshaders.iris.Iris.getIrisConfig().save(); net.irisshaders.iris.Iris.reload(); }
                case "hud" -> { if(mc.gui.hud.isHidden()!=req.get("hide").getAsBoolean())mc.gui.hud.toggle(); }
                case "air" -> mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
                case "use" -> {var pos=req.get("tier").getAsInt()==0?WOOD:IRON;mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),Direction.SOUTH,pos,false));}
                case "station" -> {var pos=req.get("unpack").getAsBoolean()?UNPACK:PACK;mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),Direction.SOUTH,pos,false));}
                case "scale" -> {mc.options.guiScale().set(req.get("value").getAsInt());mc.resizeGui();}
                case "language" -> {mc.options.languageCode=req.get("value").getAsString();mc.getLanguageManager().setSelected(mc.options.languageCode);mc.reloadResourcePacks();}
                case "click" -> {
                    if(!(mc.player.containerMenu instanceof CrateMenu)&&!(mc.player.containerMenu instanceof StationMenu))throw new IllegalStateException("Menu not open");
                    int x=(mc.getWindow().getGuiScaledWidth()-176)/2+req.get("x").getAsInt(),y=(mc.getWindow().getGuiScaledHeight()-240)/2+req.get("y").getAsInt();
                    var input=new MouseButtonEvent(x,y,new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,req.has("shift")&&req.get("shift").getAsBoolean()?1:0));mc.gui.screen().mouseClicked(input,false);mc.gui.screen().mouseReleased(input);
                }
                case "quantity" -> { // Type into the actual edit box, then use the normal confirmation button.
                    for(var child:mc.gui.screen().children())if(child instanceof net.minecraft.client.gui.components.EditBox edit)edit.setValue(req.get("value").getAsString());
                }
                case "close" -> mc.player.closeContainer();
                case "shot" -> Screenshot.grab(mc.gameDirectory,req.get("name").getAsString()+".png",mc.gameRenderer.mainRenderTarget(),1,c->{});
                case "quit" -> {exiting=true;mc.disconnectWithSavingScreen();}
                default -> mc.getSingleplayerServer().execute(()->serverAction(action,req));
            }
            Files.writeString(file("done.txt"),id);
        }catch(Throwable t){error(t);}
    }
    void error(Throwable t){t.printStackTrace();try{Files.writeString(file("probe-error.txt"),t.toString());}catch(Exception ignored){}}
    ItemStack cargo(Tier tier,Item item,int count){return new Cargo(new ItemStackTemplate(item),count).sealed(tier);}
    void fixture(net.minecraft.server.level.ServerLevel level,BlockPos pos,Tier tier,Item item,int count,Direction facing){
        level.setBlock(pos,(tier==Tier.WOOD?Packaging.WOOD:Packaging.IRON).get().defaultBlockState().setValue(CrateBlock.FACING,facing),3);
        var crate=(CrateEntity)level.getBlockEntity(pos);crate.applyComponentsFromItemStack(cargo(tier,item,count));level.sendBlockUpdated(pos,crate.getBlockState(),crate.getBlockState(),3);
    }
    StationEntity station(net.minecraft.server.level.ServerLevel level,BlockPos pos,boolean unpack){
        level.setBlock(pos,(unpack?Packaging.UNPACKER:Packaging.PACKER).get().defaultBlockState().setValue(StationBlock.FACING,Direction.SOUTH),3);
        return (StationEntity)level.getBlockEntity(pos);
    }
    void put(StationEntity e,int slot,ItemStack stack,int count){try(var tx=Transaction.openRoot()){if(e.storage.insert(slot,ItemResource.of(stack),count,tx)!=count)throw new IllegalStateException("Fixture full");tx.commit();}}
    void hopper(net.minecraft.server.level.ServerLevel level,BlockPos pos,Direction dir,ItemStack stack){level.setBlock(pos,Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING,dir),3);((HopperBlockEntity)level.getBlockEntity(pos)).setItem(0,stack);}
    Map<String,Object> stationState(StationEntity e){
        List<Object> slots=new ArrayList<>();for(int i=0;i<4;i++)if(e.storage.amount(i)>0){var row=describe(i,e.storage.getResource(i).toStack());row.put("count",e.storage.amount(i));slots.add(row);}
        return Map.of("pos",e.getBlockPos().toShortString(),"slots",slots,"buffered",e.buffered(),"target",e.target(),"signal",e.signal(),"status",e.status());
    }
    void serverAction(String action,JsonObject req){
        var mc=Minecraft.getInstance();var server=mc.getSingleplayerServer();var level=server.overworld();var p=server.getPlayerList().getPlayers().getFirst();
        try{switch(action){
            case "setup" -> {
                command("kill @e[type=minecraft:item_frame]");
                for(int x=-5;x<=12;x++)for(int z=-3;z<=9;z++){level.setBlock(new BlockPos(x,200,z),Blocks.SMOOTH_STONE.defaultBlockState(),3);for(int y=201;y<207;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);}
                fixture(level,WOOD,Tier.WOOD,Items.COBBLESTONE,512,Direction.SOUTH);fixture(level,IRON,Tier.IRON,Items.COBBLESTONE,1024,Direction.SOUTH);
                level.setBlock(new BlockPos(4,201,0),Blocks.OAK_PLANKS.defaultBlockState(),3);var frame=new ItemFrame(level,new BlockPos(4,201,1),Direction.SOUTH);frame.setItem(new ItemStack(Items.COBBLESTONE),false);level.addFreshEntity(frame);
                fixture(level,new BlockPos(0,203,0),Tier.WOOD,Items.COAL,128,Direction.SOUTH);fixture(level,new BlockPos(2,203,0),Tier.IRON,Items.IRON_INGOT,900,Direction.SOUTH);
                for(int i=0;i<4;i++)fixture(level,new BlockPos(i*2,201,-2),Tier.WOOD,Items.OAK_LOG,123,Direction.from2DDataValue(i));
                level.setBlock(CHEST,Blocks.CHEST.defaultBlockState(),3);((ChestBlockEntity)level.getBlockEntity(CHEST)).setItem(0,cargo(Tier.IRON,Items.IRON_INGOT,1024));
                level.setBlock(IC2,BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("ic2","wooden_storage_box")).defaultBlockState(),3);
                command("tp @a 2.5 201 6.5 180 5");command("time set 6000");command("weather clear");p.getInventory().clearContent();
            }
            case "stations_setup" -> {
                p.closeContainer();p.getInventory().clearContent();p.getInventory().setSelectedSlot(0);
                station(level,PACK,false);station(level,UNPACK,true);
                for(int i=0;i<4;i++)level.setBlock(new BlockPos(i*2,201,-2),Packaging.PACKER.get().defaultBlockState().setValue(StationBlock.FACING,Direction.from2DDataValue(i)),3);
                command("tp @a 1.5 201 6.5 180 10");
            }
            case "supply_manual" -> {p.closeContainer();p.getInventory().clearContent();p.getInventory().setItem(9,new ItemStack(Items.COAL,23));p.getInventory().setItem(10,new ItemStack(Tier.WOOD.empty(),2));}
            case "automate" -> {
                p.closeContainer();station(level,AUTO_PACK,false);station(level,AUTO_UNPACK,true);
                for(var pos:List.of(AUTO_PACK,AUTO_UNPACK)){
                    level.setBlock(pos.below(2),Blocks.CHEST.defaultBlockState(),3);
                    hopper(level,pos.below(),Direction.DOWN,ItemStack.EMPTY);
                    hopper(level,pos.above(),Direction.DOWN,ItemStack.EMPTY);
                }
                level.setBlock(AUTO_PACK.above(2),Blocks.CHEST.defaultBlockState(),3);var input=(ChestBlockEntity)level.getBlockEntity(AUTO_PACK.above(2));for(int i=0;i<8;i++)input.setItem(i,new ItemStack(Items.COBBLESTONE,64));
                hopper(level,AUTO_PACK.east(),Direction.WEST,new ItemStack(Tier.WOOD.empty(),2));
                var input2=(HopperBlockEntity)level.getBlockEntity(AUTO_UNPACK.above());input2.setItem(0,cargo(Tier.IRON,Items.COAL,1024));input2.setItem(1,cargo(Tier.WOOD,Items.DIRT,65));
                command("tick sprint 18000");
            }
            case "persistent" -> {
                p.closeContainer();p.getInventory().clearContent();
                var pack=(StationEntity)level.getBlockEntity(PACK);var unpack=(StationEntity)level.getBlockEntity(UNPACK);
                var named=new ItemStack(Items.COAL);named.set(DataComponents.CUSTOM_NAME,Component.literal("Saved coal"));
                put(pack,StationStorage.BUFFER,named,123);put(pack,StationStorage.SHELL,new ItemStack(Tier.IRON.empty()),2);
                put(unpack,StationStorage.INPUT,cargo(Tier.IRON,Items.COAL,1024),1);unpack.tick();put(unpack,StationStorage.INPUT,cargo(Tier.WOOD,Items.DIRT,65),1);
            }
            case "prepare" -> {
                p.closeContainer();p.getInventory().clearContent();p.getInventory().setSelectedSlot(0);var tier=Tier.values()[req.get("tier").getAsInt()];
                p.getInventory().setItem(0,new ItemStack(tier.empty(),2));int left=req.get("count").getAsInt();for(int i=9;left>0;i++){int n=Math.min(64,left);p.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,n));left-=n;}
            }
            case "hand" -> {
                p.closeContainer();for(int i=0;i<36;i++)if(p.getInventory().getItem(i).getItem() instanceof SealedCrateItem){var old=p.getInventory().getItem(0);p.getInventory().setItem(0,p.getInventory().getItem(i));p.getInventory().setItem(i,old);break;}
            }
            case "full" -> {
                p.closeContainer();for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.DIRT,64));p.getInventory().setItem(0,cargo(Tier.WOOD,Items.COBBLESTONE,65));
            }
            case "free" -> p.getInventory().setItem(1,ItemStack.EMPTY);
            case "empty" -> p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            case "command" -> command(req.get("text").getAsString());
            case "compat" -> {
                var stack=cargo(Tier.WOOD,Items.COAL,128);var handler=level.getCapability(Capabilities.Item.BLOCK,IC2,Direction.UP);
                if(handler==null)throw new IllegalStateException("IC2 handler missing");
                int nested,ordinary;try(var tx=Transaction.openRoot()){nested=handler.insert(ItemResource.of(stack),1,tx);ordinary=handler.insert(ItemResource.of(Items.COAL),1,tx);}
                if(nested!=0||ordinary!=1)throw new IllegalStateException("IC2 compatibility mismatch "+nested+" / "+ordinary);
                Files.writeString(file("compat.json"),new Gson().toJson(Map.of("nestedAccepted",nested,"ordinaryAccepted",ordinary,"allQueriesRolledBack",true)));
            }
            case "record" -> {
                Map<String,Object> row=new LinkedHashMap<>();row.put("time",level.getGameTime());row.put("source",Packaging.class.getProtectionDomain().getCodeSource().getLocation().toString());
                List<Object> inventory=new ArrayList<>();for(int i=0;i<p.getInventory().getContainerSize();i++){var st=p.getInventory().getItem(i);if(!st.isEmpty())inventory.add(describe(i,st));}row.put("inventory",inventory);
                List<Object> blocks=new ArrayList<>();for(var pos:List.of(WOOD,IRON,new BlockPos(0,203,0),new BlockPos(2,203,0))){var be=level.getBlockEntity(pos);if(be instanceof CrateEntity c)blocks.add(Map.of("pos",pos.toShortString(),"cargo",c.cargo.toString(),"facing",c.getBlockState().getValue(CrateBlock.FACING).name()));}row.put("blocks",blocks);
                row.put("chest",describe(0,((ChestBlockEntity)level.getBlockEntity(CHEST)).getItem(0)));
                List<Object> stations=new ArrayList<>();for(var pos:List.of(PACK,UNPACK,AUTO_PACK,AUTO_UNPACK))if(level.getBlockEntity(pos) instanceof StationEntity st)stations.add(stationState(st));row.put("stations",stations);
                List<Object> automation=new ArrayList<>();for(var pos:List.of(AUTO_PACK.above(2),AUTO_PACK.above(),AUTO_PACK.east(),AUTO_PACK.below(),AUTO_PACK.below(2),AUTO_UNPACK.above(),AUTO_UNPACK.below(),AUTO_UNPACK.below(2))){if(level.getBlockEntity(pos) instanceof net.minecraft.world.Container inv){List<Object> stacks=new ArrayList<>();for(int i=0;i<inv.getContainerSize();i++)if(!inv.getItem(i).isEmpty())stacks.add(describe(i,inv.getItem(i)));automation.add(Map.of("pos",pos.toShortString(),"items",stacks));}}row.put("automation",automation);
                row.put("carried",describe(-1,p.containerMenu.getCarried()));
                row.put("clientMenu",mc.player.containerMenu.getClass().getName());
                if(p.containerMenu instanceof StationMenu m)row.put("stationMenu",Map.of("buffered",m.data.get(0),"target",m.data.get(1),"status",m.data.get(2),"unpacking",m.unpacking));if(p.containerMenu instanceof CrateMenu m)row.put("serverMenu",Map.of("count",m.data.get(0),"status",m.data.get(2),"sealed",m.sealed));
                Files.writeString(file(req.get("name").getAsString()+".json"),new GsonBuilder().setPrettyPrinting().create().toJson(row));
            }
            default -> throw new IllegalArgumentException(action);
        }}catch(Throwable t){error(t);}
    }
    Map<String,Object> describe(int slot,ItemStack stack){
        Map<String,Object> result=new LinkedHashMap<>();result.put("slot",slot);result.put("id",BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());result.put("count",stack.getCount());if(stack.has(DataComponents.CUSTOM_NAME))result.put("customName",stack.getHoverName().getString());var c=stack.get(Packaging.CARGO.get());if(c!=null){result.put("cargoItem",BuiltInRegistries.ITEM.getKey(c.sample().getItem()).toString());result.put("cargoCount",c.count());}return result;
    }
}
