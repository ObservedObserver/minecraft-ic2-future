package dev.logistics;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Only a bounded adjustment is accepted; the server owns the route and validates placement. */
public record RouteHeight(int delta) implements CustomPacketPayload {
    static final Type<RouteHeight> TYPE=new Type<>(Logistics.id("route_height"));
    static final StreamCodec<RegistryFriendlyByteBuf,RouteHeight> CODEC=StreamCodec.of((b,p)->b.writeVarInt(p.delta()),b->new RouteHeight(b.readVarInt()));
    public Type<RouteHeight> type(){return TYPE;}
    static void register(RegisterPayloadHandlersEvent e){
        e.registrar("1").playToServer(TYPE,CODEC,(payload,context)->context.enqueueWork(()->{
            var stack=context.player().getMainHandItem();
            if(!(stack.getItem() instanceof RouteItem)||Math.abs((long)payload.delta())!=1)return;
            var data=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
            data.putInt("height",Math.clamp(data.getIntOr("height",0)+payload.delta(),-16,16));
            stack.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
            context.player().sendOverlayMessage(Component.translatable("message.logistics.route_height",data.getIntOr("height",0)));
        }));
    }
}
