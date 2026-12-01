package gardencheck;

import ic2.api.item.ElectricItem;
import ic2.core.block.tileentity.Ic2TileEntityBlock;
import ic2.core.ref.Ic2Items;
import ic2.core.crop.TileEntityCrop;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Disposable integrated-server and vanilla client packet/render probe. */
@Mod("garden_client_check")
public final class GardenClientCheck {
  private static final List<String> GALLERY = List.of("chorus_flower", "bell_chorus",
      "layered_shelf_mushroom", "fiber_bamboo", "shroomlight_fungus", "tidal_lantern_algae",
      "autumn_carpet_bush", "breeding_beds", "coral_forms", "missing_log_bed");
  private static final int FLOOR = 160;
  private static final BlockPos BED = new BlockPos(4, FLOOR + 1, 4);
  private final List<String> ordinary, all;
  private volatile int current = -1, confirmed = -1, row = -1, captured = -1;
  private volatile Throwable failure;
  private boolean created, prepared, done, checkedModels;
  private int seen = -1, stable, rowTicks;
  private int plantingTicks, previousPlant = -1;
  private final List<String> scanMessages = new ArrayList<>();
  private boolean scanned;

  public GardenClientCheck() throws Exception {
    ordinary = Files.readAllLines(Path.of("ordinary.txt"));
    all = Files.readAllLines(Path.of("all.txt"));
    NeoForge.EVENT_BUS.addListener(this::server);
    NeoForge.EVENT_BUS.addListener(this::client);
    NeoForge.EVENT_BUS.addListener(this::systemMessage);
  }

  private void systemMessage(ClientChatReceivedEvent.System event) {
    if (scanned && !event.isOverlay()) scanMessages.add(event.getMessage().getString());
  }

