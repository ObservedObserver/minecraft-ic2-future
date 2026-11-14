package dev.firearms;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
/** Shared transient modifier; client predicts it and the server owns its lifecycle. */
public final class AimMovement {
 public static final net.minecraft.resources.Identifier ID=Firearms.id("aim_walk");
 public static void apply(Player player,boolean aiming){
  var speed=player.getAttribute(Attributes.MOVEMENT_SPEED);if(speed==null)return;
  if(aiming){player.setSprinting(false);if(!speed.hasModifier(ID))speed.addTransientModifier(new AttributeModifier(ID,-.7,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));}
  else speed.removeModifier(ID);
 }
 private AimMovement(){}
}
