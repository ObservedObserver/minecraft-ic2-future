package ic2.core.entity.boring;

import static ic2.core.entity.boring.BoringParts.*;

import ic2.core.ref.Ic2ScreenHandlers;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

public final class BoringMenu extends AbstractContainerMenu {
  public final ContainerData data;
  public final BoringMachineEntity machine;

  public BoringMenu(int id, Inventory player) {
    this(id, player, null, new SimpleContainer(SIZE), new SimpleContainerData(5));
  }

  public BoringMenu(int id, Inventory player, BoringMachineEntity machine) {
    this(
        id,
        player,
        machine,
        machine.inventory,
        new ContainerData() {
          public int get(int i) {
            return switch (i) {
              case 0 -> (int) (machine.energy / 16);
              case 1 -> machine.liningMode;
              case 2 -> machine.cargoEnd() - CARGO;
              case 3 -> machine.headSize();
              case 4 -> machine.speedGear;
              default -> 0;
            };
          }

          public void set(int i, int value) {}

          public int getCount() {
            return 5;
          }
        });
  }

  private BoringMenu(
      int id,
      Inventory player,
      BoringMachineEntity machine,
      Container inventory,
      ContainerData data) {
    super(Ic2ScreenHandlers.BORING_MACHINE, id);
    this.machine = machine;
    this.data = data;
    addDataSlots(data);
    for (int i = 0; i < SIZE; i++) {
      final int index = i;
      int x = i < CARGO ? 16 + i * 25 : 47 + (i - CARGO) % 9 * 18;
      int y = i < CARGO ? 36 : 92 + (i - CARGO) / 9 * 18;
      addSlot(
          new Slot(inventory, i, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
              return BoringParts.accepts(index, stack)
                  && (machine == null
                      || machine.editable(player.player) && machine.canChange(index, stack))
                  && (index < CARGO || index < CARGO + data.get(2));
            }

            @Override
            public boolean mayPickup(Player p) {
              return machine == null
                  || machine.editable(p) && machine.canChange(index, ItemStack.EMPTY);
            }

            @Override
            public int getMaxStackSize() {
              return index <= REAR ? 1 : 64;
            }

            @Override
            public boolean isActive() {
              return index < CARGO || index < CARGO + data.get(2);
            }
          });
    }
    for (int r = 0; r < 3; r++)
      for (int c = 0; c < 9; c++)
        addSlot(new Slot(player, c + r * 9 + 9, 47 + c * 18, 160 + r * 18));
    for (int c = 0; c < 9; c++) addSlot(new Slot(player, c, 47 + c * 18, 218));
  }

  @Override
  public boolean stillValid(Player p) {
    return machine == null || machine.editable(p);
  }

  @Override
  public boolean clickMenuButton(Player p, int id) {
    if (machine == null || !stillValid(p)) return false;
    if (id == 0) {
      machine.liningMode = (machine.liningMode + 1) % 3;
      return true;
    }
    if (id == 1) return machine.turn(p);
    if (id == 2) {
      p.closeContainer();
      p.startRiding(machine);
      return true;
    }
    if (id == 3) {
      machine.speedGear = (machine.speedGear + 1) % 3;
      return true;
    }
    return false;
  }

  @Override
  public ItemStack quickMoveStack(Player p, int index) {
    if (!stillValid(p) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
    var slot = slots.get(index);
    if (!slot.hasItem() || !slot.mayPickup(p)) return ItemStack.EMPTY;
    var stack = slot.getItem();
    var before = stack.copy();
    boolean moved = false;
    if (index < SIZE) moved = moveItemStackTo(stack, SIZE, slots.size(), true);
    else {
      for (int i = 0; i < CARGO && !stack.isEmpty(); i++)
        if (slots.get(i).mayPlace(stack)) moved |= moveItemStackTo(stack, i, i + 1, false);
      if (!stack.isEmpty()) moved |= moveItemStackTo(stack, CARGO, CARGO + data.get(2), false);
    }
    if (!moved) return ItemStack.EMPTY;
    if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
    else slot.setChanged();
    slot.onTake(p, stack);
    return before;
  }
}
