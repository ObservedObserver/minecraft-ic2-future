package dev.firearms.test;
import dev.firearms.*;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtOps;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestHelper;
import static dev.firearms.test.CarbineTests.*;
public final class RifleTests {
 static void install(Map<String,Consumer<GameTestHelper>> tests){
  RifleRangeTests.install(tests);
  tests.put("aim_accuracy_actual_server_hits",h->{
   var p=player(h);p.setPos(p.getX(),290,p.getZ());p.setNoGravity(true);p.setOnGround(true);p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
   for(int z=0;z<=48;z+=8)h.getLevel().getChunk(BlockPos.containing(p.position().add(0,0,z)));
   var target=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);target.setNoAi(true);target.setNoGravity(true);
   target.setPos(p.getX(),p.getEyeY()-.65,p.getZ()+40);target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);h.getLevel().addFreshEntity(target);
   for(var item:new Item[]{Firearms.CARBINE.get(),Firearms.KAR98K.get()}) {
    int[] hits=new int[2];
    for(int aim=0;aim<2;aim++) {
     p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(item));GunService.clear(p);p.getRandom().setSeed(34291);p.setXRot(0);p.setYRot(0);
     for(int n=0;n<60;n++) {target.setHealth(1000);target.setInvulnerableTime(0);loaded(p,5);check(GunService.fire(p,aim==1),"accuracy shot accepted");if(target.getHealth()<1000)hits[aim]++;advance(p,GunDefinitions.of(p.getMainHandItem()).interval());}
    }
    check(hits[1]>=58&&hits[0]<=40&&hits[1]>hits[0]*1.5,"ADS concentrates hits on a 40m target: "+item+" hip="+hits[0]+" ADS="+hits[1]);
   }
   target.discard();h.succeed();
  });
  tests.put("rifle_native_recipes",h->{
   var cases=AmmunitionTests.craft(h,Items.COPPER_INGOT,Items.COPPER_INGOT,Items.COPPER_INGOT,Items.IRON_NUGGET);check(cases.is(Firearms.RIFLE_CASE.get())&&cases.getCount()==32,"case cost");
   var heads=AmmunitionTests.craft(h,Items.IRON_INGOT,Items.IRON_INGOT,Items.COPPER_INGOT);check(heads.is(Firearms.RIFLE_PROJECTILE.get())&&heads.getCount()==16,"projectile cost");
   check(AmmunitionTests.craft(h,Firearms.RIFLE_CASE.get(),Firearms.RIFLE_PROJECTILE.get(),Firearms.POWDER.get(),Firearms.POWDER.get()).is(Firearms.RIFLE_AMMO.get()),"two powder required");
   check(AmmunitionTests.craft(h,Firearms.RIFLE_CASE.get(),Firearms.RIFLE_PROJECTILE.get(),Firearms.POWDER.get()).isEmpty(),"one powder insufficient");
   check(AmmunitionTests.craft(h,Items.SPYGLASS,Items.IRON_INGOT,Items.IRON_INGOT,Items.GLASS).is(Firearms.SCOPE.get()),"scope recipe");h.succeed();});
  tests.put("rifle_caliber_isolated",h->{var rifle=new ItemStack(Firearms.KAR98K.get());check(!Ammunition.canReload(rifle,Firearms.magazine(30)),"carbine magazine rejected");check(!Ammunition.canLoad(Firearms.magazine(0),new ItemStack(Firearms.RIFLE_AMMO.get())),"792 cannot enter 556 magazine");var p=player(h);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,rifle);p.getInventory().setItem(1,new ItemStack(Firearms.AMMO.get(),64));check(!GunService.reload(p),"556 cannot enter rifle");h.succeed();});
  tests.put("rifle_reload_per_round_cancel",h->{var p=player(h);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Firearms.KAR98K.get()));p.getInventory().setItem(1,new ItemStack(Firearms.RIFLE_AMMO.get(),10));check(GunService.reload(p),"begin");advance(p,17);check(Firearms.rounds(p.getMainHandItem())==0,"first waits");advance(p,1);check(Firearms.rounds(p.getMainHandItem())==1&&p.getInventory().getItem(1).getCount()==9,"one credit");advance(p,9);GunService.cancel(p);advance(p,30);check(Firearms.rounds(p.getMainHandItem())==1&&p.getInventory().getItem(1).getCount()==9,"cancel partial preserves completed bullet");h.succeed();});
  tests.put("rifle_reload_full_and_changed_slot",h->{var p=player(h);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Firearms.KAR98K.get()));p.getInventory().setItem(1,new ItemStack(Firearms.RIFLE_AMMO.get(),10));GunService.reload(p);for(int i=0;i<5;i++)advance(p,18);check(Firearms.rounds(p.getMainHandItem())==5&&p.getInventory().getItem(1).getCount()==5,"five bullets conserve");check(!GunService.reload(p),"full rejected");loaded(p,2);GunService.reload(p);p.getInventory().setItem(1,new ItemStack(Items.DIAMOND));advance(p,18);check(Firearms.rounds(p.getMainHandItem())==2&&p.getInventory().getItem(1).is(Items.DIAMOND),"changed input never overwritten");h.succeed();});
  tests.put("rifle_bolt_cadence",h->{var p=player(h);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Firearms.KAR98K.get()));loaded(p,5);check(GunService.fire(p,true),"first");advance(p,20);check(!GunService.fire(p,true)&&Firearms.rounds(p.getMainHandItem())==4,"bolt interval");advance(p,4);check(GunService.fire(p,true)&&CarbineItem.wear(p.getMainHandItem())==2,"next single shot");h.succeed();});
  tests.put("rifle_scope_install_remove_repair_save",h->{var w=new WorkshopEntity(BlockPos.ZERO,Firearms.BENCH.get().defaultBlockState());var gun=new ItemStack(Firearms.KAR98K.get());gun.set(Firearms.ROUNDS.get(),3);gun.set(Firearms.WEAR.get(),700);gun.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("my98"));w.setItem(0,gun);w.setItem(1,new ItemStack(Firearms.SCOPE.get()));check(w.work(),"scope fitted");var scoped=w.removeItemNoUpdate(4);check(Attachments.optic(scoped)!=null,"socket recognized");var ops=h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);scoped=ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,scoped).getOrThrow()).getOrThrow();w.setItem(0,scoped);w.setItem(1,new ItemStack(Firearms.REPAIR_KIT.get()));check(w.work(),"repair");var repaired=w.removeItemNoUpdate(4);check(Attachments.optic(repaired)!=null&&Firearms.rounds(repaired)==3&&CarbineItem.wear(repaired)==200&&repaired.getHoverName().getString().equals("my98"),"all data retained");w.setItem(0,repaired);check(w.removeOptic(),"detach");check(w.getItem(1).is(Firearms.SCOPE.get())&&Attachments.optic(w.getItem(4))==null&&Firearms.rounds(w.getItem(4))==3,"no duplication, scope returned");check(!w.removeOptic(),"repeat rejected");h.succeed();});
  tests.put("rifle_native_workbench_assembly",h->{var w=new WorkshopEntity(BlockPos.ZERO,Firearms.BENCH.get().defaultBlockState());w.setItem(0,new ItemStack(Firearms.BOLT_RECEIVER.get()));w.setItem(1,new ItemStack(Firearms.BARREL.get()));w.setItem(2,new ItemStack(Firearms.WOOD_STOCK.get()));check(!w.work(),"requires flint");w.setItem(3,new ItemStack(Items.FLINT));check(w.work()&&w.getItem(4).is(Firearms.KAR98K.get())&&Firearms.rounds(w.getItem(4))==0,"empty rifle assembled");for(int i=0;i<4;i++)check(w.getItem(i).isEmpty(),"materials spent");h.succeed();});
  tests.put("balance_carbine_body_zombie",h->zombie(h,false,.8,false));
  tests.put("balance_carbine_head_zombie",h->zombie(h,false,1.85,true));
  tests.put("balance_rifle_foot_zombie",h->zombie(h,true,.15,false));
  tests.put("balance_rifle_body_zombie",h->zombie(h,true,.9,false));
  tests.put("balance_threefold_not_instant_kill",h->{var p=player(h);var z=EntityTypes.ZOMBIE.create(h.getLevel(),EntitySpawnReason.COMMAND);z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);z.setHealth(100);var source=new net.minecraft.world.damagesource.DamageSource(h.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(GunService.BULLET),p);check(z.hurtServer(h.getLevel(),source,GunDefinitions.damage(new ItemStack(Firearms.KAR98K.get()),10,true))&&z.isAlive(),"high health survives 72-point headshot");check(GunService.damage(10,true)==3*GunService.damage(10,false),"shared threefold multiplier");h.succeed();});
 }
 static void zombie(GameTestHelper h,boolean rifle,double height,boolean head){
  var p=player(h);if(rifle)p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Firearms.KAR98K.get()));loaded(p,5);
  var z=EntityTypes.ZOMBIE.create(h.getLevel(),EntitySpawnReason.COMMAND);z.setNoAi(true);z.setPos(p.getX(),p.getY(),p.getZ()+6);h.getLevel().addFreshEntity(z);
  var delta=z.position().add(0,height,0).subtract(p.getEyePosition());p.setXRot((float)-Math.toDegrees(Math.atan2(delta.y,delta.horizontalDistance())));
  int shots=0;while(z.isAlive()&&shots<5){check(GunService.fire(p,true),"accepted shot");shots++;advance(p,24);}
  check(!z.isAlive()&&(rifle||head?shots==1:shots>=3&&shots<=4),"expected zombie shots, got "+shots);z.discard();h.succeed();
 }
}
