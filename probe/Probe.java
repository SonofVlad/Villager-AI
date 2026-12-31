package probe;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.block.Blocks;
import com.sonofvlad.villagerlullaby.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(MinecraftServer.class)
abstract class Probe {
 @Inject(method="tickServer",at=@At("TAIL"))
 private void probeTick(CallbackInfo ci) throws Exception {
  var server=(MinecraftServer)(Object)this;
  if(server.getTickCount()!=100)return;
  var w=server.overworld();
  var list=w.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(Villager.class), Entity::isAlive);
  if(list.size()!=21)throw new AssertionError(list.size());
  var method=Mob.class.getDeclaredMethod("serverAiStep");
  method.setAccessible(true);
  var p=new ServerPlayer(server,w,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Tester"),ClientInformation.createDefault());
  var v=list.getFirst();
  var state=(VillagerStateAccess)v;
  var floor=v.blockPosition().below();
  for(var a:list) if(((VillagerStateAccess)a).villagerLullaby$getAiInterval()!=0)throw new AssertionError("reload");
  System.out.println("PASS 21 reloaded stasis");
  v.setTradingPlayer(p);
  method.invoke(v);
  if(state.villagerLullaby$getMode()!=VillagerMode.TRADING)throw new AssertionError("trading");
  var offer=new MerchantOffer(new ItemCost(Items.EMERALD,10),java.util.Optional.empty(),new ItemStack(Items.BOOK),0,2,1,0.5f,5);
  offer.setSpecialPriceDiff(-2);
  for(int i=0;i<100;i++) v.notifyTrade(offer);
  if(offer.getUses()!=0||offer.getDemand()!=0||offer.getCostA().getCount()!=8)throw new AssertionError("offer");
  v.setTradingPlayer(null);
  System.out.println("PASS 100 trades, demand, discount");
  w.players().add(p);
  try {
   for(int i=0;i<100;i++){
    w.setBlockAndUpdate(floor,Blocks.EMERALD_BLOCK.defaultBlockState());
    method.invoke(v);
    if(state.villagerLullaby$getAiInterval()!=0)throw new AssertionError("stasis");
    w.setBlockAndUpdate(floor,Blocks.STONE.defaultBlockState());
    int d=new int[]{8,24,40,55}[i%4];
    p.setPos(v.getX()+d,v.getY(),v.getZ());
    method.invoke(v);
    if(state.villagerLullaby$getAiInterval()!=new int[]{1,4,10,20}[i%4])throw new AssertionError("range "+d+" got "+state.villagerLullaby$getAiInterval());
   }
   w.setBlockAndUpdate(floor,Blocks.GOLD_BLOCK.defaultBlockState());
   method.invoke(v);
   if(state.villagerLullaby$getMode()!=VillagerMode.GOLD_EXEMPT)throw new AssertionError("gold");
   System.out.println("PASS 100 transitions all distances and gold");
  } finally {w.players().remove(p);}
 }
}
