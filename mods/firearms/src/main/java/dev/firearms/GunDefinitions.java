package dev.firearms;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.SoundEvent;
/** Gameplay profiles shared by client presentation and authoritative server rules. */
public final class GunDefinitions {
 public record Profile(int capacity,int interval,float damage,double range,boolean boltAction) {}
 public static final Profile CARBINE=new Profile(30,3,7,64,false), KAR98K=new Profile(5,24,24,96,true);
 public static boolean isGun(ItemStack s){return s.is(Firearms.CARBINE.get())||isRifle(s);}
 public static boolean isRifle(ItemStack s){return s.is(Firearms.KAR98K.get());}
 public static Profile of(ItemStack s){return isRifle(s)?KAR98K:CARBINE;}
 /** Full angular width in degrees; authoritative aim state also controls movement penalties. */
 public static float spread(ItemStack s,boolean aiming,boolean grounded,boolean moving){
  float base=aiming?(isRifle(s)?.03f:.10f):(isRifle(s)?4.8f:3.0f);
  return base+(!grounded?2f:moving?(aiming?.20f:.8f):0);
 }
 public static SoundEvent shot(ItemStack s){return (isRifle(s)?Firearms.RIFLE_SHOT:Firearms.SHOT).get();}
 public static SoundEvent distant(ItemStack s){return (isRifle(s)?Firearms.RIFLE_DISTANT:Firearms.DISTANT).get();}
 public static float damage(ItemStack s,double distance,boolean head){
  var p=of(s);double fall=p.boltAction()?Math.clamp(1-(distance-64)*.1/32,.9,1):Math.clamp(1-(distance-32)*.6/32,.4,1);
  return (float)(p.damage()*fall*(head?3:1));
 }
 private GunDefinitions(){}
}
