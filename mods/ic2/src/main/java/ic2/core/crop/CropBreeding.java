package ic2.core.crop;

import ic2.api.crops.CropCard;
import ic2.api.crops.Crops;
import ic2.api.crops.ICropTile;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.util.RandomSource;

final class CropBreeding {
  private CropBreeding() {}

  // The default 1.12.2 Experimental registry, keyed by persistent crop ID.
  static final Set<String> CLASSIC =
      Set.of(
          "weed",
          "wheat",
          "carrots",
          "potato",
          "beetroots",
          "pumpkin",
          "melon",
          "dandelion",
          "poppy",
          "blackthorn",
          "tulip",
          "cyazint",
          "venomilia",
          "reed",
          "sticky_reed",
          "cocoa",
          "flax",
          "red_mushroom",
          "brown_mushroom",
          "nether_wart",
          "terra_wart",
          "oak_sapling",
          "spruce_sapling",
          "birch_sapling",
          "jungle_sapling",
          "acacia_sapling",
          "dark_oak_sapling",
          "ferru",
          "cyprium",
          "stagnium",
          "plumbiscus",
          "aurelia",
          "shining",
          "red_wheat",
          "coffee",
          "hops",
          "eating_plant",
          "blazereed",
          "bobs_yer_uncle_ranks_berries",
          "corium",
          "corpse_plant",
          "creeper_weed",
          "diareed",
          "egg_plant",
          "ender_blossom",
          "meat_rose",
          "milk_wart",
          "oil_berries",
          "slime_plant",
          "spidernip",
          "tearstalks",
          "withereed");

  static boolean isClassic(CropCard card) {
    return card.getOwner().equals("ic2") && CLASSIC.contains(card.getId());
  }

  record Offspring(CropCard card, boolean recipe) {}

  static Offspring choose(
      ICropTile center,
      List<TileEntityCrop> planted,
      List<TileEntityCrop> admitted,
      RandomSource random) {
    if (admitted.size() < 2) return null;
    if (planted.stream().allMatch(tile -> isClassic(tile.getCrop()))) {
      List<CropCard> candidates =
          Crops.instance.getCrops().stream().filter(CropBreeding::isClassic).toList();
      return weighted(center, candidates, admitted, random);
    }
    boolean directed = false;
    List<BreedingRecipe> eligible = new ArrayList<>();
    for (BreedingRecipe recipe : BreedingRecipe.values()) {
      if (recipe.hasPair(planted)) {
        directed = true;
        if (recipe.hasPair(admitted) && recipe.unmet(center).isEmpty()) eligible.add(recipe);
      }
    }
    if (directed) {
      BreedingRecipe chosen = roll(eligible, random);
      if (chosen == null) return null;
      CropCard child = Crops.instance.getCropCard("ic2", chosen.result());
      return child != null && child.canGrow(center) ? new Offspring(child, true) : null;
    }

    Set<CropCard> candidates = new LinkedHashSet<>();
    for (TileEntityCrop parent : admitted) candidates.add(parent.getCrop());
    return weighted(center, candidates, admitted, random);
  }

  static BreedingRecipe roll(List<BreedingRecipe> recipes, RandomSource random) {
    int total = 0;
    int cap = 0;
    for (BreedingRecipe recipe : recipes) {
      total += recipe.chance();
      cap = Math.max(cap, recipe.chance());
    }
    if (total == 0) return null;
    int ticket = random.nextInt(100 * total);
    if (ticket >= cap * total) return null;
    ticket %= total;
    for (BreedingRecipe recipe : recipes) {
      ticket -= recipe.chance();
      if (ticket < 0) return recipe;
    }
    throw new AssertionError("Invalid crop recipe ticket");
  }

  private static Offspring weighted(
      ICropTile center,
      Collection<CropCard> candidates,
      List<TileEntityCrop> parents,
      RandomSource random) {
    CropCard[] cards = candidates.toArray(CropCard[]::new);
    int total = 0;
    int[] cumulative = new int[cards.length];
    for (int i = 0; i < cards.length; i++) {
      int weight = 0;
      if (cards[i].canGrow(center)) {
        for (var parent : parents) weight += ratio(cards[i], parent.getCrop());
      }
      total += weight;
      cumulative[i] = total;
      if (TileEntityCrop.debugChance)
        System.out.printf("%s: weight %d, cumulative %d%n", cards[i].getId(), weight, total);
    }
    if (total == 0) return null;
    int ticket = random.nextInt(total);
    for (int i = 0; i < cards.length; i++) {
      if (ticket < cumulative[i]) return new Offspring(cards[i], false);
    }
    throw new AssertionError("Invalid crop weight ticket");
  }

  static int ratio(CropCard newCrop, CropCard oldCrop) {
    if (newCrop == oldCrop) {
      return 500;
    }

    int value = 0;
    int[] propOld = oldCrop.getProperties().getAllProperties();
    int[] propNew = newCrop.getProperties().getAllProperties();
    assert propOld.length == propNew.length;

    for (int i = 0; i < 5; i++) {
      int delta = Math.abs(propOld[i] - propNew[i]);
      value += -delta + 2;
    }

    for (String attributeNew : newCrop.getAttributes()) {
      for (String attributeOld : oldCrop.getAttributes()) {
        if (attributeNew.equalsIgnoreCase(attributeOld)) {
          value += 5;
        }
      }
    }

    int diff = newCrop.getProperties().tier() - oldCrop.getProperties().tier();
    if (diff > 1) {
      value -= 2 * diff;
    }

    if (diff < -3) {
      value -= -diff;
    }

    return Math.max(value, 0);
  }
}
