package audit;

import com.google.gson.Gson;
import ic2.api.crops.Crops;
import ic2.core.IC2;
import ic2.core.block.comp.Energy;
import ic2.core.block.machine.tileentity.TileEntityCropHarvester;
import ic2.core.crop.TileEntityCrop;
import ic2.core.item.ItemCropSeed;
import ic2.core.ref.Ic2Blocks;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Isolated native test mod. Time advances by crop/harvester scheduled events at 20 TPS. */
@Mod("garden_audit")
public class GardenYieldAudit {
  static final Identifier ID = Identifier.parse("garden_audit:fields");
  static final int ROUNDS = Integer.getInteger("audit.rounds", 3600);
  static final List<String> PLOTS =
      List.of(
          "chorus_flower",
          "bell_chorus",
          "sea_pickle",
          "sea_pickle_compact",
          "tidal_lantern_algae",
          "bamboo_flax",
          "fiber_bamboo",
          "shelf_mushroom",
          "layered_shelf_mushroom",
          "shroomlight_fungus",
          "nether_fungi",
          "flowering_azalea",
          "autumn_carpet_bush",
          "autumn_early",
          "coral_plants",
          "coral_fans",
          "coral_blocks",
          "specimens",
          "wet_specimens",
          "leaf_litter");

  public GardenYieldAudit(IEventBus bus) {
    bus.addListener(
        (RegisterEvent e) -> {
          if (e.getRegistryKey() == Registries.TEST_FUNCTION)
            e.register(
                Registries.TEST_FUNCTION,
                ID,
                () -> (Consumer<GameTestHelper>) GardenYieldAudit::start);
        });
    bus.addListener(
        (RegisterGameTestsEvent e) -> {
          var env = e.registerEnvironment(ID, new TestEnvironmentDefinition.AllOf(List.of()));
          var data =
              new TestData<>(env, Identifier.parse("ic2:gametest/empty7x7x7"), 12000, 0, true);
          e.registerTest(
              ID,
              new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, ID), data));
        });
  }

  static void start(GameTestHelper h) {
    String subset = System.getProperty("audit.plots", String.join(",", PLOTS));
    var runs = new ArrayDeque<Field>();
    for (String plot : subset.split(","))
      for (int gain : new int[] {1, 31})
        for (boolean machine : new boolean[] {false, true})
          runs.add(new Field(h, plot, gain, machine));
    next(h, runs);
  }

  static void next(GameTestHelper h, ArrayDeque<Field> runs) {
    if (runs.isEmpty()) {
      h.succeed();
      return;
    }
    var field = runs.remove();
    field.plant();
    h.runAfterDelay(
        12,
        () -> {
          field.measure();
          h.runAfterDelay(1, () -> next(h, runs));
        });
  }

  static final class Cell {
    final TileEntityCrop tile;
    int cycles;
    final Map<String, Integer> items = new TreeMap<>();

    Cell(TileEntityCrop tile) {
      this.tile = tile;
    }

    void add(ItemStack stack) {
      if (!stack.isEmpty())
        items.merge(
            BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),
            stack.getCount(),
            Integer::sum);
    }
  }

  static final class Field {
    final GameTestHelper h;
    final ServerLevel level;
    final BlockPos origin;
    final String plot;
    final int gain;
    final boolean machine;
    final Map<BlockPos, Cell> crops = new LinkedHashMap<>();
    TileEntityCropHarvester harvester;
    Player player;

    Field(GameTestHelper h, String plot, int gain, boolean machine) {
      this.h = h;
      this.level = h.getLevel();
      this.plot = plot;
      this.gain = gain;
      this.machine = machine;
      origin = h.absolutePos(new BlockPos(0, 6, 0));
    }

    boolean channels() {
      return plot.equals("sea_pickle") || plot.equals("tidal_lantern_algae");
    }

    boolean water(int x, int z) {
      if (plot.equals("leaf_litter")) return x == 2 && z % 3 == 1;
      return channels() ? (x + z) % 2 == 0 : x % 3 == 1 && z % 3 == 1;
    }

    boolean dark() {
      return plot.equals("shroomlight_fungus") || plot.equals("nether_fungi");
    }

    List<String> species() {
      if (plot.equals("autumn_early")) return List.of("autumn_carpet_bush");
      if (plot.equals("sea_pickle_compact")) return List.of("sea_pickle");
      if (plot.equals("nether_fungi")) return List.of("crimson_fungus", "warped_fungus");
      if (plot.equals("bamboo_flax")) return List.of("flax", "bamboo", "bamboo", "bamboo");
      if (plot.equals("wet_specimens"))
        return List.of("lily_pad", "kelp", "seagrass", "small_dripleaf", "big_dripleaf");
      if (plot.equals("specimens"))
        return List.of(
            ("red_shrub bush firefly_bush vine weeping_vines twisting_vines glow_lichen"
                    + " spore_blossom moss_block pale_moss_block moss_carpet pale_moss_carpet"
                    + " pale_hanging_moss hanging_roots crimson_roots warped_roots nether_sprouts"
                    + " short_grass tall_grass fern large_fern short_dry_grass tall_dry_grass"
                    + " dead_bush")
                .split(" "));
      if (plot.startsWith("coral_")) {
        var all = new ArrayList<String>();
        String suffix =
            switch (plot) {
              case "coral_plants" -> "_coral";
              case "coral_fans" -> "_coral_fan";
              default -> "_coral_block";
            };
        for (String family : List.of("tube", "brain", "bubble", "fire", "horn"))
          all.add(family + suffix);
        return all;
      }
      return List.of(plot);
    }

    void plant() {
      Block bed =
          switch (plot) {
            case "chorus_flower", "bell_chorus" -> Blocks.END_STONE;
            case "shelf_mushroom", "layered_shelf_mushroom", "autumn_carpet_bush", "autumn_early" ->
                Blocks.OAK_LOG;
            case "shroomlight_fungus", "nether_fungi" -> Blocks.CRIMSON_NYLIUM;
            default -> Blocks.DIRT;
          };
      // A closed dark room for fungi and identical overhead lamps for all other comparisons.
      for (int x = -1; x <= 8; x++)
        for (int z = -1; z <= 8; z++) {
          var p = origin.offset(x, 0, z);
          level.setBlock(
              p.above(2), (dark() ? Blocks.STONE : Blocks.GLOWSTONE).defaultBlockState(), 2);
          if (x == -1 || x == 8 || z == -1 || z == 8)
            for (int y = -1; y <= 1; y++)
              level.setBlock(p.above(y), Blocks.STONE.defaultBlockState(), 2);
        }

      for (int x = 0; x < 8; x++)
        for (int z = 0; z < 8; z++) {
          var p = origin.offset(x, 0, z);
          level.setBlock(p.above(), Blocks.AIR.defaultBlockState(), 2);
          level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
          level.setBlock(p.below(2), bed.defaultBlockState(), 2);
          boolean wet = water(x, z);
          level.setBlock(
              p.below(),
              wet
                  ? Blocks.WATER.defaultBlockState()
                  : Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7),
              2);
          if (dark() && !wet)
            level.setBlock(
                p,
                Ic2Blocks.CROP_STICK
                    .defaultBlockState()
                    .setValue(ic2.core.block.tileentity.Ic2TileEntityBlock.CROSSING_BASE, false),
                2);
        }
    }

    void populate() {
      player = h.makeMockPlayer(GameType.SURVIVAL);
      var types = species();
      int index = 0;
      for (int x = 0; x < 8; x++)
        for (int z = 0; z < 8; z++) {
          if (water(x, z)) continue;
          var p = origin.offset(x, 0, z);
          if (plot.equals("leaf_litter") && x != 4 && x != 5) continue;
          boolean support = plot.equals("leaf_litter") && x == 5;
          String id = support ? "poplar_sapling" : types.get(index++ % types.size());
          var card = Crops.instance.getCropCard("ic2", id);
          level.setBlock(
              p,
              Ic2Blocks.CROP_STICK
                  .defaultBlockState()
                  .setValue(ic2.core.block.tileentity.Ic2TileEntityBlock.CROSSING_BASE, false),
              2);
          var rack = (TileEntityCrop) level.getBlockEntity(p);
          if (support) {
            rack.transformCropBlock(card, card.getMaxAge());
            continue;
          }
          if (id.equals("leaf_litter")) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEAF_LITTER));
            rack.rightClick(player, InteractionHand.MAIN_HAND);
          } else {
            var seed = ItemCropSeed.generateItemStackFromValues(card, 1, gain, 1, 4);
            player.setItemInHand(InteractionHand.MAIN_HAND, seed);
            seed.getItem()
                .useOn(
                    new UseOnContext(
                        player,
                        InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false)));
          }
          var tile = (TileEntityCrop) level.getBlockEntity(p);
          h.assertTrue(
              tile.getCrop() == card && player.getMainHandItem().isEmpty(),
              "seed did not plant " + id + " at " + p);
          crops.put(p, new Cell(tile));
        }
      var mp = origin.offset(plot.equals("leaf_litter") ? 0 : 3, 1, 3);
      level.setBlock(mp, Ic2Blocks.CROP_HARVESTER.defaultBlockState(), 2);
      harvester = (TileEntityCropHarvester) level.getBlockEntity(mp);
    }

    void measure() {
      populate();
      for (var drop :
          level.getEntitiesOfClass(ItemEntity.class, new AABB(origin).expandTowards(7, 1, 7)))
        drop.discard();
      IC2.random.setSeed(132914L + gain);
      for (var c : crops.values()) {
        var t = c.tile;
        // Remove setup ticks, start every plot at its own post-harvest state.
        t.setCurrentAge(t.getCrop().getAgeAfterHarvest(t));
        t.setGrowthPoints(0);
        int light = t.getLightLevel();
        h.assertTrue(
            dark() ? light <= 7 : light >= (plot.equals("flowering_azalea") ? 12 : 9),
            "light " + light + " at " + t.getBlockPos() + " in " + plot);
      }
      harvester.scanX = -4;
      harvester.scanY = -1;
      harvester.scanZ = -4;
      int scans = 0;
      for (int r = 1; r <= ROUNDS; r++) {
        for (var c : crops.values()) {
          var t = c.tile;
          if ((r - 1) % 32 == 0) {
            t.setStorageWater(160);
            t.setStorageNutrients(120);
            t.updateTerrainHumidity();
            t.updateTerrainNutrients();
            t.updateTerrainAirQuality();
          }
          t.performTick();
          h.assertTrue(t.getCrop() != null, "crop died at " + t.getBlockPos() + " on " + plot);
        }
        // One 9×9×3 machine probe per 10 ticks; manual inspection uses the same positions and
        // times.
        for (int n = r * 256 / 10; scans < n; scans++) {
          int i = (scans + 1) % 243;
          var pos = harvester.getBlockPos().offset(i % 9 - 4, i / 81 - 1, (i / 9) % 9 - 4);
          var c = crops.get(pos);
          int before = c == null ? -1 : c.tile.getCurrentAge();
          if (machine) {
            harvester.getComponent(Energy.class).addEnergy(200);
            harvester.scan();
            if (c != null && before != c.tile.getCurrentAge()) {
              for (int s = 0; s < harvester.contentSlot.size(); s++)
                c.add(harvester.contentSlot.get(s));
              harvester.contentSlot.clear();
            }
          } else if (c != null
              && before
                  == (plot.equals("autumn_early")
                      ? 3
                      : c.tile.getCrop().getOptimalHarvestAge(c.tile))) {
            if (plot.equals("autumn_early") && player.getMainHandItem().isEmpty())
              player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
            c.tile.rightClick(player, InteractionHand.MAIN_HAND);
            for (var drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos))) {
              c.add(drop.getItem());
              drop.discard();
            }
          }
          if (c != null && before != c.tile.getCurrentAge()) c.cycles++;
          if (scans + 1 == 14400) report(144000L);
        }
        if (r == ROUNDS) report((long) r * 256);
      }
    }

    void report(long ticks) {
      var rows = new TreeMap<String, List<Cell>>();
      for (var c : crops.values())
        rows.computeIfAbsent(c.tile.getCrop().getId(), k -> new ArrayList<>()).add(c);
      for (var e : rows.entrySet()) {
        var cells = e.getValue();
        var items = new TreeMap<String, Integer>();
        for (var c : cells) c.items.forEach((id, n) -> items.merge(id, n, Integer::sum));
        int min = cells.stream().mapToInt(c -> c.cycles).min().orElseThrow();
        int cycles = cells.stream().mapToInt(c -> c.cycles).sum();
        System.out.println(
            "GARDEN_YIELD "
                + new Gson()
                    .toJson(
                        Map.of(
                            "plot",
                            plot,
                            "crop",
                            e.getKey(),
                            "gain",
                            gain,
                            "machine",
                            machine,
                            "ticks",
                            ticks,
                            "plants",
                            cells.size(),
                            "minCycles",
                            min,
                            "cycles",
                            cycles,
                            "items",
                            items)));
        if (ticks == (long) ROUNDS * 256 && min < 10)
          for (var c : cells)
            if (c.cycles < 10) {
              var t = c.tile;
              var p = t.getBlockPos();
              System.out.println(
                  "FIELD_DIAGNOSTIC "
                      + plot
                      + " @"
                      + p.subtract(origin)
                      + " age="
                      + t.getCurrentAge()
                      + " light="
                      + t.getLightLevel()
                      + " state="
                      + level.getBlockState(p)
                      + " bed="
                      + level.getBlockState(p.below(2))
                      + " live="
                      + (t == level.getBlockEntity(p))
                      + " growth="
                      + t.getCrop().canGrow(t)
                      + " cycles="
                      + c.cycles);
            }
        h.assertTrue(
            ticks != (long) ROUNDS * 256 || min >= 10,
            "fewer than ten cycles on " + plot + "/" + e.getKey() + ": " + min);
      }
    }
  }
}
