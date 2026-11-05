package discoveryverification;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.crafting.display.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Temporary verification mod. Never included in the delivery. */
@Mod("discovery_probe")
public final class DiscoveryClientProbe {
  int ticks, worldTicks; boolean started, working, closing; String last="",lastScreen="";
  volatile String error; volatile List<RecipeDisplayId> expectedDisplays=List.of();
  Path file(String name) { return Minecraft.getInstance().gameDirectory.toPath().resolve(name); }
  void write(String name,Object data) throws Exception {
    Files.writeString(file(name),new GsonBuilder().setPrettyPrinting().create().toJson(data));
  }
  void check(boolean condition,String message) { if(!condition)throw new AssertionError(message); }
  public DiscoveryClientProbe() { NeoForge.EVENT_BUS.addListener(this::tick); }
  void reset(ServerPlayer p,RecipeHolder<?> recipe,AdvancementHolder adv) {
    p.getInventory().clearContent();p.inventoryMenu.broadcastChanges();
    if(adv!=null)for(String criterion:adv.value().criteria().keySet())p.getAdvancements().revoke(adv,criterion);
    p.getRecipeBook().removeRecipes(List.of(recipe),p);
  }
  void acquire(ServerPlayer p,Item item) {
    p.getInventory().setItem(0,new ItemStack(item));
    p.inventoryMenu.broadcastChanges(); // Native inventory listener -> inventory_changed -> reward -> recipe packet.
  }
  List<Item> samples(Recipe<?> recipe) throws Exception {
    List<Ingredient> ingredients=recipe.placementInfo().ingredients();
    if(ingredients.isEmpty()) {
      try { ingredients=(List<Ingredient>)recipe.getClass().getMethod("getIngredients").invoke(recipe); }
      catch(NoSuchMethodException ignored) {}
    }
    var items=new LinkedHashSet<Item>();
    for(var input:ingredients)if(input!=null)input.items().findFirst().ifPresent(i->items.add(i.value()));
    return new ArrayList<>(items);
  }
  void run(String action,String name) throws Exception {
    var mc=Minecraft.getInstance();var server=mc.getSingleplayerServer();
    var p=server.getPlayerList().getPlayers().getFirst();var manager=server.getRecipeManager();
    if(server.getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data)
      data.withConfirmedWarning(true); // Only the disposable verification world.
    var ids=JsonParser.parseString(Files.readString(file("expected.json"))).getAsJsonArray();
    var rows=new ArrayList<Map<String,Object>>();var displays=new ArrayList<RecipeDisplayId>();
    boolean witness=action.equals("witness"),verify=action.equals("verify");
    for(var entry:ids) {
      String id=entry.getAsString();if(verify&&id.startsWith("logistics:"))continue;
      var key=ResourceKey.create(Registries.RECIPE,Identifier.parse(id));
      var recipe=manager.byKey(key).orElseThrow(()->new AssertionError("Recipe not loaded: "+id));
      var aid=Identifier.fromNamespaceAndPath(key.identifier().getNamespace(),"recipes/discovery/"+key.identifier().getPath());
      var adv=server.getAdvancements().get(aid);
      var row=new LinkedHashMap<String,Object>();row.put("recipe",id);
      if(!witness)check(adv!=null,"Advancement not loaded: "+aid);
      check(!recipe.value().isSpecial(),"Unexpected special recipe "+id);
      var resolved=new ArrayList<RecipeDisplayEntry>();manager.listDisplaysForRecipe(key,resolved::add);
      check(!resolved.isEmpty(),"No client display: "+id);
      if(verify)check(p.getRecipeBook().contains(key),"Lost recipe after restart: "+id);
      else {
        var materials=samples(recipe.value());check(!materials.isEmpty(),"No independent input samples: "+id);
        var tested=new ArrayList<String>();
        for(Item material:materials) {
          reset(p,recipe,adv);check(!p.getRecipeBook().contains(key),"Unexpected initial recipe "+id);
          acquire(p,Items.BARRIER);check(!p.getRecipeBook().contains(key),"Unrelated item unlocked "+id);
          p.getInventory().clearContent();p.inventoryMenu.broadcastChanges();acquire(p,material);
          check(p.getRecipeBook().contains(key)!=witness,"Material discovery mismatch: "+id+" using "+BuiltInRegistries.ITEM.getKey(material));
          tested.add(BuiltInRegistries.ITEM.getKey(material).toString());
        }
        row.put("independent_material_samples",tested);
      }
      row.put("known",p.getRecipeBook().contains(key));rows.add(row);
      for(var display:resolved)displays.add(display.id());
    }
    if(!witness) {
      // Independent coverage audit of every loaded, learnable recipe in our namespaces.
      var rewards=new HashSet<ResourceKey<Recipe<?>>>();
      for(var adv:server.getAdvancements().getAllAdvancements())
        if(adv.value().criteria().values().stream().anyMatch(c->c.trigger()!=net.minecraft.advancements.triggers.CriteriaTriggers.RECIPE_UNLOCKED))
          rewards.addAll(adv.value().rewards().recipes());
      int audited=0;
      for(var recipe:manager.getLearnableRecipes()) {
        if(!Set.of("ic2","twilightforest","teacraft","packaging","logistics").contains(recipe.id().identifier().getNamespace()))continue;
        // UncraftingRecipe inherits a dummy stick display from ShapedRecipe,
        // but uses twilightforest:uncrafting and cannot craft in a vanilla menu.
        if(!BuiltInRegistries.RECIPE_TYPE.getKey(recipe.value().getType()).getNamespace().equals("minecraft"))continue;
        if(recipe.value().display().isEmpty())continue;
        check(rewards.contains(recipe.id()),"Runtime coverage missing "+recipe.id());audited++;
      }
      write(name+"-coverage.json",Map.of("loaded_learnable_with_displays",audited));
      expectedDisplays=List.copyOf(displays);
    }
    write(name+".json",rows);
  }
  void tick(ClientTickEvent.Post event) {
    var mc=Minecraft.getInstance();
    try {
      String screen=mc.gui.screen()==null?"none":mc.gui.screen().getClass().getName();
      if(!screen.equals(lastScreen)){System.out.println("DISCOVERY SCREEN "+screen);lastScreen=screen;}
      if(error!=null){write("error.json",error);error=null;}
      if(!started&&++ticks>80&&mc.gui.overlay()==null&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen) {
        started=true;
        if(Files.exists(file("saves/DiscoveryVerification/level.dat")))mc.createWorldOpenFlows().openWorld("DiscoveryVerification",()->{});
        else mc.createWorldOpenFlows().createFreshLevel("DiscoveryVerification",new LevelSettings("DiscoveryVerification",GameType.SURVIVAL,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),new WorldOptions(42,false,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
      }
      if(closing){if(mc.level==null)mc.stop();return;}
      if(mc.player==null||mc.level==null||++worldTicks<80)return;
      if(worldTicks==80){mc.options.pauseOnLostFocus=false;mc.options.guiScale().set(2);write("ready.json",true);}
      if(!Files.exists(file("request.txt"))||working)return;
      String request=Files.readString(file("request.txt")).trim();if(request.isEmpty()||request.equals(last))return;last=request;
      var parts=request.split(" ");String action=parts[0];
      if(action.equals("quit")){closing=true;mc.disconnectWithSavingScreen();return;}
      if(action.equals("client")) {
        var known=new HashSet<RecipeDisplayId>();
        for(var collection:mc.player.getRecipeBook().getCollections())for(var recipe:collection.getRecipes())known.add(recipe.id());
        check(!expectedDisplays.isEmpty(),"No expected displays");
        check(known.containsAll(expectedDisplays),"Client missing "+expectedDisplays.stream().filter(id->!known.contains(id)).toList());
        write(parts[1]+".json",Map.of("expected_displays",expectedDisplays.size(),"client_known_displays",known.size(),"all_present",true));
        mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        Screenshot.grab(mc.gameDirectory,parts[1]+".png",mc.gameRenderer.mainRenderTarget(),1,c->{});
        write("done.json",request);return;
      }
      working=true;mc.getSingleplayerServer().execute(()->{
        try {run(action,parts[1]);write("done.json",request);}
        catch(Throwable t){t.printStackTrace();error=t.toString();}
        finally{working=false;}
      });
    }catch(Throwable t){try{write("error.json",t.toString());}catch(Exception ignored){}}
  }
}
