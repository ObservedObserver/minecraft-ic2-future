package ic2.core.block.wireless;

import ic2.core.IC2;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Dimension-local topology only. Never requests chunks or stores energy. */
public final class WirelessConnections extends SavedData {
  private static final SavedDataType<WirelessConnections> TYPE =
      new SavedDataType<>(
          IC2.getIdentifier("wireless_connections"),
          WirelessConnections::new,
          CompoundTag.CODEC.xmap(WirelessConnections::new, WirelessConnections::save));
  private final Map<String, Entry> entries = new HashMap<>();
  // Preserve revocations even when the other endpoint has not yet migrated from local19.
  private final Set<String> revoked = new HashSet<>();

  public static WirelessConnections get(ServerLevel level) {
    return level.getDataStorage().computeIfAbsent(TYPE);
  }

  public WirelessConnections() {}

  private WirelessConnections(CompoundTag tag) {
    var list = ic2.compat.NbtCompat.getList(tag, "nodes", 10);
    for (int i = 0; i < list.size(); i++) {
      var n = list.getCompoundOrEmpty(i);
      entries.put(
          n.getStringOr("id", ""),
          new Entry(
              BlockPos.of(n.getLongOr("pos", 0)),
              Link.read(n, "up"),
              Link.read(n, "down"),
              n.getBooleanOr("retired", false)));
    }
    var tokens = ic2.compat.NbtCompat.getList(tag, "revoked", 8);
    for (int i = 0; i < tokens.size(); i++) revoked.add(tokens.getString(i).orElse(""));
  }

  private CompoundTag save() {
    var tag = new CompoundTag();
    var list = new ListTag();
    entries.forEach(
        (id, e) -> {
          var n = new CompoundTag();
          n.putString("id", id);
          n.putLong("pos", e.pos.asLong());
          n.putBoolean("retired", e.retired);
          Link.write(n, "up", e.up);
          Link.write(n, "down", e.down);
          list.add(n);
        });
    tag.put("nodes", list);
    var tokens = new ListTag();
    revoked.forEach(t -> tokens.add(net.minecraft.nbt.StringTag.valueOf(t)));
    tag.put("revoked", tokens);
    return tag;
  }

  void register(TileEntityWirelessPower node) {
    if (!entries.containsKey(node.identity())) {
      entries.put(
          node.identity(),
          new Entry(node.getBlockPos(), valid(node.upstream), valid(node.downstream), false));
      setDirty();
    }
    var e = entries.get(node.identity());
    // The index is authoritative after migration; stale chunk NBT cannot revive a removed edge.
    node.updateConnections(
        e.retired || !e.pos.equals(node.getBlockPos()) ? null : valid(e.up),
        e.retired || !e.pos.equals(node.getBlockPos()) ? null : valid(e.down));
  }

  private Link valid(Link link) {
    return link == null || revoked.contains(link.token) ? null : link;
  }

  boolean connect(TileEntityWirelessPower source, TileEntityWirelessPower target) {
    register(source);
    register(target);
    var a = entries.get(source.identity());
    var b = entries.get(target.identity());
    if (a.retired || b.retired) return false;
    if (a.down != null || b.up != null)
      return matches(
          source, target); // Existing edge is idempotent; occupied ports are never stolen.
    var seen = new HashSet<String>();
    String cursor = source.identity();
    while (cursor != null) {
      if (cursor.equals(target.identity()) || !seen.add(cursor)) return false;
      var ancestor = entries.get(cursor);
      if (ancestor == null || ancestor.retired) return false;
      var up = valid(ancestor.up);
      cursor = up == null ? null : up.identity;
    }
    String token = UUID.randomUUID().toString();
    a.down = new Link(target.getBlockPos(), target.identity(), token);
    b.up = new Link(source.getBlockPos(), source.identity(), token);
    setDirty();
    register(source);
    register(target);
    return true;
  }

  boolean matches(TileEntityWirelessPower source, TileEntityWirelessPower target) {
    var a = entries.get(source.identity());
    var b = entries.get(target.identity());
    return a != null
        && b != null
        && !a.retired
        && !b.retired
        && a.pos.equals(source.getBlockPos())
        && b.pos.equals(target.getBlockPos())
        && Objects.equals(a.down, source.downstream)
        && Objects.equals(b.up, target.upstream)
        && a.down != null
        && b.up != null
        && !revoked.contains(a.down.token)
        && a.down.identity.equals(target.identity())
        && b.up.identity.equals(source.identity())
        && a.down.pos.equals(b.pos)
        && b.up.pos.equals(a.pos)
        && a.down.token.equals(b.up.token);
  }

  void unlink(TileEntityWirelessPower node, boolean upstream) {
    register(node);
    var e = entries.get(node.identity());
    var link = upstream ? e.up : e.down;
    if (link == null) return;
    revoked.add(link.token);
    var other = entries.get(link.identity);
    if (other != null) {
      if (other.up != null && other.up.token.equals(link.token)) other.up = null;
      if (other.down != null && other.down.token.equals(link.token)) other.down = null;
    }
    if (upstream) e.up = null;
    else e.down = null;
    setDirty();
    register(node);
  }

  void retire(TileEntityWirelessPower node) {
    unlink(node, true);
    unlink(node, false);
    entries.get(node.identity()).retired = true;
    setDirty();
  }

  private static final class Entry {
    final BlockPos pos;
    Link up, down;
    boolean retired;

    Entry(BlockPos pos, Link up, Link down, boolean retired) {
      this.pos = pos;
      this.up = up;
      this.down = down;
      this.retired = retired;
    }
  }

  record Link(BlockPos pos, String identity, String token) {
    static Link read(CompoundTag tag, String key) {
      if (!tag.contains(key)) return null;
      var n = tag.getCompoundOrEmpty(key);
      String id = n.getStringOr("id", ""), token = n.getStringOr("token", "");
      return id.isEmpty() || token.isEmpty()
          ? null
          : new Link(BlockPos.of(n.getLongOr("pos", 0)), id, token);
    }

    static void write(CompoundTag tag, String key, Link link) {
      if (link == null) {
        tag.remove(key);
        return;
      }
      var n = new CompoundTag();
      n.putLong("pos", link.pos.asLong());
      n.putString("id", link.identity);
      n.putString("token", link.token);
      tag.put(key, n);
    }
  }
}
