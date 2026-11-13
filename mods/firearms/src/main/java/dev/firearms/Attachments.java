package dev.firearms;
import net.minecraft.world.item.ItemStack;
/** One optic socket, identified by stable type ID; no optic defaults added to legacy guns. */
public final class Attachments {
 public record Optic(String id,float magnification) {}
 public static final Optic FOUR_X=new Optic("firearms:scope_4x",4);
 public static Optic optic(ItemStack gun){return GunDefinitions.isRifle(gun)&&FOUR_X.id().equals(gun.getOrDefault(Firearms.OPTIC.get(),""))?FOUR_X:null;}
 public static boolean accepts(ItemStack gun,ItemStack part){return GunDefinitions.isRifle(gun)&&part.is(Firearms.SCOPE.get())&&!gun.has(Firearms.OPTIC.get());}
 private Attachments(){}
}
