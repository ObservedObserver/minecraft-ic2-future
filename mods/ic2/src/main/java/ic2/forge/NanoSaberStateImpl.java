package ic2.forge;

import ic2.api.item.INanoSaberState;
import ic2.core.util.StackUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

final class NanoSaberStateImpl implements INanoSaberState {
  private static final String NBT_ACTIVE = "active";
  private static final String NBT_ENERGY_TICK = "nanoSaberEnergyTick";

  private final ItemStack stack;

  NanoSaberStateImpl(ItemStack stack) {
    this.stack = stack;
  }

  @Override
  public boolean isActive() {
    CompoundTag nbt = StackUtil.getTag(this.stack);
    return nbt != null && nbt.getBooleanOr(NBT_ACTIVE, false);
  }

  @Override
  public void setActive(boolean active) {
    StackUtil.setTagValue(this.stack, NBT_ACTIVE, net.minecraft.nbt.ByteTag.valueOf(active));
  }

  @Override
  public int getEnergyTick() {
    CompoundTag nbt = StackUtil.getTag(this.stack);
    return nbt == null ? 0 : Math.floorMod(nbt.getIntOr(NBT_ENERGY_TICK, 0), 64);
  }

  @Override
  public void setEnergyTick(int energyTick) {
    // Item capability providers are recreated on every query. Keep the timer on the stack,
    // including across inventory moves and saves; both idle drain periods divide 64 ticks.
    int tick = Math.floorMod(energyTick, 64);
    if (tick == 0) {
      StackUtil.removeTagValue(this.stack, NBT_ENERGY_TICK);
    } else {
      StackUtil.setTagValue(this.stack, NBT_ENERGY_TICK, net.minecraft.nbt.IntTag.valueOf(tick));
    }
  }
}
