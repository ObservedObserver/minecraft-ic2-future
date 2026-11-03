package ic2.core.block.wireless;

import ic2.core.IC2;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** A complete, bounded snapshot of nearby edges, independent of client chunk tracking. */
public record WirelessBeamPayload(Identifier dimension, List<Beam> beams)
    implements CustomPacketPayload {
  public static final int MAX_BEAMS = 1024;
  public static final double VIEW_DISTANCE = 128;
  public static final Type<WirelessBeamPayload> TYPE =
      new Type<>(IC2.getIdentifier("wireless_beams"));
  public static final StreamCodec<FriendlyByteBuf, WirelessBeamPayload> CODEC =
      StreamCodec.of(
          (buf, value) -> {
            buf.writeIdentifier(value.dimension);
            buf.writeVarInt(value.beams.size());
            for (var b : value.beams) {
              buf.writeBlockPos(b.source);
              buf.writeBlockPos(b.target);
              buf.writeByte(b.tier);
              buf.writeByte(b.age);
            }
          },
          buf -> {
            var dimension = buf.readIdentifier();
            int count = buf.readVarInt();
            if (count < 0 || count > MAX_BEAMS)
              throw new IllegalArgumentException("Too many wireless beams");
            var beams = new ArrayList<Beam>(count);
            for (int i = 0; i < count; i++) {
              var source = buf.readBlockPos();
              var target = buf.readBlockPos();
              int tier = buf.readUnsignedByte(), age = buf.readUnsignedByte();
              if (tier < 1
                  || tier > 4
                  || age > WirelessActivity.HOLD_TICKS + WirelessActivity.FADE_TICKS)
                throw new IllegalArgumentException("Invalid wireless beam state");
              beams.add(new Beam(source, target, tier, age));
            }
            return new WirelessBeamPayload(dimension, List.copyOf(beams));
          });

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }

  public record Beam(BlockPos source, BlockPos target, int tier, int age) {
    public Vec3 start() {
      return Vec3.atLowerCornerOf(source).add(.5, .99, .5);
    }

    public Vec3 end() {
      return Vec3.atLowerCornerOf(target).add(.5, .99, .5);
    }

    public double distanceSquared(Vec3 point) {
      var a = start();
      var d = end().subtract(a);
      double t = Math.clamp(point.subtract(a).dot(d) / Math.max(d.lengthSqr(), 1e-9), 0, 1);
      return point.distanceToSqr(a.add(d.scale(t)));
    }

    public Beam topology() {
      return new Beam(source, target, tier, 0);
    }
  }
}
