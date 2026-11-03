package teaverification;

import java.nio.file.*;
import java.util.*;
import com.google.gson.*;
import com.heishandashu.teacraft.block.TeaBushBlock;
import com.heishandashu.teacraft.item.TeaItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@Mod("tea_client_probe")
public class TeaClientProbe {
    int ticks, worldTicks, exitTicks;
    boolean started, setup, checkPending, finishing;
    volatile int stage;
    volatile String error;
    final BlockPos pos = new BlockPos(0, 101, 0);
    final List<Map<String, Object>> results = new ArrayList<>();
    final boolean restart = Boolean.getBoolean("tea.probe.restart");
    public TeaClientProbe() { NeoForge.EVENT_BUS.addListener(this::tick); }
    Path file(String name) { return Minecraft.getInstance().gameDirectory.toPath().resolve(name); }
    void write(String name, String value) throws Exception { Files.writeString(file(name), value); }
    void capture(String name) {
        var mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, message -> {});
    }
    void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        try {
            if (error != null) throw new IllegalStateException(error);
            if (!started && ++ticks > 100 && mc.gui.overlay() == null && mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen) {
                started = true;
                if (restart || Files.exists(file("saves/TeaInteraction/level.dat"))) mc.createWorldOpenFlows().openWorld("TeaInteraction", () -> {});
                else mc.createWorldOpenFlows().createFreshLevel("TeaInteraction",
                    new LevelSettings("TeaInteraction", GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT),
                    new WorldOptions(42L, false, false), WorldPresets::createNormalWorldDimensions, mc.gui.screen());
            }
            if (finishing) {
                if (mc.level == null && ++exitTicks > 60) mc.stop();
                return;
            }
            if (mc.player == null || mc.level == null) return;
            if (++worldTicks < 120) return;
            var server = mc.getSingleplayerServer();
            if (!setup) {
                setup = true;
                server.execute(() -> {
                    try {
                        var player = server.getPlayerList().getPlayers().getFirst();
                        var level = player.level();
                        if (restart) {
                            results.add(snapshot(player, "restart"));
                            var be = TeaBushBlock.bushEntityAt(level, pos);
                            check(level.getBlockState(pos).getValue(TeaBushBlock.AGE) == 0, "saved branch age");
                            check(count(player, TeaItems.TEA_BUSH_ITEM.get()) == 2, "saved two seedlings");
                            check(player.getMainHandItem().is(Items.SHEARS) && player.getMainHandItem().getDamageValue() == 1, "saved shears damage");
                            check(countLeaves(player) >= 1 && countLeaves(player) <= 3, "saved harvested leaves");
                            check(be != null && be.remainingTicks(level.getGameTime()) > 0, "saved growth countdown");
                            stage = 3;
                            return;
                        }
                        for (int x = -3; x <= 3; x++) for (int z = -2; z <= 5; z++) {
                            level.setBlock(new BlockPos(x, 100, z), Blocks.DIRT.defaultBlockState(), 3);
                            for (int y = 101; y <= 104; y++) level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                        }
                        level.setBlock(pos, TeaItems.TEA_BUSH.get().defaultBlockState().setValue(TeaBushBlock.AGE, 3), 3);
                        player.setGameMode(GameType.SURVIVAL);
                        player.getInventory().clearContent();
                        player.setShiftKeyDown(false);
                        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "tp @a 0.5 101 3.2 180 22.5");
                        stage = 1;
                    } catch (Throwable t) { error = t.toString(); }
                });
                return;
            }
            if (worldTicks == 160 && !restart) { capture("harvest-ready"); write("stage.txt", "harvest-ready"); }
            if (stage == 1 && !checkPending && worldTicks > 160) {
                checkPending = true;
                server.execute(() -> {
                    try {
                        var p = server.getPlayerList().getPlayers().getFirst();
                        if (p.level().getBlockState(pos).getValue(TeaBushBlock.AGE) == 2 && countLeaves(p) > 0) {
                            results.add(snapshot(p, "mouse_harvest"));
                            check(countLeaves(p) >= 1 && countLeaves(p) <= 3, "leaf yield");
                            check(count(p, TeaItems.TEA_BUSH_ITEM.get()) == 0, "harvest no seedlings");
                            // Keep the actual harvested stack before equipping the test shears.
                            p.getInventory().setItem(9, p.getMainHandItem().copy());
                            p.level().setBlock(pos, TeaItems.TEA_BUSH.get().defaultBlockState().setValue(TeaBushBlock.AGE, 3), 3);
                            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
                            stage = 2;
                        }
                    } catch (Throwable t) { error = t.toString(); }
                    finally { checkPending = false; }
                });
            }
            if (stage == 2 && !Files.exists(file("branch-ready.txt"))) {
                capture("branch-ready"); write("branch-ready.txt", "branch-ready"); write("stage.txt", "branch-ready");
            }
            if (stage == 2 && !checkPending) {
                checkPending = true;
                server.execute(() -> {
                    try {
                        var p = server.getPlayerList().getPlayers().getFirst();
                        if (p.level().getBlockState(pos).getValue(TeaBushBlock.AGE) == 0) {
                            results.add(snapshot(p, "mouse_branch"));
                            check(count(p, TeaItems.TEA_BUSH_ITEM.get()) == 2, "branch exactly two seedlings");
                            check(p.getMainHandItem().getDamageValue() == 1, "branch one durability");
                            stage = 3;
                        }
                    } catch (Throwable t) { error = t.toString(); }
                    finally { checkPending = false; }
                });
            }
            if (stage == 3) {
                capture(restart ? "restart" : "branch-result");
                write(restart ? "restart-result.json" : "client-result.json", new GsonBuilder().setPrettyPrinting().create().toJson(results));
                write("stage.txt", "done");
                finishing = true;
                mc.disconnectWithSavingScreen();
            }
        } catch (Throwable t) {
            t.printStackTrace();
            try { write("probe-error.txt", t.toString()); } catch (Exception ignored) {}
            finishing = true;
            mc.disconnectWithSavingScreen();
        }
    }
    void check(boolean value, String message) { if (!value) throw new IllegalStateException(message); }
    int count(net.minecraft.server.level.ServerPlayer player, Item item) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var s = player.getInventory().getItem(i); if (s.is(item)) count += s.getCount();
        }
        return count;
    }
    int countLeaves(net.minecraft.server.level.ServerPlayer p) {
        int n = 0; for (var origin : com.heishandashu.teacraft.core.TeaOrigin.values()) n += count(p, TeaItems.freshLeaf(origin)); return n;
    }
    Map<String, Object> snapshot(net.minecraft.server.level.ServerPlayer p, String name) {
        var row = new LinkedHashMap<String, Object>();
        row.put("case", name); row.put("age", p.level().getBlockState(pos).getValue(TeaBushBlock.AGE));
        row.put("leaves", countLeaves(p)); row.put("seedlings", count(p, TeaItems.TEA_BUSH_ITEM.get()));
        row.put("shears_damage", p.getMainHandItem().getDamageValue());
        var be = TeaBushBlock.bushEntityAt(p.level(), pos);
        row.put("countdown", be == null ? -1 : be.remainingTicks(p.level().getGameTime()));
        return row;
    }
}
