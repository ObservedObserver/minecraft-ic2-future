package dev.firearms;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.SoundEvent;
/** Gameplay profiles shared by client presentation and authoritative server rules. */
public final class GunDefinitions {
 public record Profile(int capacity,int interval,float damage,double range,boolean boltAction) {}
 public static final Profile CARBINE=new Profile(30,3,7,64,false), KAR98K=new Profile(5,24,24,160,true);
 public static final Profile HEAVY_MACHINE_GUN = new Profile(Ammunition.BELT_CAPACITY, 2, 8, 64, false);
 public static final Profile VULCAN = new Profile(Ammunition.BELT_CAPACITY, 1, 4, 64, false);
 public static final int VULCAN_ROUNDS_PER_TICK = 4;
 public static final float VULCAN_SPREAD = 1.4f;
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
  return damage(of(s), distance, head);
 }
 public static float damage(Profile p,double distance,boolean head){
  // Preserve the old 0-96 block curve, then keep losing damage throughout the extended range.
  // The server ray ends at 160; there is no long-range 90% damage floor.
  double fall=p.boltAction()
   ? (distance<=96?Math.clamp(1-(distance-64)*.1/32,.9,1):Math.clamp(.9-(distance-96)*.6/64,0,.9))
   : Math.clamp(1-(distance-32)*.6/32,.4,1);
  return (float)(p.damage()*fall*(head?3:1));
 }
 private GunDefinitions(){}
}
