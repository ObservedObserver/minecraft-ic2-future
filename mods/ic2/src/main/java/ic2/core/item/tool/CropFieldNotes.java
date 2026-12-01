package ic2.core.item.tool;

import ic2.api.crops.CropCard;
import ic2.core.IC2;
import ic2.core.crop.BreedingRecipe;
import ic2.core.crop.TileEntityCrop;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

final class CropFieldNotes {
  private CropFieldNotes() {}

  static void scanPlant(Player player, TileEntityCrop tile) {
    if (!(player instanceof ServerPlayer reader)) return;
    CropCard crop = tile.getCrop();
    for (var recipe : BreedingRecipe.values()) {
      if ("ic2".equals(crop.getOwner())
          && recipe.result().equals(crop.getId())
          && (tile.wasBredByRecipe() || recipe != BreedingRecipe.AZALEA)) {
        if (!knows(reader, recipe)) {
          IC2.grantAdvancement(reader, path(recipe));
          say(reader, "discovered", plant(recipe.result()));
        }
        entry(reader, recipe);
        say(reader, "propagate");
      }
      if (recipe.hasParent(crop)) {
        if (knows(reader, recipe)) entry(reader, recipe);
        else say(reader, "hint." + recipe.result());
      }
    }
    say(reader, "journal_help");
  }

  static void scanCenter(Player player, TileEntityCrop tile) {
    var level = tile.getLevel();
    if (level == null) return;
    Map<String, Integer> nearby = new HashMap<>();
    for (Direction direction : Direction.Plane.HORIZONTAL) {
      var pos = tile.getBlockPos().relative(direction);
      if (!level.hasChunkAt(pos)
          || !(level.getBlockEntity(pos) instanceof TileEntityCrop side)
          || side.getCrop() == null) continue;
      var crop = side.getCrop();
      boolean mature = side.getCurrentAge() >= crop.getMaxAge();
      say(
          player,
          mature ? "mature" : "young",
          label("side." + direction.getName()),
          Component.translatable(crop.getUnlocalizedName()));
      if ("ic2".equals(crop.getOwner())) nearby.merge(crop.getId(), 1, Integer::sum);
    }
    boolean matched = false;
    for (var recipe : BreedingRecipe.values()) {
      if (!nearby.containsKey(recipe.first()) || !nearby.containsKey(recipe.second())) continue;
      matched = true;
      if (recipe != BreedingRecipe.ALGAE
          && (nearby.get(recipe.first()) < 2 || nearby.get(recipe.second()) < 2))
        say(player, "more_parents");
      var missing = recipe.unmet(tile);
      if (missing.isEmpty())
        say(player, "bed_ready", plant(recipe.first()), plant(recipe.second()));
      else
        for (var need : missing)
          say(
              player,
              "missing",
              plant(recipe.first()),
              plant(recipe.second()),
              label("need." + need.name().toLowerCase(Locale.ROOT)));
    }
    if (!matched) say(player, "layout");
    say(player, "journal_help");
  }

  static void showJournal(Player player) {
    if (!(player instanceof ServerPlayer reader)) return;
    int count = 0;
    for (var recipe : BreedingRecipe.values()) {
      if (knows(reader, recipe)) {
        entry(reader, recipe);
        count++;
      }
    }
    say(reader, "progress", count, BreedingRecipe.values().length);
  }

  private static boolean knows(ServerPlayer player, BreedingRecipe recipe) {
    var holder = player.level().getServer().getAdvancements().get(IC2.getIdentifier(path(recipe)));
    return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
  }

  private static String path(BreedingRecipe recipe) {
    return "field_notes/" + recipe.result();
  }

  private static void entry(Player player, BreedingRecipe recipe) {
    say(
        player,
        "entry",
        plant(recipe.first()),
        plant(recipe.second()),
        plant(recipe.result()),
        recipe.chance(),
        label("use." + recipe.result()));
  }

  private static Component plant(String id) {
    return Component.translatable("ic2.crop." + id);
  }

  private static Component label(String id, Object... args) {
    return Component.translatable("ic2.crop_notes." + id, args);
  }

  private static void say(Player player, String id, Object... args) {
    player.sendSystemMessage(label(id, args));
  }
}
