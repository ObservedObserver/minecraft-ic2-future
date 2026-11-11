package dev.firearms;
import net.minecraft.sounds.SoundEvent;
/** Shared event markers: sounds and the first-person animation use the same clock. */
public final class ReloadTimeline {
    public static final int RELEASE=6, STOW=18, INSERT=30, BOLT=45;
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
