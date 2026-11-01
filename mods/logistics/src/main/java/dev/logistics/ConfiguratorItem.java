package dev.logistics;

import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;

/** Three explicit clicks: inserter, source face, destination face. Selection stays on the tool. */
public final class ConfiguratorItem extends Item {
    public ConfiguratorItem(Properties p){super(p);}
    @Override public InteractionResult use(net.minecraft.world.level.Level level,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand){
        if(player.isShiftKeyDown()){if(!level.isClientSide()){player.getItemInHand(hand).remove(DataComponents.CUSTOM_DATA);player.sendOverlayMessage(Component.translatable("message.logistics.cancelled"));}return InteractionResult.SUCCESS;}return InteractionResult.PASS;
    }
    @Override public InteractionResult onItemUseFirst(ItemStack stack,UseOnContext context){return useOn(context);}
    public InteractionResult useOn(UseOnContext c){
        var player=c.getPlayer();var level=c.getLevel();var pos=c.getClickedPos();
        if(player==null||!player.mayBuild()||!level.mayInteract(player,pos))return InteractionResult.FAIL;
        if(level.isClientSide())return InteractionResult.SUCCESS;
        var stack=c.getItemInHand();var data=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        if(data.contains("arm")){
            var armPos=BlockPos.of(data.getLongOr("arm",0));
            if(!data.getStringOr("dimension","").equals(level.dimension().identifier().toString())||!level.hasChunkAt(armPos)||!InserterEntity.within(armPos,pos)||!level.mayInteract(player,armPos)||!(level.getBlockEntity(armPos) instanceof InserterEntity arm)){
                stack.remove(DataComponents.CUSTOM_DATA);player.sendOverlayMessage(Component.translatable("message.logistics.bad_endpoint"));return InteractionResult.FAIL;
            }
            if(!data.contains("source")){data.putLong("source",pos.asLong());data.putString("face",c.getClickedFace().getSerializedName());stack.set(DataComponents.CUSTOM_DATA,CustomData.of(data));player.sendOverlayMessage(Component.translatable("message.logistics.choose_target"));}
            else {
                var source=BlockPos.of(data.getLongOr("source",0));if(source.equals(pos)||!InserterEntity.within(arm.getBlockPos(),source)||!level.mayInteract(player,source)){player.sendOverlayMessage(Component.translatable("message.logistics.bad_endpoint"));return InteractionResult.FAIL;}
                arm.source=source;arm.sourceFace=Direction.byName(data.getStringOr("face","up"));arm.target=pos.immutable();arm.targetFace=c.getClickedFace();arm.changed();stack.remove(DataComponents.CUSTOM_DATA);player.sendOverlayMessage(Component.translatable("message.logistics.configured"));
            }return InteractionResult.SUCCESS;
        }
        if(level.getBlockEntity(pos) instanceof InserterEntity arm){
            if(player.isShiftKeyDown()){arm.defaults();arm.changed();player.sendOverlayMessage(Component.translatable("message.logistics.defaults"));}
            else {data.putLong("arm",pos.asLong());data.putString("dimension",level.dimension().identifier().toString());stack.set(DataComponents.CUSTOM_DATA,CustomData.of(data));player.sendOverlayMessage(Component.translatable("message.logistics.choose_source"));}
        }else if(level.getBlockEntity(pos) instanceof ConveyorEntity b){
            var state=b.getBlockState();
            if(player.isShiftKeyDown()){
                var shape=switch(b.shape()){case ASCENDING->ConveyorBlock.Shape.DESCENDING;case DESCENDING->ConveyorBlock.Shape.STRAIGHT;default->ConveyorBlock.Shape.ASCENDING;};
                if(shape.slope()&&!level.getBlockState(pos.above()).isAir())return InteractionResult.FAIL;
                state=state.setValue(ConveyorBlock.SHAPE,shape);
            }else state=state.setValue(ConveyorBlock.FACING,b.direction().getClockWise());
            level.setBlock(pos,state,3);
        }
        return InteractionResult.SUCCESS;
    }
}
