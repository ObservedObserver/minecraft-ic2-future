package dev.firearms.client;
import dev.firearms.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
public final class WorkshopScreen extends AbstractContainerScreen<WorkshopMenu> {
    public WorkshopScreen(WorkshopMenu m,Inventory i,Component title){super(m,i,title,212,224);inventoryLabelY=128;}
    @Override protected void init(){super.init();if(!menu.loader)addRenderableWidget(Button.builder(Component.literal("拆镜"),b->{if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,1);}).bounds(leftPos+168,topPos+99,37,20).build());addRenderableWidget(Button.builder(Component.translatable(menu.loader?"firearms.load_available":"firearms.assemble_repair"),b->{if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0);}).bounds(leftPos+47,topPos+99,118,20).build());}
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float pt){
        super.extractBackground(g,mx,my,pt);
        // Vanilla container palette and bevels, keeping the original slots and layout.
        g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xff000000);
        g.fill(leftPos+1,topPos+1,leftPos+imageWidth-1,topPos+imageHeight-1,0xff555555);
        g.fill(leftPos+1,topPos+1,leftPos+imageWidth-2,topPos+imageHeight-2,0xffffffff);
        g.fill(leftPos+3,topPos+3,leftPos+imageWidth-3,topPos+imageHeight-3,0xffc6c6c6);
        g.fill(leftPos+3,topPos+imageHeight-3,leftPos+imageWidth-3,topPos+imageHeight-2,0xff8b8b8b);
        g.fill(leftPos+imageWidth-3,topPos+3,leftPos+imageWidth-2,topPos+imageHeight-2,0xff8b8b8b);
        for(var slot:menu.slots)if(slot.isActive()){
            int x=leftPos+slot.x,y=topPos+slot.y;
            g.fill(x-1,y-1,x+17,y+17,0xffffffff);
            g.fill(x-1,y-1,x+16,y+16,0xff373737);
            g.fill(x,y,x+16,y+16,0xff8b8b8b);
        }
        if(menu.loader){
            g.fill(leftPos+111,topPos+63,leftPos+149,topPos+67,0xff8b8b8b);
            g.fill(leftPos+111,topPos+63,leftPos+111+38*menu.data.get(0)/WorkshopEntity.CYCLE,topPos+67,0xffffffff);
        }
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        g.text(font,title,10,8,0xff404040,false);
        g.text(font,Component.translatable(menu.loader?"firearms.loader_hint":"firearms.bench_hint"),8,25,0xff404040,false);
        String[] labels=menu.loader?new String[]{"ammo","magazine","","","output"}:new String[]{"body_gun","barrel_kit","furniture","flint","output"};
        for(int i=0;i<5;i++)if(!labels[i].isEmpty())g.text(font,Component.translatable("firearms.slot."+labels[i]),menu.slots.get(i).x-3,44,0xff404040,false);
        g.text(font,Component.translatable(menu.loader?"firearms.loader_auto":"firearms.repair_hint"),8,82,0xff404040,false);
        g.text(font,playerInventoryTitle,26,128,0xff404040,false);
    }
}
