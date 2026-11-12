package dev.firearms.client;

/** Shared magazine transform and contact point keep the native hand attached during the swap. */
final class CarbineReloadPose {
    record Point(float x,float y,float z) {
        Point mix(Point end,float t){return new Point(x+(end.x-x)*t,y+(end.y-y)*t,z+(end.z-z)*t);}
    }
    record Magazine(float x,float y,float z,float roll,boolean visible) {
        Point grip(){float c=(float)Math.cos(roll),s=(float)Math.sin(roll);return new Point(x-.9f*c+3.6f*s,y-.9f*s-3.6f*c,z-1.8f);}
    }
    private static final Point REST=new Point(-.9f,-2.2f,-7.4f);
    static float smooth(float a,float b,float t){float v=Math.clamp((t-a)/(b-a),0,1);return v*v*v*(v*(v*6-15)+10);}
    static Magazine magazine(float t,boolean inserted) {
        if(t<0)return new Magazine(0,0,0,0,inserted);
        float out=smooth(6,15,t),in=smooth(22,30,t),travel=out*(1-in);
        float seat=smooth(30,31,t)*(1-smooth(31,33,t));
        return new Magazine(-1.5f*travel,-8.5f*travel+.18f*seat,2.5f*travel,-.13f*travel,(t<15&&inserted)||t>=22);
    }
    static float bolt(float t,boolean empty){return empty?.85f*smooth(40,44,t)*(1-smooth(45,46,t)):0;}
    static Point support(float t,boolean empty) {
        if(t<0)return REST;
        Point contact=magazine(t,true).grip();
        if(t<6)return REST.mix(contact,smooth(0,6,t));
        if(t<=32)return contact;
        if(!empty)return contact.mix(REST,smooth(32,41,t));
        Point handle=new Point(-2.2f,-1.1f,2.4f+bolt(t,true));
        if(t<40)return contact.mix(handle,smooth(32,40,t));
        return handle.mix(REST,smooth(47,54,t));
    }
    static float raise(float t,float duration){return t<0?0:smooth(0,7,t)*(1-smooth(duration-9,duration,t));}
    static float seat(float t){return t<0?0:smooth(29,30,t)*(1-smooth(30,33,t));}
}
