package ic2.core.crop;

import static ic2.core.crop.CropRequirement.*;

import ic2.api.crops.CropCard;
import ic2.api.crops.ICropTile;
import java.util.List;

public enum BreedingRecipe {
  AZALEA("azalea", "peony", "flowering_azalea", 50, LIGHT_12),
  SHELF("poplar_sapling", "shelf_mushroom", "layered_shelf_mushroom", 20, LOG_BED, LIGHT_9),
  BAMBOO("bamboo", "flax", "fiber_bamboo", 16, LIGHT_9),
  FUNGUS("crimson_fungus", "warped_fungus", "shroomlight_fungus", 12, NYLIUM_BED, DARK_7),
  ALGAE("sea_pickle", "kelp", "tidal_lantern_algae", 20, OPPOSITE_WATER),
  CHORUS("chorus_flower", "big_dripleaf", "bell_chorus", 14, END_STONE_BED, WATER),
  AUTUMN("layered_shelf_mushroom", "red_shrub", "autumn_carpet_bush", 18, LOG_BED, LIGHT_9);
  private final String first, second, result;
  private final int chance;
  private final List<CropRequirement> requirements;

  BreedingRecipe(
      String first, String second, String result, int chance, CropRequirement... requirements) {
    this.first = first;
    this.second = second;
    this.result = result;
    this.chance = chance;
    this.requirements = List.of(requirements);
  }

  public String first() {
    return first;
  }

  public String second() {
    return second;
  }

  public String result() {
    return result;
  }

  public int chance() {
    return chance;
  }

  public List<CropRequirement> requirements() {
    return requirements;
  }

  public boolean hasParent(CropCard card) {
    return card != null
        && card.getOwner().equals("ic2")
        && (first.equals(card.getId()) || second.equals(card.getId()));
  }

  public List<CropRequirement> unmet(ICropTile tile) {
    return requirements.stream().filter(requirement -> !requirement.matches(tile)).toList();
  }

  boolean hasPair(List<TileEntityCrop> plants) {
    boolean foundFirst = false;
    boolean foundSecond = false;
    for (var plant : plants) {
      var card = plant.getCrop();
      if (hasParent(card) && plant.getCurrentAge() == card.getMaxAge()) {
        foundFirst |= first.equals(card.getId());
        foundSecond |= second.equals(card.getId());
      }
    }
    return foundFirst && foundSecond;
  }
}
