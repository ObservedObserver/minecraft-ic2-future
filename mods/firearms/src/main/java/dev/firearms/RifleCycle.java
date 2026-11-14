package dev.firearms;

/** Cosmetic 24-tick cycle. All bolt poses, hand contact and cues use these phases. */
public final class RifleCycle {
    public static final int UNLOCK=6, EJECT=12, FEED=18, LOCK=20, END=24;
    public record Pose(float lift,float travel,float grip,float lower) {}
    public static float smooth(float from,float to,float tick) {
        float t=Math.clamp((tick-from)/(to-from),0,1);return t*t*(3-2*t);
    }
    public static Pose pose(float tick) {
        if(tick<0)return new Pose(0,0,0,0);
        return new Pose(smooth(UNLOCK,8,tick)*(1-smooth(FEED,LOCK,tick)),
                smooth(8,EJECT,tick)*(1-smooth(14,FEED,tick)),
                smooth(3,UNLOCK,tick)*(1-smooth(LOCK,23,tick)),
                smooth(2,6,tick)*(1-smooth(19,END,tick)));
    }
    public static boolean lowersSight(float tick){return tick>=2&&tick<19;}
    private RifleCycle() {}
}
