package dev.ic2.infrastructure.boring;

import static dev.ic2.infrastructure.boring.BoringParts.*;

import dev.ic2.infrastructure.Infrastructure;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;

/** One entry point, three server-authoritative views over separate inventories. */
public final class BoringMenu extends AbstractContainerMenu {
  public static final int SAMPLE = SIZE, PLAYER = SIZE + 1, PAGE_SIZE = 27;
  public static final List<String> STATUSES = List.of("idle", "running", "space", "equipment", "energy",
      /* Retired status slot 5, keep network indices stable. */ "idle", "seal", "material", "material_invalid", "unloaded", "occupied", "protected",
      "water", "cooling", "fluid", "drill", "cache", "cargo", "floor", "changed", "blocked",
      "head_broken", "finish_step", "charging", "energy_capacity");
  private static final int STEP_COST_LOW = 13, STEP_DEFICIT_LOW = 15, DATA_SIZE = 17;
  public final ContainerData data;
  public final BoringMachineEntity machine;
  private final SimpleContainer sample = new SimpleContainer(1);
  private int selectedTab, selectedPage;
  private boolean automaticOnBoard;

  public BoringMenu(int id, Inventory player) { this(id, player, null); }

  public BoringMenu(int id, Inventory player, BoringMachineEntity machine) {
    super(Infrastructure.BORING_MENU.get(), id);
    this.machine = machine;
    Container inventory = machine == null ? new SimpleContainer(SIZE) : machine.inventory;
    data = machine == null ? new SimpleContainerData(DATA_SIZE) : new ContainerData() {
      public int get(int i) {
        return switch (i) {
          case 0 -> (int) (machine.energy / 16);
          case 1 -> machine.liningMode;
          case 2 -> machine.cargoEnd() - CARGO;
          case 3 -> machine.headSize();
          case 4 -> machine.speedGear;
          case 5 -> machine.supplyCapacity();
          case 6 -> selectedTab;
          case 7 -> selectedPage;
          case 8 -> Math.max(0, STATUSES.indexOf(machine.status()));
          case 9 -> machine.materialCount();
          case 10 -> machine.cargoUsed();
          case 11 -> automaticOnBoard ? 1 : 0;
          case 12 -> machine.lightSpacing();
          case STEP_COST_LOW -> (short) machine.energyRequired();
          case STEP_COST_LOW + 1 -> (short) (machine.energyRequired() >>> 16);
          case STEP_DEFICIT_LOW -> (short) machine.energyDeficit();
          case STEP_DEFICIT_LOW + 1 -> (short) (machine.energyDeficit() >>> 16);
          default -> 0;
        };
      }
      public void set(int i, int value) {}
      public int getCount() { return DATA_SIZE; }
    };
    addDataSlots(data);
    for (int i = 0; i < SIZE; i++) {
      final int index = i;
      boolean supply = i == MATERIAL || i >= SUPPLY && i < LIGHTS;
      int local = i >= LIGHTS ? i - LIGHTS : supply ? supplyIndex(i) : i - CARGO;
      int equipment = i == FUEL ? 7 : i;
      int x = i < CARGO && !supply ? 60 + equipment % 4 * 50 : 69 + local % 9 * 18;
      int y = i >= LIGHTS ? 134 : i < CARGO && !supply ? 74 + equipment / 4 * 36 : 80 + local % PAGE_SIZE / 9 * 18;
      addSlot(new Slot(inventory, i, x, y) {
        public boolean isActive() {
          if (index >= LIGHTS) return tab() == 2 && data.get(5) > 0;
          if (index < CARGO && index != MATERIAL) return tab() == 0;
          if (index >= CARGO && index < CARGO_LIMIT)
            return tab() == 1 && index < CARGO + data.get(2) && (index - CARGO) / PAGE_SIZE == page();
          return tab() == 2 && supplyIndex(index) / PAGE_SIZE == page()
              && (supplyIndex(index) < data.get(5) || hasItem());
        }
        public boolean mayPlace(ItemStack stack) {
          return isActive() && BoringParts.accepts(index, stack)
              && (!supply || supplyIndex(index) < data.get(5))
              && (machine == null || machine.editable(player.player) && machine.canChange(index, stack));
        }
        public boolean mayPickup(Player p) {
          return isActive() && (machine == null || machine.editable(p) && machine.canChange(index, ItemStack.EMPTY));
        }
        public int getMaxStackSize() { return index <= REAR ? 1 : 64; }
      });
    }
    addSlot(new Slot(sample, 0, 276, 61) {
      public boolean isActive() { return tab() == 2; }
      public boolean mayPlace(ItemStack stack) { return false; }
      public boolean mayPickup(Player p) { return false; }
      public boolean isFake() { return true; }
    });
    for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++)
      addSlot(new Slot(player, c + r * 9 + 9, 69 + c * 18, 162 + r * 18));
    for (int c = 0; c < 9; c++) addSlot(new Slot(player, c, 69 + c * 18, 220));
    if (machine != null) sample.setItem(0, machine.liningMaterial());
  }

  public int tab() { return data.get(6); }
  public int page() { return data.get(7); }
  public int pages() { return tab() == 1 ? Math.max(1, (data.get(2) + 26) / 27) : tab() == 2 ? Math.max(1, (data.get(5) + 26) / 27) : 1; }
  public String status() { return STATUSES.get(Math.clamp(data.get(8), 0, STATUSES.size() - 1)); }

  public Component statusMessage() {
    return BoringMachineEntity.statusMessage(status(), energyValue(STEP_COST_LOW), energyValue(STEP_DEFICIT_LOW));
  }

  private int energyValue(int lowSlot) {
    // Container data packets transport signed shorts. Combine both halves of the EU amount.
    return (data.get(lowSlot) & 0xffff) | (data.get(lowSlot + 1) << 16);
  }

  @Override public void broadcastChanges() {
    if (machine != null) {
      selectedPage = Math.min(selectedPage, pages() - 1);
      sample.setItem(0, machine.liningMaterial());
    }
    super.broadcastChanges();
  }
  @Override public boolean stillValid(Player p) { return machine == null || machine.editable(p); }

  @Override public boolean clickMenuButton(Player p, int id) {
    if (machine == null || !stillValid(p)) return false;
    if (id >= 10 && id <= 12) { selectedTab = id - 10; selectedPage = 0; resetQuickCraft(); return true; }
    if (id == 20 || id == 21) { selectedPage = Math.clamp(selectedPage + (id == 20 ? -1 : 1), 0, pages() - 1); resetQuickCraft(); return true; }
    if (id == 5) {
      selectedTab = status().equals("cargo") ? 1 : List.of("material", "material_invalid", "seal").contains(status()) ? 2 : 0;
      selectedPage = 0; resetQuickCraft(); return true;
    }
    if (id == 0 && tab() == 2 && machine.has(LINING)) { machine.liningMode = (machine.liningMode + 1) % 3; return true; }
    if (id == 7 && tab() == 2 && machine.has(LINING)) { machine.cycleLightSpacing(); return true; }
    if (id == 6 && tab() == 2) {
      if (getCarried().getItem() instanceof BlockItem) machine.selectMaterial(getCarried());
      return true;
    }
    if (tab() != 0) return false;
    if (id == 1) return machine.turn(p);
    if (id == 2) {
      p.closeContainer();
      if (p.startRiding(machine) && automaticOnBoard) machine.toggleAutomatic(p);
      return true;
    }
    if (id == 3) { machine.speedGear = (machine.speedGear + 1) % 3; return true; }
    if (id == 4) { automaticOnBoard = !automaticOnBoard; return true; }
    return false;
  }

  @Override public void clicked(int index, int button, ContainerInput input, Player p) {
    if (!stillValid(p)) return;
    if (index == SAMPLE) {
      if (tab() == 2 && input == ContainerInput.PICKUP && machine != null) {
        if (button == 1) machine.selectMaterial(ItemStack.EMPTY);
        else if (getCarried().getItem() instanceof BlockItem) machine.selectMaterial(getCarried());
        sample.setItem(0, machine.liningMaterial());
      }
      return;
    }
    if (index >= 0 && index < slots.size() && !slots.get(index).isActive()) return;
    super.clicked(index, button, input, p);
  }
  @Override public boolean canDragTo(Slot slot) { return slot.index != SAMPLE && slot.isActive() && super.canDragTo(slot); }
  @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
    return slot.index != SAMPLE && slot.isActive() && super.canTakeItemForPickAll(stack, slot);
  }

  @Override public ItemStack quickMoveStack(Player p, int index) {
    if (!stillValid(p) || index < 0 || index >= slots.size() || index == SAMPLE) return ItemStack.EMPTY;
    var slot = slots.get(index);
    if (!slot.isActive() || !slot.hasItem() || !slot.mayPickup(p)) return ItemStack.EMPTY;
    var stack = slot.getItem(); var before = stack.copy(); boolean moved = false;
    if (index < SIZE) moved = moveItemStackTo(stack, PLAYER, slots.size(), true);
    else if (tab() == 2 && isLamp(stack) && data.get(5) > 0)
      moved = moveItemStackTo(stack, LIGHTS, SIZE, false);
    else for (int i = 0; i < SIZE && !stack.isEmpty(); i++)
      if (slots.get(i).mayPlace(stack)) moved |= moveItemStackTo(stack, i, i + 1, false);
    if (!moved) return ItemStack.EMPTY;
    if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
    slot.onTake(p, stack);
    return before;
  }
}
