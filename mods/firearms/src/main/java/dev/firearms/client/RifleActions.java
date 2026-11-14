package dev.firearms.client;

import dev.firearms.*;
import java.util.LinkedHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.LivingEntity;

/** Per-shooter, nonpersistent presentation. Only a server-confirmed shot can eject a case. */
final class RifleActions {
    private static final LinkedHashMap<Integer,Cycle> cycles=new LinkedHashMap<>();
    private static int clock;
    private static final class Cycle {
        final LivingEntity shooter;final int sequence,slot;int start,cues;ShotVisual shot;
        Cycle(LivingEntity shooter,int sequence){this.shooter=shooter;this.sequence=sequence;start=clock;
            var mc=Minecraft.getInstance();slot=shooter==mc.player?mc.player.getInventory().getSelectedSlot():-1;}
    }
    static void predict(int sequence) {
        var p=Minecraft.getInstance().player;if(p!=null)cycles.put(p.getId(),new Cycle(p,sequence));
    }
    static void confirm(ShotVisual shot) {
        var mc=Minecraft.getInstance();if(mc.level==null)return;
        if(!(mc.level.getEntity(shot.shooter()) instanceof LivingEntity entity))return;
        var cycle=cycles.get(shot.shooter());
        if(entity==mc.player&&shot.sequence()>=0&&(cycle==null||cycle.sequence!=shot.sequence()))return;
        if(cycle==null||cycle.sequence!=shot.sequence()) {cycle=new Cycle(entity,shot.sequence());cycles.put(shot.shooter(),cycle);}
        if(cycle.shot!=null)return;
        // A late confirmation resumes at the hand reach, never skips the extraction cue.
        if(clock-cycle.start>3)cycle.start=clock-3;
        cycle.shot=shot;
        while(cycles.size()>128)cycles.remove(cycles.keySet().iterator().next());
    }
    static void reject(int sequence) {
        var p=Minecraft.getInstance().player;if(p==null)return;
        var cycle=cycles.get(p.getId());if(cycle!=null&&cycle.sequence==sequence)cycles.remove(p.getId());
    }
    static void cancelLocal(){var p=Minecraft.getInstance().player;if(p!=null)cycles.remove(p.getId());}
    static float localAge(float partial) {
        var p=Minecraft.getInstance().player;return p==null?-1:age(p.getId(),partial);
    }
    static float age(int entityId,float partial) {
        var c=cycles.get(entityId);
        return c==null?-1:Math.min(c.shot==null?3:RifleCycle.END,clock-c.start+partial);
    }
    static void clear(){cycles.clear();clock=0;}
    static void tick() {
        var mc=Minecraft.getInstance();if(mc.isPaused())return;clock++;
        var iterator=cycles.values().iterator();
        while(iterator.hasNext()) {
            var c=iterator.next();var entity=c.shooter;int age=clock-c.start;
            boolean local=entity==mc.player;
            if(entity.level()!=mc.level||!entity.isAlive()||entity.isRemoved()||!GunDefinitions.isRifle(entity.getMainHandItem())
                    ||local&&(c.slot!=mc.player.getInventory().getSelectedSlot()||mc.gui.screen()!=null||!mc.isWindowActive())
                    ||age>(c.shot==null?40:RifleCycle.END)) {iterator.remove();continue;}
            if(c.shot==null)continue;
            if(age>=RifleCycle.UNLOCK&&(c.cues&1)==0){cue(c,Firearms.RIFLE_UNLOCK.get(),.5f);c.cues|=1;}
            if(age>=RifleCycle.EJECT&&(c.cues&2)==0){cue(c,Firearms.RIFLE_EXTRACT.get(),.65f);ShotEffects.ejectRifle(c.shot,entity);c.cues|=2;}
            if(age>=RifleCycle.FEED&&(c.cues&4)==0){cue(c,Firearms.RIFLE_FEED.get(),.48f);c.cues|=4;}
            if(age>=RifleCycle.LOCK&&(c.cues&8)==0){cue(c,Firearms.RIFLE_LOCK.get(),.6f);c.cues|=8;}
        }
    }
    private static void cue(Cycle c,SoundEvent sound,float volume) {
        var mc=Minecraft.getInstance();boolean local=c.shooter==mc.player;var p=c.shooter;
        mc.getSoundManager().play(new SimpleSoundInstance(sound.location(),SoundSource.PLAYERS,volume,1,
                SoundInstance.createUnseededRandom(),false,0,local?SoundInstance.Attenuation.NONE:SoundInstance.Attenuation.LINEAR,
                local?0:p.getX(),local?0:p.getEyeY(),local?0:p.getZ(),local));
    }
}
