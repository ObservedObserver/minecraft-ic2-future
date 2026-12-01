package dev.ic2.fusion;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;

public final class Ring {
  public record Cell(int column, int height, int row, char symbol) {
    public Block block() {
      return switch (symbol) {
        case 'V' -> Fusion.CASING.get();
        case 'C' -> Fusion.COIL.get();
        case 'B' -> Fusion.BLANKET.get();
        case 'G' -> Blocks.GLASS;
        case '-' -> Blocks.AIR;
        default -> throw new IllegalArgumentException("Unknown ring cell " + symbol);
      };
    }
  }

  public static final List<Cell> CELLS = load();

  private static List<Cell> load() {
    var cells = new ArrayList<Cell>();
    try (var reader =
        new BufferedReader(
            new InputStreamReader(
                Objects.requireNonNull(
                    Ring.class.getResourceAsStream("/assets/ic2_fusion/ring.txt")),
                StandardCharsets.UTF_8))) {
      var rows = reader.lines().filter(line -> !line.isBlank()).toList();
      if (rows.size() != 45) throw new IllegalStateException("Expected five ring layers");
      for (int i = 0; i < rows.size(); i++) {
        String row = rows.get(i);
        if (row.length() != 9) throw new IllegalStateException("Expected nine columns");
        for (int x = 0; x < 9; x++)
          if (row.charAt(x) != '.') cells.add(new Cell(x, i / 9, i % 9, row.charAt(x)));
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return List.copyOf(cells);
  }

  public static BlockPos at(BlockPos desk, Direction front, int column, int height, int row) {
    return desk.relative(front, row - 9)
        .relative(front.getCounterClockWise(), column - 4)
        .above(height - 2);
  }

  static int recoveryMask(ServerLevel level, BlockPos desk, Direction front) {
    int mask = 0;
    for (Cell cell : BLANKETS) {
      mask <<= 1;
      if (level
          .getBlockState(at(desk, front, cell.column, cell.height, cell.row))
          .is(Fusion.RECOVERY.get())) mask++;
    }
    return mask;
  }

  private static final List<Cell> BLANKETS =
      CELLS.stream().filter(cell -> cell.symbol == 'B').toList();

  static Component problem(ServerLevel level, BlockPos desk, Direction front) {
    // Cover the full ring, panel and three tanks, including a neighbouring loaded but paused chunk.
    for (int col : new int[] {0, 8})
      for (int row : new int[] {0, 10}) {
        var p = at(desk, front, col, 2, row);
        if (!level.hasChunkAt(p)
            || !level.shouldTickBlocksAt(net.minecraft.world.level.ChunkPos.pack(p)))
          return PlantMachine.msg("unloaded", p.toShortString());
      }
    int recovery = 0;
    for (Cell cell : CELLS) {
      var pos = at(desk, front, cell.column, cell.height, cell.row);
      if (!level.hasChunkAt(pos)) return PlantMachine.msg("unloaded", pos.toShortString());
      var state = level.getBlockState(pos);
      if (cell.symbol == 'B' && state.is(Fusion.RECOVERY.get())) {
        if (++recovery > 2) return PlantMachine.msg("too_many", pos.toShortString());
        continue;
      }
      if (cell.symbol == '-' ? !state.isAir() : !state.is(cell.block()))
        return PlantMachine.msg("missing", pos.toShortString(), cell.block().getName());
    }
    return null;
  }
}