  private static Block block(String id) {
    return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("ic2", id));
  }

  private static Ic2TileEntityBlock crop(String id) {
    return (Ic2TileEntityBlock) block(id + "_crop");
  }

  private static Item item(String id) {
    return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("minecraft", id));
  }

  private static void record(String line) throws Exception {
    Files.writeString(Path.of("garden.log"), line + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
  }

  private static void plant(ServerLevel level, BlockPos pos, String id, int age) {
    var block = crop(id);
    level.setBlockAndUpdate(pos, block.defaultBlockState().setValue(block.getAgeProperty(), age));
    ((TileEntityCrop) level.getBlockEntity(pos)).setCurrentAge(age);
  }

  private static void setup(ServerLevel world, ServerPlayer player) {
    var server = world.getServer();
    world.getGameRules().set(GameRules.ADVANCE_TIME, false, server);
    world.getGameRules().set(GameRules.ADVANCE_WEATHER, false, server);
    world.getGameRules().set(GameRules.SPAWN_MOBS, false, server);
    world.getGameRules().set(GameRules.BLOCK_DROPS, false, server);
    world.getGameRules().set(GameRules.SEND_COMMAND_FEEDBACK, false, server);
    world.getGameRules().set(GameRules.RANDOM_TICK_SPEED, 0, server);
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set noon");
    for (int x = -6; x <= 18; x++) {
      for (int z = -14; z <= 12; z++) {
        world.setBlockAndUpdate(new BlockPos(x, FLOOR - 1, z), Blocks.SMOOTH_SANDSTONE.defaultBlockState());
        world.setBlockAndUpdate(new BlockPos(x, FLOOR, z), Blocks.SMOOTH_STONE.defaultBlockState());
      }
    }
    world.setBlockAndUpdate(BED.below(2), Blocks.END_STONE.defaultBlockState());
    world.setBlockAndUpdate(BED.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
    world.setBlockAndUpdate(BED.east().below(), Blocks.WATER.defaultBlockState());
    player.teleportTo(world, 4.5, FLOOR + 1, 6.5, Set.of(), 180, 32, false);
  }

  private static BlockPos stagePos(int stage) {
    return new BlockPos(2 * stage, FLOOR + 1, -4);
  }

  private void setRow(ServerLevel world, ServerPlayer player, String id) {
    for (int x = -1; x <= 11; x++) {
      for (int z = -7; z <= -1; z++) {
        var pos = new BlockPos(x, FLOOR + 1, z);
        world.removeBlockEntity(pos);
        world.removeBlock(pos, false);
        world.setBlockAndUpdate(pos.below(), Blocks.SMOOTH_STONE.defaultBlockState());
      }
    }
    if (id.equals("missing_log_bed")) {
      BlockPos center = stagePos(0);
      breedingBed(world, center, "shelf_mushroom", "poplar_sapling", Blocks.OAK_LOG, false);
      for (var side : List.of(Direction.SOUTH, Direction.WEST)) {
        world.removeBlockEntity(center.relative(side));
        world.removeBlock(center.relative(side), false);
      }
      world.setBlockAndUpdate(center.below(2), Blocks.DIRT.defaultBlockState());
      player.setGameMode(GameType.SURVIVAL);
      var analyzer = new ItemStack(Ic2Items.CROPNALYZER);
      ElectricItem.manager.charge(analyzer, 10000, 4, true, false);
      player.setItemInHand(InteractionHand.MAIN_HAND, analyzer);
      player.teleportTo(world, 2.5, FLOOR + 1, -1.0, Set.of(), 140, 24, false);
      return;
    }
    if (id.equals("breeding_beds") || id.equals("coral_forms")) {
      world.getServer().getCommands().performPrefixedCommand(world.getServer().createCommandSourceStack(), "time set noon");
      if (id.equals("breeding_beds")) {
        breedingBed(world, stagePos(0), "shelf_mushroom", "poplar_sapling", Blocks.OAK_LOG, false);
        breedingBed(world, stagePos(2), "kelp", "sea_pickle", Blocks.DIRT, true);
        breedingBed(world, stagePos(4), "chorus_flower", "big_dripleaf", Blocks.END_STONE, false);
        player.teleportTo(world, 4.5, FLOOR + 4.4, 3.0, Set.of(), 180, 37, false);
      } else {
        var families = List.of("tube", "brain", "bubble", "fire", "horn");
        var forms = List.of("coral", "coral_fan", "coral_block");
        for (int x = 0; x < families.size(); x++) for (int z = 0; z < forms.size(); z++) {
          var pos = stagePos(x).offset(0, 0, (z - 1) * 2);
          world.setBlockAndUpdate(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
          world.setBlockAndUpdate(pos.west().below(), Blocks.WATER.defaultBlockState());
          plant(world, pos, families.get(x) + "_" + forms.get(z), 3);
        }
        player.teleportTo(world, 4.5, FLOOR + 4, 3.6, Set.of(), 180, 34, false);
      }
      return;
    }
    var block = crop(id);
    int max = block.getCropMaxAge();
    for (int age = 0; age <= max; age++) {
      BlockPos pos = stagePos(age);
      world.setBlockAndUpdate(pos.below(2), switch (id) {
        case "chorus_flower", "bell_chorus" -> Blocks.END_STONE.defaultBlockState();
        case "layered_shelf_mushroom", "autumn_carpet_bush" -> Blocks.OAK_LOG.defaultBlockState();
        case "shroomlight_fungus" -> Blocks.CRIMSON_NYLIUM.defaultBlockState();
        default -> Blocks.DIRT.defaultBlockState();
      });
      world.setBlockAndUpdate(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
      if (id.equals("tidal_lantern_algae") || id.equals("bell_chorus")) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
          world.setBlockAndUpdate(pos.relative(direction).below(), Blocks.WATER.defaultBlockState());
        }
      }
      plant(world, pos, id, age);
    }
    var server = world.getServer();
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
        "time set " + (id.equals("shroomlight_fungus") || id.equals("tidal_lantern_algae") ? "midnight" : "noon"));
    double distance = 1.5 + max * .83;
    player.teleportTo(world, max + .5, FLOOR + 1, -3.5 + distance, Set.of(), 180, 14, false);
  }

  private static void breedingBed(ServerLevel world, BlockPos center, String a, String b, Block bed, boolean tidal) {
    for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
      BlockPos pos = center.offset(dx, 0, dz);
      boolean cornerWater = dx != 0 && dz != 0 && bed == Blocks.END_STONE;
      boolean channel = tidal && dx != 0 && dz == 0;
      if (cornerWater || channel) {
        world.setBlockAndUpdate(pos.below(), Blocks.WATER.defaultBlockState());
      } else if (dx == 0 || dz == 0) {
        world.setBlockAndUpdate(pos.below(2), bed.defaultBlockState());
        world.setBlockAndUpdate(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
        if (dx == 0 && dz == 0) {
          world.setBlockAndUpdate(pos, block("crop_stick").defaultBlockState().setValue(Ic2TileEntityBlock.CROSSING_BASE, true));
        } else {
          String id = (tidal ? dz < 0 : dx == 0) ? a : b;
          plant(world, pos, id, crop(id).getCropMaxAge());
        }
      }
    }
  }

  private void server(ServerTickEvent.Post event) {
    if (failure != null || done) return;
    try {
      var server = event.getServer();
      var world = server.overworld();
      var player = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
      if (player == null) return;
      if (!prepared) {
        setup(world, player);
        prepared = true;
      }
      if (current < ordinary.size() && confirmed == current) {
        if (current >= 0) {
          var id = ordinary.get(current);
          if (!world.getBlockState(BED).is(crop(id)) || player.getMainHandItem().getCount() != 1)
            throw new AssertionError("server planting " + id);
          record("plant " + id + " client=server count=2->1");
        }
        int next = current + 1;
        if (next < ordinary.size()) {
          world.removeBlockEntity(BED);
          world.removeBlock(BED, false);
          world.setBlockAndUpdate(BED, block("crop_stick").defaultBlockState()
              .setValue(Ic2TileEntityBlock.CROSSING_BASE, false));
          player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item(ordinary.get(next)), 2));
        } else {
          world.removeBlockEntity(BED);
          world.removeBlock(BED, false);
          player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
          player.setGameMode(GameType.SPECTATOR);
        }
        current = next;
      }
      if (current == ordinary.size() && captured == row && row < GALLERY.size() - 1) {
        int next = row + 1;
        setRow(world, player, GALLERY.get(next));
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "kill @e[type=minecraft:item]");
        row = next;
      }
    } catch (Throwable err) { failure = err; }
  }

  private void checkModels(Minecraft mc) throws Exception {
    var models = mc.getModelManager().getBlockStateModelSet();
    int ages = 0, states = 0, faces = 0;
    var random = net.minecraft.util.RandomSource.create(42L);
    for (String id : all) {
      var block = crop(id);
      for (var state : block.getStateDefinition().getPossibleStates()) {
        var model = models.get(state);
        if (model == models.missingModel()) throw new AssertionError("missing model " + state);
        var parts = new ArrayList<BlockStateModelPart>();
        model.collectParts(random, parts);
        int previous = faces;
        for (var part : parts) {
          // The crop models specify uncullable faces, including at plot boundaries.
          for (var quad : part.getQuads(null)) {
            if (quad.materialInfo().sprite().contents().name().getPath().equals("missingno"))
              throw new AssertionError("missing texture " + state);
            faces++;
          }
        }
        if (faces == previous) throw new AssertionError("empty model " + state);
        states++;
      }
      ages += 1 + block.getCropMaxAge();
    }
    record("baked " + all.size() + " species, " + ages + " age models, " + states + " block states, " + faces + " textured faces");
  }

  private void client(ClientTickEvent.Post event) {
    if (done) return;
    var mc = Minecraft.getInstance();
    try {
      if (failure != null) throw new AssertionError("server probe failed", failure);
      if (!created && mc.gui.overlay() == null && mc.gui.screen() instanceof TitleScreen title) {
        created = true;
        mc.createWorldOpenFlows().createFreshLevel("GardenVisual",
            new LevelSettings("IC2 garden", GameType.SURVIVAL, LevelSettings.DifficultySettings.DEFAULT,
                true, WorldDataConfiguration.DEFAULT), new WorldOptions(42, false, false),
            WorldPresets::createNormalWorldDimensions, title);
      }
      if (mc.player == null || mc.level == null || mc.gameMode == null) return;
      if (!checkedModels) { checkModels(mc); checkedModels = true; }
      if (mc.gui.overlay() != null || mc.gui.screen() != null) return;
      if (current >= 0 && current < ordinary.size() && confirmed != current) {
        if (previousPlant != current) { previousPlant = current; plantingTicks = 0; }
        plantingTicks++;
        var id = ordinary.get(current);
        var state = mc.level.getBlockState(BED);
        var held = mc.player.getMainHandItem();
        if (plantingTicks % 100 == 0) {
          record("waiting " + id + " target=" + state + " hand=" + held + " player=" + mc.player.position());
          if (plantingTicks >= 250) throw new AssertionError("could not plant " + id);
        }
        if (held.is(item(id)) && state.is(crop(id)) && held.getCount() == 1) {
          confirmed = current;
        } else if (held.is(item(id)) && held.getCount() == 2 && state.is(block("crop_stick")) && plantingTicks % 12 == 0 && mc.player.distanceToSqr(Vec3.atCenterOf(BED)) < 19) {
          mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
              new BlockHitResult(Vec3.atCenterOf(BED), Direction.UP, BED, false));
        }
        return;
      }
      int index = row;
      if (index < 0 || captured == index) return;
      String id = GALLERY.get(index);
      if (index != seen) { seen = index; stable = 0; rowTicks = 0; }
      if (++rowTicks > 250) throw new AssertionError("stage sync " + id);
      boolean analyzer = id.equals("missing_log_bed");
      if (analyzer) {
        if (!mc.player.getMainHandItem().is(Ic2Items.CROPNALYZER) || mc.player.isSpectator()
            || !mc.level.getBlockState(stagePos(0)).is(block("crop_stick"))) return;
        if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
        if (!scanned && rowTicks >= 16) {
          mc.gui.hud.getChat().clearMessages(false);
          scanned = true;
          mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
              new BlockHitResult(Vec3.atCenterOf(stagePos(0)), Direction.UP, stagePos(0), false));
        }
        if (!scanMessages.contains("北：层孔菇，已成熟。")
            || !scanMessages.contains("东：杨树树苗，已成熟。")
            || !scanMessages.contains("四邻各摆两株同种亲本，可缩短等候。")
            || scanMessages.stream().noneMatch(m -> m.contains("在中心耕地正下方垫原木"))
            || ElectricItem.manager.getCharge(mc.player.getMainHandItem()) != 9100) return;
      }
      boolean overview = analyzer || id.equals("breeding_beds") || id.equals("coral_forms");
      int maximum = overview ? -1 : crop(id).getCropMaxAge();
      if (id.equals("breeding_beds") && !mc.level.getBlockState(stagePos(2)).is(block("crop_stick"))) return;
      if (id.equals("coral_forms") && !mc.level.getBlockState(stagePos(2)).is(crop("bubble_coral_fan"))) return;
      for (int age = 0; age <= maximum; age++) {
        var block = crop(id);
        var state = mc.level.getBlockState(stagePos(age));
        if (!state.is(block) || state.getValue(block.getAgeProperty()) != age) return;
      }
      if (!analyzer && !mc.gui.hud.isHidden()) mc.gui.hud.toggle();
      mc.gui.toastManager().clear();
      if (++stable != (analyzer ? 8 : 36)) return;
      if (analyzer) {
        for (String line : scanMessages) record("chat " + line);
        record("scan missing_log_bed charge=10000->9100");
      }
      Screenshot.grab(mc.gameDirectory, id + ".png", mc.gameRenderer.mainRenderTarget(), 1,
          message -> {
            try {
              record("render " + id + (overview ? " field" : " stages 0.." + maximum));
              captured = index;
              if (index == GALLERY.size() - 1) mc.execute(() -> {
                done = true;
                mc.disconnectWithSavingScreen();
                mc.stop();
              });
            } catch (Exception err) { failure = err; }
          });
    } catch (Throwable err) {
      err.printStackTrace();
      try { Files.writeString(Path.of("error.txt"), err.toString()); } catch (Exception ignored) {}
      done = true;
      mc.stop();
    }
  }
}
