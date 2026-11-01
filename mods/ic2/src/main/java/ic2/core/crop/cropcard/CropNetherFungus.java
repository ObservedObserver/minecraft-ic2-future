package ic2.core.crop.cropcard;

import ic2.api.crops.ICropTile;
import ic2.api.crops.ICropType;
import ic2.core.IC2;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/** Nether tree crops retain the normal stem yield, with fungus and shroomlight byproducts. */
public class CropNetherFungus extends CropBaseSapling {
  public CropNetherFungus(ICropType type, Block block, ItemStack stem, ItemStack fungus) {
    super(type, block, "seeds", stem, fungus);
  }

  @Override
  public String[] getAttributes() {
    return new String[] {"Nether", "Mushroom", "Wood"};
  }

  @Override
  public boolean canGrow(ICropTile crop) {
    return crop.getCurrentAge() < this.getMaxAge();
  }

  @Override
  public ItemStack[] getGains(ICropTile crop) {
    List<ItemStack> drops = new ArrayList<>();
    drops.add(this.cropDrop.copy());
    if (IC2.random.nextInt(4) == 0) {
      drops.add(this.cropSapling.copy());
    }
    if (IC2.random.nextInt(10) == 0) {
      drops.add(new ItemStack(Items.SHROOMLIGHT));
    }
    return drops.toArray(new ItemStack[0]);
  }
}
