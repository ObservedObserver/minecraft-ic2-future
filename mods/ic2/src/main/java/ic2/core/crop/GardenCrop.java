package ic2.core.crop;

import ic2.api.crops.CropProperties;
import ic2.api.crops.ICropTile;
import ic2.core.block.tileentity.Ic2TileEntityBlock;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Specimens and domesticated varieties introduced with the garden breeding routes. */
public final class GardenCrop extends Ic2CropCard {
  private static final EnumSet<Ic2CropType> WETLAND =
      EnumSet.range(Ic2CropType.lilyPad, Ic2CropType.bigDripleaf);
  private static final EnumSet<Ic2CropType> CORALS =
      EnumSet.range(Ic2CropType.tubeCoral, Ic2CropType.hornCoralBlock);
  private static final CropProperties PROPERTIES = new CropProperties(2, 1, 1, 0, 3, 1);
  private final Ic2CropType type;
  private final Item harvestItem;

  GardenCrop(Ic2CropType type) {
    super(type);
    this.type = type;
    harvestItem =
        switch (type) {
          case chorusFlower, bellChorus -> Items.CHORUS_FRUIT;
          case layeredShelfMushroom -> Items.SHELF_MUSHROOM;
          case fiberBamboo -> Items.BAMBOO;
          case shroomlightFungus -> Items.SHROOMLIGHT;
          case tidalLanternAlgae -> Items.SEA_PICKLE;
          case autumnCarpetBush -> Items.LEAF_LITTER;
          default ->
              BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(type.getName()));
        };
  }

  @Override
  public Block getCropBlock() {
    return type.getCropBlock();
  }

  @Override
  public CropProperties getProperties() {
    return PROPERTIES;
  }

  @Override
  public String[] getAttributes() {
    if (CORALS.contains(type)) return new String[] {"Water", "Colorful", "Coral"};
    if (WETLAND.contains(type) || type == Ic2CropType.tidalLanternAlgae)
      return new String[] {"Water", "Green"};
    return switch (type) {
      case shelfMushroom, layeredShelfMushroom, shroomlightFungus ->
          new String[] {"Mushroom", "Wood"};
      case chorusFlower, bellChorus -> new String[] {"Ender", "Fruit"};
      case fiberBamboo -> new String[] {"Reed", "Silk", "Wood"};
      default -> new String[] {"Leaves", "Green"};
    };
  }

  @Override
  public boolean canGrow(ICropTile tile) {
    if (!super.canGrow(tile)) return false;
    if (WETLAND.contains(type) || CORALS.contains(type)) return CropRequirement.WATER.matches(tile);
    return switch (type) {
      case shelfMushroom -> CropRequirement.LOG_BED.matches(tile);
      case layeredShelfMushroom, autumnCarpetBush ->
          CropRequirement.LOG_BED.matches(tile) && CropRequirement.LIGHT_9.matches(tile);
      case fiberBamboo -> CropRequirement.LIGHT_9.matches(tile);
      case shroomlightFungus ->
          CropRequirement.NYLIUM_BED.matches(tile) && CropRequirement.DARK_7.matches(tile);
      case tidalLanternAlgae ->
          CropRequirement.cardinalWater(tile.getWorldObj(), tile.getPosition()) > 0;
      case chorusFlower -> CropRequirement.END_STONE_BED.matches(tile);
      case bellChorus ->
          CropRequirement.END_STONE_BED.matches(tile) && CropRequirement.WATER.matches(tile);
      case leafLitter -> nextToMaturePoplar(tile);
      default -> true;
    };
  }

  private static boolean nextToMaturePoplar(ICropTile tile) {
    Level world = tile.getWorldObj();
    for (Direction side : Direction.Plane.HORIZONTAL) {
      BlockPos adjacent = tile.getPosition().relative(side);
      if (!world.hasChunkAt(adjacent)) continue;
      if (world.getBlockEntity(adjacent) instanceof TileEntityCrop neighbour
          && neighbour.getCrop() == Ic2Crops.cropPoplarSapling
          && neighbour.getCurrentAge() == neighbour.getCrop().getMaxAge()) return true;
    }
    return false;
  }

  @Override
  public int getGrowthDuration(ICropTile tile) {
    if (CORALS.contains(type) && getId().endsWith("_block")) return 1200;
    return switch (type) {
      case layeredShelfMushroom -> 600;
      case fiberBamboo -> 2100;
      case bellChorus -> 800;
      default -> 400;
    };
  }

  @Override
  public int getAgeAfterHarvest(ICropTile tile) {
    return switch (type) {
      case chorusFlower, bellChorus, autumnCarpetBush -> 2;
      default -> getMaxAge() - 1;
    };
  }

  @Override
  public boolean hasSeedBag() {
    return type != Ic2CropType.leafLitter;
  }

  @Override
  public boolean canCross(ICropTile tile) {
    return type != Ic2CropType.leafLitter && tile.getCurrentAge() == getMaxAge();
  }

  @Override
  public boolean isWeed(ICropTile tile) {
    return type != Ic2CropType.leafLitter && super.isWeed(tile);
  }

  @Override
  public boolean canBeHarvested(ICropTile tile) {
    if (!super.canBeHarvested(tile)) return false;
    return type != Ic2CropType.tidalLanternAlgae
        || CropRequirement.cardinalWater(tile.getWorldObj(), tile.getPosition()) > 0;
  }

  @Override
  public ItemStack[] getGains(ICropTile tile) {
    if (type == Ic2CropType.fiberBamboo) {
      return new ItemStack[] {new ItemStack(Items.BAMBOO, 3), new ItemStack(Items.STRING)};
    }
    if (type == Ic2CropType.autumnCarpetBush && tile.getCurrentAge() == 3) {
      return new ItemStack[] {new ItemStack(Items.RED_SHRUB)};
    }
    int count =
        switch (type) {
          case bellChorus, autumnCarpetBush -> 3;
          case layeredShelfMushroom -> 2;
          case tidalLanternAlgae ->
              CropRequirement.cardinalWater(tile.getWorldObj(), tile.getPosition()) >= 3 ? 2 : 1;
          default -> 1;
        };
    return new ItemStack[] {new ItemStack(harvestItem, count)};
  }

  @Override
  public int getGainBonusRolls(ItemStack gain) {
    return type == Ic2CropType.bellChorus ? gain.getCount() : 1;
  }

  /** Computes the light from the new state, including before its tile is installed. */
  public static BlockState withTidalLight(Level world, BlockPos pos, BlockState state) {
    if (!state.hasProperty(Ic2TileEntityBlock.ALGAE_LIGHT)) return state;
    Ic2TileEntityBlock block = (Ic2TileEntityBlock) state.getBlock();
    int sources =
        state.getValue(block.getAgeProperty()) == block.getCropMaxAge()
            ? CropRequirement.cardinalWater(world, pos)
            : 0;
    return state.setValue(Ic2TileEntityBlock.ALGAE_LIGHT, sources == 0 ? 0 : 3 + 3 * sources);
  }
}
