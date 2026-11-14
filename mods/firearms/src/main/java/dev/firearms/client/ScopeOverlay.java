package dev.firearms.client;

import dev.firearms.Firearms;
import dev.firearms.RifleCycle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;

/** Square texture mapped with equal X/Y scale: the lens stays circular at any aspect ratio. */
final class ScopeOverlay {
    static float opacity(float aim){return RifleCycle.smooth(.35f,.93f,aim);}
    static void render(GuiGraphicsExtractor g,float aim) {
        float opacity=opacity(aim);if(opacity<.002f)return;
        int w=g.guiWidth(),h=g.guiHeight();
        int size=Math.round(Math.min(h*1.42f,w*.92f)*(1+.10f*(1-aim)));
        int x=(w-size)/2,y=(h-size)/2,alpha=Math.round(opacity*255);
        // Fill outside the texture only, avoiding doubled alpha at the join during the fade.
        if(x>0){g.fill(0,0,x,h,alpha<<24);g.fill(x+size,0,w,h,alpha<<24);}
        if(y>0){g.fill(Math.max(0,x),0,Math.min(w,x+size),y,alpha<<24);g.fill(Math.max(0,x),y+size,Math.min(w,x+size),h,alpha<<24);}
        g.blit(RenderPipelines.GUI_TEXTURED,Firearms.id("textures/gui/scope_4x.png"),x,y,0,0,size,size,1024,1024,1024,1024,(alpha<<24)|0xffffff);
        // Keep subsequent HUD renderables above the translucent full-screen mask.
        g.nextStratum();
    }
}
