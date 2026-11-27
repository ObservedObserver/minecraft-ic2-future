package audit;
import com.google.gson.Gson;
import dev.firearms.*;
import java.nio.file.*;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
@Mod("feed_qa")
public class LegacyBoxProbe {
    private boolean opened;
    private volatile boolean ready;
    private int delay;
    static final BlockPos GUN=new BlockPos(8,180,8);
    public LegacyBoxProbe(){NeoForge.EVENT_BUS.addListener(this::server);NeoForge.EVENT_BUS.addListener(this::client);}
    private static ItemStack belt(int n,String name){var s=new ItemStack(Firearms.AMMO_BELT.get());s.set(Firearms.ROUNDS.get(),n);s.set(DataComponents.CUSTOM_NAME,Component.literal(name));return s;}
    private void server(ServerTickEvent.Post event){try{
        var w=event.getServer().overworld();var list=event.getServer().getPlayerList().getPlayers();if(ready||list.isEmpty())return;
        var p=list.getFirst();p.teleportTo(8.5,180,6.5);if(!w.shouldTickBlocksAt(ChunkPos.pack(0,0)))return;
        for(var pos:BlockPos.betweenClosed(GUN.offset(-4,-1,-4),GUN.offset(4,-1,4)))w.setBlockAndUpdate(pos,Blocks.SMOOTH_STONE.defaultBlockState());
        w.setBlockAndUpdate(GUN,Firearms.VULCAN_GUN.get().defaultBlockState());
        w.setBlockAndUpdate(GUN.east(),Firearms.AMMO_BOX.get().defaultBlockState());
        var box=(AmmoBoxEntity) w.getBlockEntity(GUN.east());box.setItem(0,belt(150,"old-first"));box.setItem(8,belt(2,"old-last"));box.setChanged();
        if(box.getContainerSize()!=9)throw new IllegalStateException("legacy 9 slots expected");
        p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
        Files.writeString(Path.of("seed.json"),new Gson().toJson(Map.of("size",box.getContainerSize(),"slot0",150,"slot8",2,"world",w.getLevelData().getGameTime())));
        ready=true;
    }catch(Exception ex){throw new IllegalStateException(ex);}}
    private void client(ClientTickEvent.Post event){var mc=Minecraft.getInstance();
        if(!opened&&mc.gui.screen() instanceof TitleScreen title){opened=true;String world="FeedTest";mc.createWorldOpenFlows().createFreshLevel(world,new LevelSettings(world,GameType.CREATIVE,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(173228,false,false),WorldPresets::createNormalWorldDimensions,title);}
        if(ready&&mc.player!=null&&++delay>30){mc.disconnectWithSavingScreen();mc.stop();}
    }
}
