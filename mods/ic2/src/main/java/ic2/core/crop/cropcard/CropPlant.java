package ic2.core.crop.cropcard;

import ic2.api.crops.CropProperties;
import ic2.api.crops.ICropTile;
import ic2.api.crops.ICropType;
import ic2.core.crop.CropBase;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** A harvestable plant that produces its own item, rather than a processed material. */
public class CropPlant extends CropBase {
  private final Block cropBlock;
  private final String[] attributes;
  private final int minimumLight;

  public CropPlant(
      ICropType type, Block block, ItemStack harvest, int minimumLight, String... attributes) {
    super(type, harvest.copy());
    this.cropBlock = block;
    this.minimumLight = minimumLight;
    this.attributes = attributes.clone();
  }

  @Override
  public Block getCropBlock() {
    return this.cropBlock;
  }

  @Override
  public CropProperties getProperties() {
    return new CropProperties(2, 1, 1, 0, 3, 1);
  }

  @Override
  public String[] getAttributes() {
    return this.attributes.clone();
  }

  @Override
  public boolean canGrow(ICropTile crop) {
    return crop.getCurrentAge() < this.getMaxAge() && crop.getLightLevel() >= this.minimumLight;
  }

  @Override
  public ItemStack getGain(ICropTile crop) {
    return this.cropDrop.copy();
  }

  @Override
  public int getGrowthDuration(ICropTile crop) {
    return 600;
  }

  @Override
  public int getAgeAfterHarvest(ICropTile crop) {
    return this.getMaxAge() - 1;
  }
}
