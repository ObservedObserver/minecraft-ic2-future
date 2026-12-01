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
  record Case(String name, boolean up, int packet, int count, int wires, int received, boolean exploded) {}
  static final List<Case> CASES = List.of(
      new Case("up_32", true, 32, 1, 0, 32, false),
      new Case("down_32", false, 32, 1, 0, 32, false),
      new Case("up_2048", true, 2048, 1, 0, 2048, false),
      new Case("up_four_2048", true, 2048, 4, 0, 8192, false),
      new Case("up_2049", true, 2049, 1, 0, 2049, true),
      new Case("down_8192", false, 8192, 1, 0, 8192, false),
      new Case("down_8193", false, 8193, 1, 0, 8193, true),
      new Case("down_wired_8192", false, 8192, 1, 2, 8191, false),
      new Case("down_wired_8193", false, 8193, 1, 2, 8192, false),
      new Case("down_wired_8194", false, 8194, 1, 4, 8192, false),
      new Case("down_wired_over", false, 8195, 1, 4, 8193, true),
      new Case("up_wired_over", true, 2052, 1, 4, 2049, true),
      new Case("up_wired_2048", true, 2048, 1, 2, 2047, false),
      new Case("up_wired_2049", true, 2049, 1, 2, 2048, false),
      new Case("up_wired_2050", true, 2050, 1, 4, 2047, false));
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
      var data = new TestData<>(env, Identifier.parse("ic2:gametest/empty3x9x3"), 80, 2, true);
      e.registerTest(id(c.name), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(c.name)), data));
    }
  }

  static void run(GameTestHelper h, Case c) {
    BlockPos pos = new BlockPos(1, 1, 1);
    h.setBlock(pos, Ic2Blocks.EV_TRANSFORMER.defaultBlockState().setValue(
        Ic2TileEntityBlock.anyFacingProperty, c.up ? Direction.DOWN : Direction.UP));
    for (int i = 1; i <= c.wires; i++) h.setBlock(pos.above(i), c.up ? Ic2Blocks.IRON_CABLE : Ic2Blocks.DETECTOR_CABLE);
    TileEntityTransformer transformer = (TileEntityTransformer) h.getLevel().getBlockEntity(h.absolutePos(pos));
    Source source = new Source(h.getLevel(), h.absolutePos(pos.above(1 + c.wires)), c);
    Energy energy = transformer.getComponent(Energy.class);
    h.runAtTickTime(5, () -> {
      transformer.onNetworkEvent(null, c.up ? 2 : 1);
      EnergyNet.instance.addLocatableTile(source);
    });
    h.runAtTickTime(15, () -> source.offer = c.packet * c.count);
    h.runAtTickTime(25, () -> {
      EnergyNet.instance.removeTile(source);
      boolean gone = !h.getLevel().getBlockState(h.absolutePos(pos)).is(Ic2Blocks.EV_TRANSFORMER);
      String result = c.name + " received=" + energy.getEnergy() + " exploded=" + gone
          + " menuIn=" + transformer.getInputFlow() + " menuOut=" + transformer.getOutputFlow()
          + " sinkTier=" + energy.getSinkTier() + " sourceTier=" + energy.getSourceTier();
      System.out.println("EV_RESULT " + result);
      h.assertTrue(transformer.getInputFlow() == (c.up ? 2048 : 8192)
          && transformer.getOutputFlow() == (c.up ? 8192 : 2048), result);
      h.assertTrue(gone == c.exploded && energy.getEnergy() == c.received && source.offer == 0, result);
      h.succeed();
    });
  }

  static final class Source implements IMultiEnergySource, ILocatable {
    final ServerLevel level;
    final BlockPos pos;
    final Case c;
    double offer;
    Source(ServerLevel level, BlockPos pos, Case c) { this.level = level; this.pos = pos; this.c = c; }
    public Level getWorldObj() { return level; }
    public BlockPos getPosition() { return pos; }
    public int getSourceTier() { return Math.max(1, EnergyNet.instance.getTierFromPower(c.packet)); }
    public boolean emitsEnergyTo(IEnergyAcceptor sink, Direction side) { return side == Direction.DOWN; }
    public double getOfferedEnergy() { return offer; }
    public void drawEnergy(double amount) { offer -= amount; }
    public boolean sendMultipleEnergyPackets() { return c.count > 1; }
    public int getMultipleEnergyPacketAmount() { return c.count; }
  }
}
