package cropverification;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Disposable client-only verifier. Never included in the IC2 delivery JAR. */
@Mod("crop_client_probe")
public class CropClientProbe {
  private String active = "";
  private String completed = "";
  private int ticks;

  public CropClientProbe() {
    NeoForge.EVENT_BUS.addListener(this::tick);
  }

  private void tick(ClientTickEvent.Post event) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null || mc.level == null || mc.gameMode == null) return;
    Path dir = mc.gameDirectory.toPath().resolve("probe");
    try {
      Files.createDirectories(dir);
      Files.writeString(dir.resolve("ready"), mc.player.getName().getString());
      Path request = dir.resolve("request.json");
      if (!Files.exists(request)) return;
      JsonObject action = JsonParser.parseString(Files.readString(request)).getAsJsonObject();
      String id = action.get("id").getAsString();
      if (id.equals(completed)) return;
      if (!id.equals(active)) {
        active = id;
        ticks = 0;
      }
      ticks++;
      if (action.has("screenshot")) {
        if (ticks == 10) {
          completed = id;
          Screenshot.grab(mc.gameDirectory, "crops-local18.png", mc.gameRenderer.mainRenderTarget(),
              1, message -> {
                try {
                  Files.writeString(dir.resolve(id + ".json"), "{\"ok\":true,\"screenshot\":true}");
                } catch (Exception e) {
                  throw new RuntimeException(e);
                }
              });
        }
        return;
      }
      BlockPos pos = new BlockPos(action.get("x").getAsInt(), action.get("y").getAsInt(),
          action.get("z").getAsInt());
      String block = BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(pos).getBlock()).toString();
      int age = -1;
      for (var value : mc.level.getBlockState(pos).getValues().toList()) {
        if (value.property().getName().equals("age")) age = Integer.parseInt(value.value().toString());
      }
      int count = mc.player.getMainHandItem().getCount();
      if (block.equals(action.get("expectedBlock").getAsString())
          && (!action.has("expectedAge") || age == action.get("expectedAge").getAsInt())
          && count == action.get("expectedCount").getAsInt()) {
        JsonObject result = new JsonObject();
        result.addProperty("ok", true);
        result.addProperty("block", block);
        result.addProperty("count", count);
        result.addProperty("age", age);
        result.addProperty("ticks", ticks);
        Files.writeString(dir.resolve(id + ".json"), result.toString());
        completed = id;
      } else if (ticks == 10) {
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
      } else if (ticks > 200) {
        JsonObject result = new JsonObject();
        result.addProperty("ok", false);
        result.addProperty("block", block);
        result.addProperty("count", count);
        Files.writeString(dir.resolve(id + ".json"), result.toString());
        completed = id;
      }
    } catch (Exception error) {
      throw new RuntimeException("Crop client verification failed", error);
    }
  }
}
