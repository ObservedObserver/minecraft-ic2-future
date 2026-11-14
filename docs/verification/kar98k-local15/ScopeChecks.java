package dev.firearms.client;

import dev.firearms.RifleCycle;
public final class ScopeChecks {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args) {
        for(int fps:new int[]{15,30,60,144}) {
            var motion=new ScopeMotion();var reference=new ScopeMotion();
            for(int i=0;i<fps/3;i++)motion.step(1f/fps,true);
            reference.step((float)(fps/3)/fps,true);
            check(Math.abs(motion.value-reference.value)<.00001,"enter depends on elapsed time, not FPS");
            for(int i=0;i<fps;i++)motion.step(1f/fps,true);
            check(motion.value>.999,"scope reaches full zoom");
            for(int i=0;i<fps;i++){motion.step(1f/fps,false);check(motion.value>=0&&motion.value<=1,"exit stays bounded");}
            check(motion.value<.00001,"exit returns to normal");
            motion.clear();for(int i=0;i<fps*2;i++){motion.step(1f/fps,i%3==0);check(Float.isFinite(motion.value)&&motion.value>=0&&motion.value<=1,"rapid input stays bounded");}
        }
        for(float t=0;t<24;t+=.01f){var p=RifleCycle.pose(t);check(p.travel()==0||p.lift()>.999,"bolt never travels while locked");}
        check(RifleCycle.pose(12).travel()==1,"case leaves at full extraction");
        check(RifleCycle.pose(20).lift()==0&&RifleCycle.pose(20).travel()==0,"locking sound at shut bolt");
        check(RifleCycle.pose(24).equals(RifleCycle.pose(-1)),"cycle ends in idle pose");
        System.out.println("Scope FPS, input reversal and bolt mechanical phase checks passed");
    }
}
