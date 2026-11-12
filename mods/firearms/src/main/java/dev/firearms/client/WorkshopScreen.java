package dev.firearms.client;
import dev.firearms.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
public final class WorkshopScreen extends AbstractContainerScreen<WorkshopMenu> {
    public WorkshopScreen(WorkshopMenu m,Inventory i,Component title){super(m,i,title,212,224);inventoryLabelY=128;}
    @Override protected void init(){super.init();addRenderableWidget(Button.builder(Component.translatable(menu.loader?"firearms.load_available":"firearms.assemble_repair"),b->{if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0);}).bounds(leftPos+47,topPos+99,118,20).build());}
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float pt){
        super.extractBackground(g,mx,my,pt);
        g.fill(leftPos-1,topPos-1,leftPos+imageWidth+1,topPos+imageHeight+1,0xff171f22);
        g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xff707a68);
        g.fill(leftPos+2,topPos+2,leftPos+imageWidth-2,topPos+imageHeight-2,0xff293337);
        g.fill(leftPos+3,topPos+3,leftPos+imageWidth-3,topPos+20,0xff465247);
        g.fill(leftPos+3,topPos+20,leftPos+imageWidth-3,topPos+21,0xffbb8d49);
        g.fill(leftPos+7,topPos+39,leftPos+imageWidth-7,topPos+77,0xff20292d);
        g.fill(leftPos+21,topPos+137,leftPos+191,topPos+217,0xff20292d);
        for(int x:new int[]{5,imageWidth-7})for(int y:new int[]{5,imageHeight-7})g.fill(leftPos+x,topPos+y,leftPos+x+2,topPos+y+2,0xffadb5a3);
        for(var s:menu.slots)if(s.isActive()){
            int x=leftPos+s.x,y=topPos+s.y;g.fill(x-1,y-1,x+17,y+17,s.index==4?0xffbb8d49:0xff1b2428);
            g.fill(x,y,x+16,y+16,0xff84908c);g.fill(x,y,x+16,y+1,0xff566560);
            g.fill(x,y+15,x+16,y+16,0xffadb5a6);
        }
        if(menu.loader){g.fill(leftPos+111,topPos+63,leftPos+149,topPos+67,0xff465451);g.fill(leftPos+111,topPos+63,leftPos+111+38*menu.data.get(0)/WorkshopEntity.CYCLE,topPos+67,0xffdbb76e);}
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        g.text(font,title,10,8,0xffeee5cc,false);
        g.text(font,Component.translatable(menu.loader?"firearms.loader_hint":"firearms.bench_hint"),8,25,0xffbac2b6,false);
        String[] labels=menu.loader?new String[]{"ammo","magazine","","","output"}:new String[]{"body_gun","barrel_kit","furniture","flint","output"};
        for(int i=0;i<5;i++)if(!labels[i].isEmpty())g.text(font,Component.translatable("firearms.slot."+labels[i]),menu.slots.get(i).x-3,44,0xffd7ddcd,false);
        g.text(font,Component.translatable(menu.loader?"firearms.loader_auto":"firearms.repair_hint"),8,82,0xffbac2b6,false);
        g.text(font,playerInventoryTitle,26,128,0xffd7ddcd,false);
    }
}
