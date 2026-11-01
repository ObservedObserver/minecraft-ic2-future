package ic2.core.block.wireless;

import ic2.core.init.IC2Config;
import ic2.core.ref.Ic2Items;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

public enum WirelessTier implements StringRepresentable {
  NONE("none", 0),
  COPPER("copper", 1),
  GOLD("gold", 2),
  COMPOSITE("composite", 3),
  LAPOTRON("lapotron", 4);
  private final String name;
  public final int voltageTier;

  WirelessTier(String name, int tier) {
    this.name = name;
    this.voltageTier = tier;
  }

  public String getSerializedName() {
    return name;
  }

  public double packet() {
    return voltageTier == 0 ? 0 : 8 * Math.pow(4, voltageTier);
  }

  public int range() {
    return this == NONE ? 0 : IC2Config.balance.wireless.range[ordinal() - 1].get();
  }

  public double throughput() {
    return this == NONE ? 0 : IC2Config.balance.wireless.power[ordinal() - 1].get();
  }

  public double loss() {
    return this == NONE ? 0 : IC2Config.balance.wireless.loss[ordinal() - 1].get();
  }

  public static WirelessTier of(ItemStack stack) {
    if (stack.is(Ic2Items.WIRELESS_COPPER_CORE)) return COPPER;
    if (stack.is(Ic2Items.WIRELESS_GOLD_CORE)) return GOLD;
    if (stack.is(Ic2Items.WIRELESS_COMPOSITE_CORE)) return COMPOSITE;
    if (stack.is(Ic2Items.WIRELESS_LAPOTRON_CORE)) return LAPOTRON;
    return NONE;
  }
}
