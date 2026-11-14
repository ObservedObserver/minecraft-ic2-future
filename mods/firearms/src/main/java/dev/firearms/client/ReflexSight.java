package dev.firearms.client;

import dev.firearms.RifleCycle;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A collimated screen-centre dot; recoil still moves the view and the surrounding housing. */
final class ReflexSight {
    // Geometry owns the aperture height so sizing changes keep the sight on the centre ray.
    static final float AIM_DROP=RedDotGeometry.APERTURE_Y*.85f/16-.0875f;
    static void reticle(GuiGraphicsExtractor g,float aim,boolean blocked){
        int x=g.guiWidth()/2,y=g.guiHeight()/2;
        float blend=RifleCycle.smooth(.65f,.94f,aim);
        if(blend>0){
            g.fill(x-3,y-3,x+3,y+3,((int)(28*blend)<<24)|0xff4234);
            g.fill(x-2,y-2,x+2,y+2,((int)(128*blend)<<24)|0xff4234);
        }
        if(blocked)g.fill(x-2,y-2,x+2,y+2,0xffed8d72);
        else if(blend<.01f)g.fill(x-2,y-2,x+2,y+2,0x88303030);
        int r=(int)(238+17*blend),green=(int)(238-155*blend),b=(int)(238-173*blend);
        g.fill(x-1,y-1,x+1,y+1,0xff000000|(r<<16)|(green<<8)|b);
    }
}
