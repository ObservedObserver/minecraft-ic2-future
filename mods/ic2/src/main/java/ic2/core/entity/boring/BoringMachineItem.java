package ic2.core.entity.boring;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public final class BoringMachineItem extends Item {
  public BoringMachineItem(Properties properties) {
    super(properties);
  }

  @Override
  public InteractionResult useOn(UseOnContext c) {
    var player = c.getPlayer();
    if (player == null) return InteractionResult.FAIL;
    if (c.getLevel().isClientSide()) return InteractionResult.SUCCESS;
    var machine = new BoringMachineEntity(ic2.core.ref.Ic2Entities.BORING_MACHINE, c.getLevel());
    machine.place(
        c.getClickedPos().relative(c.getClickedFace()), player.getDirection(), player.getUUID());
    if (!machine.clearForPlacement()
        || !c.getLevel().mayInteract(player, machine.blockPosition())) {
      player.sendOverlayMessage(Component.translatable("boring.ic2.space"));
      return InteractionResult.FAIL;
    }
    machine.restoreChassis(c.getItemInHand());
    if (c.getLevel().addFreshEntity(machine)) {
      if (!player.getAbilities().instabuild) c.getItemInHand().shrink(1);
      player.sendOverlayMessage(Component.translatable("boring.ic2.help"));
      return InteractionResult.SUCCESS;
    }
    return InteractionResult.FAIL;
  }
}
