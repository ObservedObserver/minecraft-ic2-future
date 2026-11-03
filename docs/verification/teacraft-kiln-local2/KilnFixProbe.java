package kilnfix;

import com.google.gson.GsonBuilder;
import com.heishandashu.teacraft.block.ClayKilnBlockEntity;
import com.heishandashu.teacraft.block.PotterWheelBlockEntity;
import com.heishandashu.teacraft.core.CeramicPatterns;
import com.heishandashu.teacraft.item.TeaItems;
import com.heishandashu.teacraft.menu.ClayKilnMenu;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Isolated fixture and recorder. Ignition is performed through native keyboard input on the UI. */
@Mod("kiln_fix_probe")
public final class KilnFixProbe {
    final BlockPos pos = new BlockPos(0, 101, 0);
    final List<Map<String, Object>> rows = new ArrayList<>();
    final String mode = System.getProperty("kiln.mode", "first");
    int ticks, wait, stage, exitTicks;
    boolean started, finishing;
    volatile boolean ready, burning, completed;
    volatile String error;
    public KilnFixProbe() { NeoForge.EVENT_BUS.addListener(this::tick); }
    Path file(String name) { return Minecraft.getInstance().gameDirectory.toPath().resolve(name); }
    void check(boolean b, String s) { if (!b) throw new IllegalStateException(s); }
    void mark(String s) throws Exception { Files.writeString(file("stage.txt"), s); }
    void clickKiln() {
        var mc = Minecraft.getInstance();
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
    }
    Button startButton() {
        var mc = Minecraft.getInstance();
        check(mc.gui.screen() != null, "kiln screen exists");
        return mc.gui.screen().children().stream().filter(x -> x instanceof Button)
                .map(x -> (Button) x).filter(x -> x.getMessage().getString().equals("开始烧制")
                        || x.getMessage().getString().equals("Start batch")).findFirst()
                .orElseThrow(() -> new IllegalStateException("visible ignition button is missing"));
    }
    void capture(String name) {
        var mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, c -> {});
    }
    void record(String name) {
        var mc = Minecraft.getInstance();
        var row = new LinkedHashMap<String, Object>();
        row.put("stage", name);
        var client = mc.level.getBlockEntity(pos);
        row.put("clientPresent", client != null);
        if (client instanceof ClayKilnBlockEntity k) {
            row.put("clientTicks", k.remainingTicks()); row.put("clientFuel", k.getItem(0).getCount());
        }
        if (mc.player.containerMenu instanceof ClayKilnMenu m) row.put("menuTicks", m.getSyncedRemainingTicks());
        mc.getSingleplayerServer().execute(() -> {
            try {
                var server = mc.getSingleplayerServer(); var level = server.overworld();
                var kiln = (ClayKilnBlockEntity) level.getBlockEntity(pos);
                row.put("serverTime", level.getGameTime()); row.put("serverTicks", kiln.remainingTicks());
                row.put("fuel", kiln.getItem(0).getCount()); row.put("lit", kiln.isLit());
                var blanks = new ArrayList<String>(); var outputs = new ArrayList<String>();
                for (int i = 0; i < 6; i++) { blanks.add(kiln.blankAt(i).toString()); outputs.add(kiln.getItem(7 + i).toString()); }
                row.put("blanks", blanks); row.put("outputs", outputs);
                synchronized (rows) {
                    rows.add(row);
                    Files.writeString(file(mode + "-result.json"), new GsonBuilder().setPrettyPrinting().create().toJson(rows));
                }
            } catch (Throwable t) { error = t.toString(); }
        });
    }
    void sixBlanks(PotterWheelBlockEntity wheel) {
        wheel.setItem(0, new ItemStack(Items.CLAY_BALL, 14));
        for (int i = 0; i < 6; i++) {
            var p = CeramicPatterns.byId(switch (i % 3) { case 0 -> "tea_cup"; case 1 -> "gaiwan"; default -> "kettle"; });
            check(wheel.make(p) == 0, "all six mixed blanks accepted before ignition");
        }
        check(wheel.clayCount() == 0, "exact clay consumed for two cups, two gaiwan and two kettles");
    }
    void assertOutputs(ClayKilnBlockEntity kiln) {
        check(!kiln.isLit() && kiln.remainingTicks() == 0 && !kiln.hasBlanks(), "batch completed");
        for (int i = 0; i < 6; i++) {
            var item = switch (i % 3) { case 0 -> TeaItems.TEA_CUP.get(); case 1 -> TeaItems.GAIWAN.get(); default -> TeaItems.TEA_KETTLE_ITEM.get(); };
            check(kiln.getItem(7 + i).is(item) && kiln.getItem(7 + i).getCount() == 1, "exact output at " + i);
        }
    }
    void server(Runnable r) { Minecraft.getInstance().getSingleplayerServer().execute(() -> { try { r.run(); } catch (Throwable t) { error = t.toString(); } }); }
    ClayKilnBlockEntity serverKiln() { return (ClayKilnBlockEntity) Minecraft.getInstance().getSingleplayerServer().overworld().getBlockEntity(pos); }
    void poll() { server(() -> { var k = serverKiln(); burning = k.isLit() && k.remainingTicks() > 0; completed = !k.hasBlanks(); }); }
    void stop() throws Exception { mark("done-" + mode); finishing = true; Minecraft.getInstance().disconnectWithSavingScreen(); }
    void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        try {
            if (error != null) throw new IllegalStateException(error);
            if (!started && ++ticks > 100 && mc.gui.overlay() == null && mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen) {
                started = true;
                if (!mode.equals("first")) mc.createWorldOpenFlows().openWorld("KilnFix", () -> {});
                else mc.createWorldOpenFlows().createFreshLevel("KilnFix", new LevelSettings("KilnFix", GameType.CREATIVE,
                        LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT),
                        new WorldOptions(42L, false, false), WorldPresets::createNormalWorldDimensions, mc.gui.screen());
            }
            if (finishing) { if (mc.level == null && ++exitTicks > 60) mc.stop(); return; }
            if (mc.player == null || mc.level == null) return;
            if (++wait < 100) return;
            var s = mc.getSingleplayerServer();
            if (stage == 0) {
                stage = 1; wait = 0;
                server(() -> {
                    var level = s.overworld(); var p = s.getPlayerList().getPlayers().getFirst();
                    if (mode.equals("first")) {
                        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 4; z++) {
                            level.setBlock(new BlockPos(x, 100, z), Blocks.STONE.defaultBlockState(), 3);
                            for (int y = 101; y <= 104; y++) level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                        }
                        level.setBlock(pos, TeaItems.CLAY_KILN.get().defaultBlockState(), 3);
                        level.setBlock(pos.east(), TeaItems.POTTER_WHEEL.get().defaultBlockState(), 3);
                        var k = serverKiln(); k.setItem(0, new ItemStack(Items.COAL, 64));
                        sixBlanks((PotterWheelBlockEntity) level.getBlockEntity(pos.east()));
                        check(k.remainingTicks() == 0 && k.getItem(0).getCount() == 64, "pre-fueled batch remains editable");
                        s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "forceload add 0 0");
                    } else if (mode.equals("resume")) {
                        var k = serverKiln(); check(k.isLit() && k.remainingTicks() > 0 && k.remainingTicks() < 24000,
                                "mid-burn timer survives real JVM restart");
                        check(k.getItem(0).getCount() == 56, "restart does not charge fuel again");
                        check(k.hasBlanks(), "six saved blanks survive");
                    } else {
                        var k = serverKiln(); assertOutputs(k);
                        check(k.getItem(0).getCount() == 48, "two batches cost sixteen coal after final restart");
                        for (int i = 0; i < 6; i++) check(p.getInventory().getItem(i).getCount() == 1, "first batch inventory retained");
                    }
                    s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "tp @a 0.5 101 3.2 180 22.5");
                    ready = true;
                });
                return;
            }
            if (stage == 1 && ready) { clickKiln(); stage = 2; wait = 0; return; }
            if (stage == 2) {
                if (mode.equals("first")) {
                    check(mc.player.containerMenu instanceof ClayKilnMenu m && m.getSyncedRemainingTicks() == 0, "inventory synchronization does not ignite");
                    check(((ClayKilnBlockEntity) mc.level.getBlockEntity(pos)).remainingTicks() == 0, "client does not create a countdown");
                    check(startButton().active, "ready batch has a visible enabled button");
                    record("fuel_first_ready"); capture("fuel-first-ready");
                    // Deliberately stale client BE must not override authoritative menu zero.
                    var k = (ClayKilnBlockEntity) mc.level.getBlockEntity(pos);
                    var tag = k.getUpdateTag(mc.level.registryAccess()); tag.putInt("burn0", 10000); tag.putBoolean("lit", true);
                    k.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
                            net.minecraft.util.ProblemReporter.DISCARDING, mc.level.registryAccess(), tag));
                    stage = 3; wait = 0;
                } else if (mode.equals("resume")) {
                    record("resumed_mid_burn"); capture("resumed-mid-burn");
                    check(!startButton().active, "restart cannot restart a running batch");
                    server(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "tick sprint 24000"));
                    stage = 20; wait = 0;
                } else { record("final_restart"); capture("final-restart"); stage = 40; wait = 0; }
                return;
            }
            if (stage == 3) { record("stale_client_authoritative_zero"); capture("authoritative-zero"); mark("first-ready-click"); stage = 4; return; }
            if (stage == 4) { poll(); if (burning) { stage = 5; wait = 0; } return; }
            if (stage == 5) {
                check(!startButton().active, "running button disabled"); record("first_running"); capture("first-running");
                // Native repeat request must not restart or charge again.
                mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, ClayKilnMenu.BUTTON_IGNITE);
                mc.player.closeContainer(); server(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "tp @a 512 101 512"));
                stage = 6; wait = 0; return;
            }
            if (stage == 6) {
                check(mc.level.getBlockEntity(pos) == null, "client actually unloads distant kiln"); record("distant");
                server(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "tp @a 0.5 101 3.2 180 22.5"));
                stage = 7; wait = 0; return;
            }
            if (stage == 7) { clickKiln(); stage = 8; wait = 0; return; }
            if (stage == 8) { record("returned"); capture("returned"); check(!startButton().active, "return does not expose start for running batch"); stage = 9; wait = 0; return; }
            if (stage == 9) { stop(); return; }
            if (stage == 20) { poll(); if (completed) { stage = 21; wait = 0; } return; }
            if (stage == 21) {
                record("first_completed"); capture("first-completed"); mc.player.closeContainer(); ready = false; completed = false; burning = false;
                server(() -> {
                    var k = serverKiln(); assertOutputs(k); check(k.getItem(0).getCount() == 56, "first batch exact fuel");
                    var p = s.getPlayerList().getPlayers().getFirst();
                    for (int i = 0; i < 6; i++) p.getInventory().setItem(i, k.removeItem(7 + i, 1));
                    sixBlanks((PotterWheelBlockEntity) s.overworld().getBlockEntity(pos.east()));
                    check(k.remainingTicks() == 0 && k.getItem(0).getCount() == 56, "leftover fuel allows six new orders before start");
                    ready = true;
                });
                stage = 22; wait = 0; return;
            }
            if (stage == 22 && ready) { clickKiln(); stage = 23; wait = 0; return; }
            if (stage == 23) {
                check(startButton().active, "leftover-fuel batch can start");
                check(((ClayKilnMenu) mc.player.containerMenu).getSyncedRemainingTicks() == 0, "second batch does not fake burn");
                record("leftover_ready"); capture("leftover-ready"); mark("leftover-ready-click"); stage = 24; return;
            }
            if (stage == 24) { poll(); if (burning) { stage = 25; wait = 0; } return; }
            if (stage == 25) {
                record("second_running"); capture("second-running");
                server(() -> { check(serverKiln().getItem(0).getCount() == 48, "second batch charges eight coal");
                    s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "tick sprint 24000"); });
                stage = 26; wait = 0; return;
            }
            if (stage == 26) { poll(); if (completed) { stage = 27; wait = 0; } return; }
            if (stage == 27) { record("second_completed"); capture("second-completed"); server(() -> assertOutputs(serverKiln())); stage = 40; wait = 0; return; }
            if (stage == 40) stop();
        } catch (Throwable t) {
            t.printStackTrace();
            try { Files.writeString(file("probe-error-" + mode + ".txt"), t.toString()); } catch (Exception ignored) {}
            finishing = true; mc.disconnectWithSavingScreen();
        }
    }
}
