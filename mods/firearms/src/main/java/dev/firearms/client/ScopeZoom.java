package dev.firearms.client;

import dev.firearms.Attachments;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.InputEvent;

/** Client-only optic magnification. Does not alter ammunition, spread, damage or range. */
public final class ScopeZoom {
    private static float target=4,value=4;
    public static boolean active(){
        var mc=Minecraft.getInstance();
        return mc.player!=null&&mc.level!=null&&mc.gui.screen()==null&&mc.isWindowActive()
                &&mc.options.getCameraType().isFirstPerson()&&CarbineClient.isAiming()
                &&Attachments.magnified(mc.player.getMainHandItem());
    }
    static void scroll(InputEvent.MouseScrollingEvent event){
        if(!active())return;
        event.setCanceled(true);
        target=Math.clamp(target+event.getAccumulatedScrollY()*.5f,1,4);
    }
    static void step(float dt){value+=(target-value)*(1-(float)Math.exp(-dt*16));}
    public static float magnification(){return value;}
    public static float target(){return target;}
    static void clear(){target=value=4;}
    private ScopeZoom(){}
}
