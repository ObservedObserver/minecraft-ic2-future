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
        g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xffbfc3c7);
        g.fill(leftPos+3,topPos+3,leftPos+imageWidth-3,topPos+imageHeight-3,0xffe5e3df);
        for(var s:menu.slots)if(s.isActive()){
            int x=leftPos+s.x,y=topPos+s.y;g.fill(x-1,y-1,x+17,y+17,0xff636970);g.fill(x,y,x+16,y+16,0xffa4a8ab);
        }
        if(menu.loader){g.fill(leftPos+111,topPos+63,leftPos+149,topPos+67,0xff9ba0a1);g.fill(leftPos+111,topPos+63,leftPos+111+38*menu.data.get(0)/WorkshopEntity.CYCLE,topPos+67,0xffb8954e);}
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        g.text(font,title,8,7,0xff333b42,false);
        g.text(font,Component.translatable(menu.loader?"firearms.loader_hint":"firearms.bench_hint"),8,25,0xff555b60,false);
        String[] labels=menu.loader?new String[]{"ammo","magazine","","","output"}:new String[]{"body_gun","barrel_kit","furniture","flint","output"};
        for(int i=0;i<5;i++)if(!labels[i].isEmpty())g.text(font,Component.translatable("firearms.slot."+labels[i]),menu.slots.get(i).x-3,44,0xff333b42,false);
        g.text(font,Component.translatable(menu.loader?"firearms.loader_auto":"firearms.repair_hint"),8,82,0xff555b60,false);
        g.text(font,playerInventoryTitle,26,128,0xff333b42,false);
    }
}
