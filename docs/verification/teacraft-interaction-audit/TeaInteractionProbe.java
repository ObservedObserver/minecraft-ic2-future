package teaaudit;

import java.nio.file.*;
import java.util.*;
import com.google.gson.*;
import com.heishandashu.teacraft.block.TeaBushBlock;
import com.heishandashu.teacraft.item.TeaItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

@Mod("tea_interaction_probe")
public class TeaInteractionProbe {
    public TeaInteractionProbe() { NeoForge.EVENT_BUS.addListener(this::started); }

    void started(ServerStartedEvent event) {
        var server = event.getServer();
        var rows = new ArrayList<Map<String,Object>>();
        try {
            var level = server.overworld();
            var player = FakePlayerFactory.getMinecraft(level);
            player.setGameMode(GameType.SURVIVAL);
            var pos = new BlockPos(0, 100, 0);
            level.getChunkAt(pos);
            level.setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), 3);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            for (String mode : List.of("ripe_empty_dispatch", "ripe_stick_dispatch", "ripe_shears_dispatch", "tree_shears_dispatch", "ripe_empty_direct_control")) {
                player.getInventory().clearContent();
                player.setShiftKeyDown(false);
                int age = mode.startsWith("tree_") ? 2 : 3;
                level.setBlock(pos, TeaItems.TEA_BUSH.get().defaultBlockState().setValue(TeaBushBlock.AGE, age), 3);
                ItemStack held = mode.contains("shears") ? new ItemStack(Items.SHEARS) : mode.contains("stick") ? new ItemStack(Items.STICK) : ItemStack.EMPTY;
                player.setItemInHand(InteractionHand.MAIN_HAND, held);
                InteractionResult result = mode.contains("direct_control")
                    ? level.getBlockState(pos).useWithoutItem(level, player, hit)
                    : player.gameMode.useItemOn(player, level, held, InteractionHand.MAIN_HAND, hit);
                var row = new LinkedHashMap<String,Object>();
                row.put("case", mode);
                row.put("age_before", age);
                row.put("age_after", level.getBlockState(pos).getValue(TeaBushBlock.AGE));
                row.put("result", result.toString());
                row.put("shears_damage", held.getDamageValue());
                var inventory = new ArrayList<String>();
                for (int i=0; i<player.getInventory().getContainerSize(); i++) {
                    var stack = player.getInventory().getItem(i);
                    if (!stack.isEmpty()) inventory.add(stack.toString());
                }
                row.put("inventory", inventory);
                rows.add(row);
            }
            Files.writeString(Path.of("result.json"), new GsonBuilder().setPrettyPrinting().create().toJson(rows));
        } catch (Throwable t) {
            t.printStackTrace();
            try { Files.writeString(Path.of("error.txt"), t.toString()); } catch (Exception ignored) {}
        } finally { server.halt(false); }
    }
}
