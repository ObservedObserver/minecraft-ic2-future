package audit;

import ic2.api.energy.EnergyNet;
import ic2.api.energy.tile.IEnergyAcceptor;
import ic2.api.energy.tile.IMultiEnergySource;
import ic2.api.info.ILocatable;
import ic2.core.block.comp.Energy;
import ic2.core.block.tileentity.Ic2TileEntityBlock;
import ic2.core.block.wiring.tileentity.TileEntityTransformer;
import ic2.core.ref.Ic2Blocks;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod("ev_audit")
public final class TransformerAudit {
  record Case(String name, int variant) {}
  static final List<Case> CASES = java.util.stream.IntStream.range(0, 16)
      .mapToObj(i -> new Case("branch_" + i,i)).toList();
  static Identifier id(String name) { return Identifier.fromNamespaceAndPath("ev_audit", name); }

  public TransformerAudit(IEventBus bus) {
    bus.addListener(TransformerAudit::functions);
    bus.addListener(TransformerAudit::tests);
  }
  static void functions(RegisterEvent e) {
    if (e.getRegistryKey() == Registries.TEST_FUNCTION) {
      for (Case c : CASES) {
        Consumer<GameTestHelper> fn = h -> run(h, c);
        e.register(Registries.TEST_FUNCTION, id(c.name), () -> fn);
      }
    }
  }
  static void tests(RegisterGameTestsEvent e) {
    for (Case c : CASES) {
      var env = e.registerEnvironment(id(c.name), new TestEnvironmentDefinition.AllOf(List.of()));
      var data = new TestData<>(env, Identifier.parse("ic2:gametest/empty3x9x3"), 200, 2, true);
      e.registerTest(id(c.name), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(c.name)), data));
    }
  }

  static void run(GameTestHelper h, Case c) {
    var j = new BlockPos(1, 2, 1);
    var active = j.above();
    var spare = j.west().above();
    var ev = j.below();
    if (c.variant % 2 == 0 && c.variant > 0) h.setBlock(spare, Ic2Blocks.MFSU);
    h.setBlock(j.west(), Ic2Blocks.IRON_CABLE);
    h.setBlock(j, Ic2Blocks.GLASS_FIBRE_CABLE);
    h.setBlock(active, Ic2Blocks.MFSU);
    h.setBlock(ev, Ic2Blocks.EV_TRANSFORMER.defaultBlockState().setValue(
        Ic2TileEntityBlock.anyFacingProperty, Direction.DOWN));
    if (c.variant % 2 != 0) h.setBlock(spare, Ic2Blocks.MFSU);
    var level = h.getLevel();
    var source = (ic2.core.block.wiring.tileentity.TileEntityElectricMFSU)level.getBlockEntity(h.absolutePos(active));
    var sink = (TileEntityTransformer)level.getBlockEntity(h.absolutePos(ev));
    var buffer = sink.getComponent(Energy.class);
    h.runAtTickTime(5, () -> sink.onNetworkEvent(null, 2));
    if (c.variant >= 8 && c.variant < 12) h.runAtTickTime(12, () -> {
      var chunk = level.getChunkAt(h.absolutePos(j));
      ic2.core.block.ChunkLoadAwareBlockHandler.onChunkUnload(chunk);
      ic2.core.block.ChunkLoadAwareBlockHandler.onChunkLoad(chunk);
    });
    if (c.variant >= 12) {
      h.runAtTickTime(16, () -> sink.onNetworkEvent(null, 1));
      h.runAtTickTime(19, () -> { source.energy.addEnergy(2048); sink.onNetworkEvent(null, 2); });
    } else h.runAtTickTime(20, () -> source.energy.addEnergy(2048));
    h.runAtTickTime(40, () -> {
      boolean present = level.getBlockState(h.absolutePos(ev)).is(Ic2Blocks.EV_TRANSFORMER);
      System.out.println("EV_RESULT " + c.name + " sourceLeft=" + source.energy.getEnergy()
          + " received=" + buffer.getEnergy() + " alive=" + present + " inputCap=" + sink.getInputFlow());
      h.assertTrue(present && buffer.getEnergy()==2048 && source.energy.getEnergy()==0,
          "single 2048 EU packet must arrive as 2048 and transformer must survive");
      h.succeed();
    });
  }
}
