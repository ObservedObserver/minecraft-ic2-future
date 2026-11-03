package kilnreview;

import com.google.gson.GsonBuilder;
import com.heishandashu.teacraft.block.ClayKilnBlockEntity;
import com.heishandashu.teacraft.item.TeaItems;
import com.heishandashu.teacraft.menu.ClayKilnMenu;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Isolated diagnostic fixture. Opens menus through client dispatch and production packets. */
@Mod("kiln_reload_probe")
public final class KilnReloadProbe {
    final BlockPos pos = new BlockPos(0, 101, 0);
    final List<Map<String, Object>> rows = new ArrayList<>();
    int ticks, wait, stage, exitTicks;
    boolean started, finishing;
    volatile String error;
    volatile boolean ready;
    Path file(String name) { return Minecraft.getInstance().gameDirectory.toPath().resolve(name); }
    public KilnReloadProbe() { NeoForge.EVENT_BUS.addListener(this::tick); }
    void click() {
        var mc = Minecraft.getInstance();
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
    }
    void capture(String name) {
        var mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, message -> {});
    }
    void record(String name) {
        var mc = Minecraft.getInstance();
        var row = new LinkedHashMap<String, Object>();
        row.put("stage", name);
        var client = mc.level.getBlockEntity(pos);
        row.put("clientPresent", client != null);
        row.put("clientTicks", client instanceof ClayKilnBlockEntity k ? k.remainingTicks() : null);
        row.put("clientFuel", client instanceof ClayKilnBlockEntity k ? k.getItem(0).getCount() : null);
        row.put("menuTicks", mc.player.containerMenu instanceof ClayKilnMenu m ? m.getSyncedRemainingTicks() : null);
        mc.getSingleplayerServer().execute(() -> {
            try {
                var level = mc.getSingleplayerServer().overworld();
                var kiln = (ClayKilnBlockEntity) level.getBlockEntity(pos);
                row.put("serverGameTime", level.getGameTime());
                row.put("serverTicks", kiln.remainingTicks());
                row.put("serverFuel", kiln.getItem(0).getCount());
                row.put("serverClock", kiln.remainingClock());
                row.put("serverLit", kiln.isLit());
                int blanks = 0, outputs = 0;
                for (int i = 0; i < 6; i++) {
                    blanks += kiln.blankAt(i).getCount();
                    outputs += kiln.getItem(7 + i).getCount();
                }
                row.put("blanks", blanks); row.put("outputs", outputs);
                synchronized (rows) {
                    rows.add(row);
                    Files.writeString(file("client-result.json"), new GsonBuilder().setPrettyPrinting().create().toJson(rows));
                }
            } catch (Throwable t) { error = t.toString(); }
        });
    }
    void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        try {
            if (error != null) throw new IllegalStateException(error);
            if (!started && ++ticks > 100 && mc.gui.overlay() == null && mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen) {
                started = true;
                mc.createWorldOpenFlows().createFreshLevel("KilnReview",
                    new LevelSettings("KilnReview", GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT),
                    new WorldOptions(42L, false, false), WorldPresets::createNormalWorldDimensions, mc.gui.screen());
            }
            if (finishing) { if (mc.level == null && ++exitTicks > 60) mc.stop(); return; }
            if (mc.player == null || mc.level == null) return;
            if (++wait < 100) return;
            var server = mc.getSingleplayerServer();
            switch (stage) {
                case 0 -> {
                    stage = 1; wait = 0;
                    server.execute(() -> {
                        try {
                            var level = server.overworld();
                            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 4; z++) {
                                level.setBlock(new BlockPos(x, 100, z), Blocks.STONE.defaultBlockState(), 3);
                                for (int y = 101; y <= 104; y++) level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                            }
                            level.setBlock(pos, TeaItems.CLAY_KILN.get().defaultBlockState(), 3);
                            var kiln = (ClayKilnBlockEntity) level.getBlockEntity(pos);
                            // Fuel first, then make six blanks through the production potter-wheel path.
                            kiln.setItem(0, new ItemStack(Items.COAL, 64));
                            var wheelPos = pos.east();
                            level.setBlock(wheelPos, TeaItems.POTTER_WHEEL.get().defaultBlockState(), 3);
                            var wheel = (com.heishandashu.teacraft.block.PotterWheelBlockEntity) level.getBlockEntity(wheelPos);
                            wheel.setItem(0, new ItemStack(Items.CLAY_BALL, 6));
                            for (int i = 0; i < 6; i++) {
                                if (wheel.make(com.heishandashu.teacraft.core.CeramicPatterns.byId("tea_cup")) != 0)
                                    throw new IllegalStateException("potter wheel rejected blank");
                            }
                            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "tp @a 0.5 101 3.2 180 22.5");
                            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "forceload add 0 0");
                            ready = true;
                        } catch (Throwable t) { error = t.toString(); }
                    });
                }
                case 1 -> { if (ready) { click(); stage = 2; wait = 0; } }
                case 2 -> { record("first_open"); capture("first-open"); mc.player.closeContainer(); stage = 3; wait = 0; }
                case 3 -> { click(); stage = 4; wait = 0; }
                case 4 -> {
                    record("reopened"); capture("reopened"); mc.player.closeContainer();
                    server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "tp @a 512 101 512"));
                    stage = 5; wait = 0;
                }
                case 5 -> {
                    record("distant_forced_chunk");
                    server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "tp @a 0.5 101 3.2 180 22.5"));
                    stage = 6; wait = 0;
                }
                case 6 -> { click(); stage = 7; wait = 0; }
                case 7 -> {
                    record("returned_and_opened"); capture("returned"); mc.player.closeContainer();
                    server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "tick sprint 2400"));
                    stage = 8; wait = 0;
                }
                case 8 -> {
                    record("after_2400_server_ticks"); click(); stage = 9; wait = 0;
                }
                case 9 -> { record("still_not_burning_on_server"); capture("still-not-burning"); stage = 10; wait = 0; }
                case 10 -> { finishing = true; mc.disconnectWithSavingScreen(); }
                default -> {}
            }
        } catch (Throwable t) {
            t.printStackTrace();
            try { Files.writeString(file("probe-error.txt"), t.toString()); } catch (Exception ignored) {}
            finishing = true; mc.disconnectWithSavingScreen();
        }
    }
}
