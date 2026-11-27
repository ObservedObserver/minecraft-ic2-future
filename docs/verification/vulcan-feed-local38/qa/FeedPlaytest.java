package audit;

import com.google.gson.*;
import dev.firearms.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod("feed_qa")
public final class FeedPlaytest {
    static final BlockPos GUN = new BlockPos(8,180,8);
    static final String PHASE = System.getProperty("feed.phase");
    static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    static final int INITIAL = 313;
    private int step, delay, last = INITIAL, idle, tick, lastDebit, maxGap, fired, refillTick, resumedTick;
    private boolean initialized, backupSkipped, captured;
    private int emptyHudTicks;
    private volatile boolean emptyHudCaptured;
    private volatile boolean ready, recording, refilled, released, done, failed;
    private final List<List<Integer>> debits = new ArrayList<>();
    private final Map<String,Object> report = new TreeMap<>();
    public FeedPlaytest() {
        NeoForge.EVENT_BUS.addListener(this::server);
        NeoForge.EVENT_BUS.addListener(this::client);
    }
    private static void check(boolean outcome,String message) {
        if (!outcome) throw new IllegalStateException(message);
    }
    private static ItemStack belt(int rounds,String name) {
        var stack = new ItemStack(Firearms.AMMO_BELT.get());
        stack.set(Firearms.ROUNDS.get(),rounds);
        stack.set(DataComponents.CUSTOM_NAME,Component.literal(name));
        return stack;
    }
    private static void expect(ItemStack item,int rounds,String name) {
        check(ItemStack.matches(item,belt(rounds,name)), "expected " + name+" at "+rounds+" rounds, got "+item+" / "+Firearms.rounds(item));
    }
    private static int total(AmmoBoxEntity box) {
        int sum=0;
        for (int i=0;i<box.getContainerSize();i++) sum+=Firearms.rounds(box.getItem(i));
        return sum;
    }
    private void server(ServerTickEvent.Post event) {
        if (done || failed) return;
        try {
            var players=event.getServer().getPlayerList().getPlayers(); if(players.isEmpty())return;
            var sp=players.getFirst();var level=sp.level();
            if (!(level.getBlockEntity(GUN.east()) instanceof AmmoBoxEntity small)) return;
            if (!initialized) {
                check(small.getContainerSize()==27,"upgraded box must have 27 slots");
                if (PHASE.equals("reopen")) {
                    var large=(AmmoBoxEntity)level.getBlockEntity(GUN.west());
                    int saved=JsonParser.parseString(Files.readString(Path.of("play.json"))).getAsJsonObject().get("remainingAfterRelease").getAsInt();
                    check(large.getContainerSize()==54,"large still 54");
                    expect(small.getItem(0),0,"old-first"); expect(small.getItem(8),0,"old-last");
                    expect(large.getItem(0),0,"large-first");expect(large.getItem(53),0,"large-last");
                    expect(large.getItem(52),saved,"live-refill");
                    check(total(small)+total(large)==saved,"persisted partial inventory");
                    report.put("persistedNamedBelts",5);report.put("remaining",saved);report.put("largeSlots",54);report.put("ordinarySlots",27);
                } else {
                    expect(small.getItem(0),150,"old-first");expect(small.getItem(8),2,"old-last");
                    check(small.getItem(26).isEmpty() && total(small)==152,"original 9 slots preserved");
                    level.setBlockAndUpdate(GUN.west(),Firearms.LARGE_AMMO_BOX.get().defaultBlockState());
                    var large=(AmmoBoxEntity)level.getBlockEntity(GUN.west()); check(large.getContainerSize()==54,"large must have 54 slots");
                    large.setItem(53,belt(11,"large-last"));sp.getInventory().setItem(1,belt(150,"large-first"));
                    check(((HeavyMachineGunStation)level.getBlockEntity(GUN)).rounds()==0,"no mounted belt");
                    report.put("legacyUpgrade",Map.of("before",9,"after",27,"oldFirstRounds",150,"oldLastRounds",2));
                }
                initialized=true;ready=true;return;
            }
            if (!recording || PHASE.equals("reopen")) return;
            tick++;
            var large=(AmmoBoxEntity)level.getBlockEntity(GUN.west());
            var station=(HeavyMachineGunStation)level.getBlockEntity(GUN);
            var seat=station.seat();
            check(seat!=null && seat.reloadEnd()==0 && station.rounds()==0,"mounted empty station without reload countdown");
            int current=total(small)+total(large);
            if (current!=last) {
                int delta=last-current;check(delta>0 && delta<=4,"invalid single-tick debit "+delta);
                fired+=delta;
                if(!refilled && lastDebit>0) maxGap=Math.max(maxGap,tick-lastDebit);
                if(refilled && resumedTick==0) resumedTick=tick;
                debits.add(List.of(tick,current,delta));lastDebit=tick;last=current;
            }
            if (!refilled && current==0 && ++idle>=8 && emptyHudCaptured) {
                check(fired==INITIAL && debits.size()==79,"expected 78 batches of four plus one");
                check(maxGap<10,"sustained fire interrupted for "+maxGap+" server ticks");
                expect(small.getItem(0),0,"old-first");expect(small.getItem(8),0,"old-last");
                expect(large.getItem(0),0,"large-first");expect(large.getItem(53),0,"large-last");
                large.setItem(52,belt(150,"live-refill"));last=150;refillTick=tick;refilled=true;
            }
            if (released && tick-lastDebit>=12) {
                expect(large.getItem(52),current,"live-refill");
                check(current>0 && current<150 && current+fired==INITIAL+150,"refill balance");
                check(resumedTick>refillTick && resumedTick-refillTick<12,"held key resume");
                report.put("initialRounds",INITIAL);report.put("initialBatches",79);report.put("maxTickGapInitial",maxGap);
                report.put("refillToResumedShotTicks",resumedTick-refillTick);report.put("firedAcrossTwoBoxes",fired);
                report.put("remainingAfterRelease",current);report.put("serverDebitsTickRemainingCount",debits);
                sp.stopRiding();sp.teleportTo(8.5,180,6.5);
                saveResult();done=true;
            }
        } catch(Throwable t) {fail(t);}
    }
    private void saveResult() throws Exception {
        Files.writeString(Path.of(PHASE+".json"),JSON.toJson(report)+System.lineSeparator());
    }
    private void fail(Throwable t) {
        t.printStackTrace();
        try{Files.writeString(Path.of(PHASE+"-error.txt"),t.toString());}catch(Exception e){e.printStackTrace();}
        failed=true;
    }
    private void next(){System.out.println("FEED QA client step "+step);step++;delay=0;}
    private void use(Minecraft mc,BlockPos pos) {
        mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false));
    }
    private void shot(Minecraft mc,String name) {
        Screenshot.grab(mc.gameDirectory,name+".png",mc.gameRenderer.mainRenderTarget(),1,m->{});
    }
    private void client(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();
        try {
            if (!backupSkipped && mc.gui.screen() instanceof BackupConfirmScreen prompt) {
                for(var child:prompt.children()) if(child instanceof Button b && b.getMessage().equals(Component.translatable("selectWorld.backupJoinSkipButton"))) {
                    backupSkipped=true;b.onPress(null);break;
                }
            }
            if (failed || done) {if(mc.player!=null){mc.options.keyAttack.setDown(false);mc.disconnectWithSavingScreen();}mc.stop();return;}
            if(mc.player==null || !ready)return;
            var p=mc.player;var seat=p.getVehicle() instanceof GunnerSeat s?s:null;
            if(++delay>400)throw new IllegalStateException("step "+step+" screen="+mc.gui.screen()+" focus="+mc.isWindowActive()+" vehicle="+seat+" ammo="+(seat==null?-1:seat.availableRounds()));
            if(PHASE.equals("reopen")) {
                if(step==0 && delay>15 && mc.gui.screen()==null){use(mc,GUN.west());next();}
                else if(step==1 && delay>8 && p.containerMenu instanceof AmmoBoxMenu menu) {
                    int saved=(int)report.get("remaining");expect(menu.getSlot(52).getItem(),saved,"live-refill");check(menu.slots.size()==90,"reopened six rows");
                    report.put("verifiedClientFinalSlot",52);p.closeContainer();saveResult();done=true;
                }
                return;
            }
            switch(step) {
                case 0 -> {if(delay>15 && mc.gui.screen()==null){use(mc,GUN.east());next();}}
                case 1 -> {if(delay>9 && p.containerMenu instanceof AmmoBoxMenu menu) {
                    check(menu.slots.size()==63,"client ordinary rows");expect(menu.getSlot(0).getItem(),150,"old-first");expect(menu.getSlot(8).getItem(),2,"old-last");
                    report.put("ordinaryScreen",mc.gui.screen().getClass().getName());report.put("ordinaryMenuSlots",menu.slots.size()-36);
                    shot(mc,"ordinary");next();
                }}
                case 2 -> {if(delay>5){p.closeContainer();next();}}
                case 3 -> {if(delay>5 && mc.gui.screen()==null){use(mc,GUN.west());next();}}
                case 4 -> {if(delay>10 && p.containerMenu instanceof AmmoBoxMenu menu) {
                    check(menu.slots.size()==90 && !menu.getSlot(53).mayPlace(new ItemStack(Items.STONE)), "large slots and filter");
                    expect(menu.getSlot(53).getItem(),11,"large-last");expect(menu.getSlot(82).getItem(),150,"large-first");
                    report.put("largeScreen",mc.gui.screen().getClass().getName());report.put("largeMenuSlots",menu.slots.size()-36);
                    mc.gameMode.handleContainerInput(menu.containerId,82,0,ContainerInput.QUICK_MOVE,p);next();
                }}
                case 5 -> {if(delay>6){expect(p.containerMenu.getSlot(0).getItem(),150,"large-first");shot(mc,"large");next();}}
                case 6 -> {if(delay>5){p.closeContainer();next();}}
                case 7 -> {if(delay>5 && mc.gui.screen()==null){use(mc,GUN);next();}}
                case 8 -> {if(delay>12 && seat!=null && seat.availableRounds()==INITIAL) {
                    check(seat.boxRounds()==INITIAL && seat.rounds()==0,"HUD receives total without gun belt");
                    check(mc.isWindowActive(),"client window in focus");report.put("initialHudRounds",seat.availableRounds());
                    shot(mc,"mounted-ready");recording=true;mc.options.keyAttack.setDown(true);next();
                }}
                case 9 -> {
                    if (!refilled && seat!=null && seat.availableRounds()==0 && ++emptyHudTicks==4) {
                        shot(mc,"empty-linked");report.put("emptyHudRounds",seat.availableRounds());emptyHudCaptured=true;
                    }
                    if(!captured && seat!=null && seat.availableRounds()<170 && seat.availableRounds()>0){captured=true;shot(mc,"continuous");}
                    if(refilled && seat!=null && seat.availableRounds()>0 && seat.availableRounds()<140){
                        mc.options.keyAttack.setDown(false);released=true;next();
                    }
                }
                default -> {}
            }
        } catch(Throwable t) {fail(t);}
    }
}
