package ic2.core.block.wireless;

import ic2.core.ContainerFullInv;
import ic2.core.ref.Ic2ScreenHandlers;
import ic2.core.slot.SlotInvSlot;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;

public class ContainerWirelessPower extends ContainerFullInv<TileEntityWirelessPower> {
  public ContainerWirelessPower(int id, Inventory inventory, TileEntityWirelessPower base) {
    super(Ic2ScreenHandlers.WIRELESS_POWER, id, inventory, base, 320, 240);
    addSlot(new SlotInvSlot(base.coreSlot, 0, 16, 24));
  }

  @Override
  public List<String> getNetworkedFields() {
    var fields = super.getNetworkedFields();
    fields.addAll(
        List.of(
            "mode",
            "enabled",
            "chunkLoading",
            "stored",
            "sent",
            "received",
            "lost",
            "totalLoss",
            "status",
            "displayStatus",
            "upstreamVisualStatus",
            "downstreamVisualStatus",
            "upstreamDisplay",
            "downstreamDisplay",
            "upstreamStatus",
            "downstreamStatus",
            "upstreamDistance",
            "downstreamDistance",
            "range",
            "throughput",
            "lossRatio"));
    return fields;
  }
}
