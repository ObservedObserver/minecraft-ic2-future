package dev.firearms;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
/** One optic socket, identified by stable type ID; no optic defaults added to legacy guns. */
public final class Attachments {
 public record Optic(String id,float magnification) {}
 public static final Optic FOUR_X=new Optic("firearms:scope_4x",4);
 public static final Optic RED_DOT=new Optic("firearms:red_dot_sight",1);
 public static Optic optic(ItemStack gun){
  String id=gun.getOrDefault(Firearms.OPTIC.get(),"");
  if(GunDefinitions.isRifle(gun)&&FOUR_X.id().equals(id))return FOUR_X;
  return gun.is(Firearms.CARBINE.get())&&RED_DOT.id().equals(id)?RED_DOT:null;
 }
 public static Optic part(ItemStack stack){return stack.is(Firearms.SCOPE.get())?FOUR_X:stack.is(Firearms.RED_DOT.get())?RED_DOT:null;}
 public static Item item(Optic optic){
  if(FOUR_X.equals(optic))return Firearms.SCOPE.get();
  if(RED_DOT.equals(optic))return Firearms.RED_DOT.get();
  throw new IllegalArgumentException("Unknown optic");
 }
 public static boolean magnified(ItemStack gun){var optic=optic(gun);return optic!=null&&optic.magnification()>1;}
 public static boolean redDot(ItemStack gun){return RED_DOT.equals(optic(gun));}
 public static boolean accepts(ItemStack gun,ItemStack part){
  var optic=part(part);
  return !gun.has(Firearms.OPTIC.get())&&(optic==FOUR_X&&GunDefinitions.isRifle(gun)||optic==RED_DOT&&gun.is(Firearms.CARBINE.get()));
 }
 private Attachments(){}
}
