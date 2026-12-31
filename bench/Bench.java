package bench;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.entity.EntityTypeTest;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.Arrays;

@Mixin(MinecraftServer.class)
abstract class Bench {
    @Unique private long vlStart;
    @Unique private final long[] vlTimes = new long[600];

    @Inject(method="tickServer", at=@At("HEAD"))
    private void begin(CallbackInfo ci) {
        vlStart = System.nanoTime();
    }

    @Inject(method="tickServer", at=@At("TAIL"))
    private void finish(CallbackInfo ci) {
        long elapsed = System.nanoTime() - vlStart;
        var s = (MinecraftServer)(Object)this;
        int t = s.getTickCount();
        if (t == 5) {
            runCommand(s, "forceload add 0 0 47 47");
            runCommand(s, "difficulty peaceful");
            s.tickRateManager().requestGameToSprint(4200);
        }
        if (t == 100) {
            runCommand(s, "fill 0 99 0 47 101 47 stone");
            runCommand(s, "time set noon");
        }
        if (t < 200) return;
        int stage = (t-200)/1000;
        int tick = (t-200)%1000;
        if (stage >= 4) return;
        int count = new int[]{100,250,500,500}[stage];
        if (tick == 0) {
            if (stage == 3) runCommand(s, "fill 0 99 0 47 99 47 emerald_block");
            int previous = new int[]{0,100,250,500}[stage];
            for(int i=previous;i<count;i++) {
                int x=1+2*(i%23), z=1+2*(i/23);
                runCommand(s,"fill "+x+" 100 "+z+" "+x+" 101 "+z+" air");
                runCommand(s,"summon villager "+x+".5 100 "+z+".5");
            }
        }
        if (tick >= 400) vlTimes[tick-400] = elapsed;
        if (tick == 999) {
            var villagers=s.overworld().getEntities(EntityTypeTest.forClass(Villager.class), Villager::isAlive);
            if(villagers.size()!=count) throw new AssertionError(villagers.size());
            Arrays.sort(vlTimes);
            System.out.printf(java.util.Locale.ROOT,"VLRESULT %d %d %.4f %.4f %.4f%n",stage,count,
                Arrays.stream(vlTimes).average().orElseThrow()/1e6,vlTimes[299]/1e6,vlTimes[569]/1e6);
            runCommand(s,"villagerlullaby stats");
            if(stage==3) s.halt(false);
        }
    }

    @Unique private static void runCommand(MinecraftServer server,String cmd) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),cmd);
    }
}
