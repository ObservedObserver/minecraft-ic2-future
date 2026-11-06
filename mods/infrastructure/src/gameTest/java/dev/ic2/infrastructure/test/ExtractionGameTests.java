package dev.ic2.infrastructure.test;

import dev.ic2.infrastructure.Infrastructure;
import dev.ic2.infrastructure.boring.BoringParts;
import ic2.compat.GameTest;
import ic2.core.ref.Ic2Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class ExtractionGameTests {
  @GameTest(template = "gametest/boring16x10x16")
  public static void addonOwnsRegistrationsAndIc2KeepsItsTools(GameTestHelper h) {
    for (var item : Infrastructure.ITEMS.getEntries()) {
      var id = BuiltInRegistries.ITEM.getKey(item.get());
      h.assertTrue(id.getNamespace().equals(Infrastructure.ID), "addon owns item " + id);
      h.assertTrue(!BuiltInRegistries.ITEM.containsKey(Identifier.fromNamespaceAndPath("ic2", id.getPath())), "no legacy duplicate " + id);
    }
    h.assertTrue(!BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse("ic2:boring_machine")), "old vehicle is intentionally absent");
    h.assertTrue(!BuiltInRegistries.MENU.containsKey(Identifier.parse("ic2:boring_machine")), "old menu is absent");
    h.assertTrue(BuiltInRegistries.ITEM.getKey(Ic2Items.ENERGY_CRYSTAL).equals(Identifier.parse("ic2:energy_crystal")), "IC2 crystal identity retained");
    h.assertTrue(BoringParts.accepts(BoringParts.BATTERY, new ItemStack(Ic2Items.ENERGY_CRYSTAL)), "existing IC2 crystals work in addon");
    h.assertTrue(BoringParts.accepts(BoringParts.DRILL, new ItemStack(Ic2Items.IRIDIUM_DRILL)), "existing IC2 drill works in addon");
    h.succeed();
  }
}
