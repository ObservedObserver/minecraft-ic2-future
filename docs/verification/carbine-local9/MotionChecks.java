package dev.firearms.client;

/** Run against the packaged production classes, without a client or copied formula. */
public class MotionChecks {
    static int checks;
    static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    static float distance(CarbineReloadPose.Point a,CarbineReloadPose.Point b){return (float)Math.sqrt(Math.pow(a.x()-b.x(),2)+Math.pow(a.y()-b.y(),2)+Math.pow(a.z()-b.z(),2));}
    static CarbineMotion simulate(int fps,float aim) {
        var m=new CarbineMotion();double time=0,nextFrame=1d/fps;int shot=0;
        while(time<2) {
            if(shot<10&&Math.abs(time-shot*.15)<1e-6){m.fire(aim);shot++;}
            double next=Math.min(2,Math.min(nextFrame,shot<10?shot*.15:2));
            m.step((float)(next-time));time=next;
            if(time>=nextFrame-1e-8)nextFrame+=1d/fps;
        }
        return m;
    }
    public static void main(String[] args) {
        for(int fps:new int[]{15,30,60,144}) {
            var actual=simulate(fps,0);var reference=simulate(240,0);
            check(Math.abs(actual.gun.value-reference.gun.value)<.00001,"frame independent gun "+fps);
            check(Math.abs(actual.camera.value-reference.camera.value)<.00001,"frame independent camera "+fps);
            check(Math.abs(actual.back.value-reference.back.value)<.00001,"frame independent travel "+fps);
        }
        check(CarbineMotion.aimKick(true)==.42f&&CarbineMotion.aimKick(false)==.72f,"stronger sustained aim climb");
        var hip=new CarbineMotion();var aim=new CarbineMotion();hip.fire(0);aim.fire(1);
        check(hip.back.value>0&&hip.gun.value>0,"immediate impulse");
        float maxGun=0,maxBack=0;
        for(int i=0;i<500;i++) {
            hip.step(.001f);aim.step(.001f);maxGun=Math.max(maxGun,hip.gun.value);maxBack=Math.max(maxBack,hip.back.value);
            check(hip.camera.value>=0&&hip.gun.value>=0,"no rebound oscillation");
            check(aim.gun.value<=hip.gun.value&&aim.camera.value<=hip.camera.value,"ADS reduction");
        }
        check(hip.gun.value<.001&&hip.camera.value<.001&&hip.back.value<.001,"settled after half second");
        hip.clear();check(hip.gun.value==0&&hip.back.velocity==0&&hip.camera.value==0,"reset clears motion");
        for(boolean empty:new boolean[]{false,true}) {
            float end=empty?56:44;
            for(float t=6;t<=32;t+=.125f)check(distance(CarbineReloadPose.support(t,empty),CarbineReloadPose.magazine(t,true).grip())<.00001,"hand remains on magazine");
            for(float t=0;t<end;t+=.025f)check(distance(CarbineReloadPose.support(t,empty),CarbineReloadPose.support(t+.025f,empty))<.15f,"continuous hand path "+t);
            check(distance(CarbineReloadPose.support(end,empty),CarbineReloadPose.support(-1,empty))<.00001,"ready pose at end");
        }
        check(!CarbineReloadPose.magazine(-1,false).visible(),"missing magazine idle");
        check(!CarbineReloadPose.magazine(18,true).visible(),"pocket swap hidden");
        check(CarbineReloadPose.magazine(22,false).visible(),"new magazine visible");
        check(CarbineReloadPose.magazine(30,true).y()==0,"insertion matches tick 30 sound");
        check(CarbineReloadPose.bolt(44,true)==.85f&&CarbineReloadPose.bolt(46,true)==0,"bolt release matches tick 45 sound");
        check(CarbineReloadPose.bolt(44,false)==0,"tactical reload leaves bolt alone");
        System.out.println(checks+" assertions passed; hip peak gun="+maxGun+", rearward="+maxBack);
    }
}
