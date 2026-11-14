package dev.firearms;
import net.minecraft.sounds.SoundEvent;
/** Shared event markers: sounds and the first-person animation use the same clock. */
public final class ReloadTimeline {
    public static final int RELEASE=6, STOW=18, INSERT=30, BOLT=45;
    public static int duration(int capacity,boolean empty){return capacity==100?(empty?56:44):(empty?34:26);}
    public static boolean empty(float duration){return duration==34||duration==56;}
    public static float animation(float tick,float duration){return tick<0?-1:tick*(empty(duration)?56:44)/duration;}
    public static SoundEvent cue(int tick,int duration){
        int original=empty(duration)?56:44;
        for(int marker:new int[]{1,RELEASE,STOW,INSERT,BOLT})
            if(tick==Math.round(marker*(float)duration/original))return cue(marker,empty(duration));
        return null;
    }
    public static SoundEvent cue(int tick, boolean empty) {
        return switch(tick) {
            case 1,STOW -> Firearms.RELOAD.get();
            case RELEASE -> Firearms.MAG_OUT.get();
            case INSERT -> Firearms.MAG_IN.get();
            case BOLT -> empty?Firearms.BOLT.get():null;
            default -> null;
        };
    }
}
