package com.sonofvlad.villagerlullaby.mixin;

import com.sonofvlad.villagerlullaby.Config;
import com.sonofvlad.villagerlullaby.Adaptive;
import com.sonofvlad.villagerlullaby.VillagerMode;
import com.sonofvlad.villagerlullaby.VillagerStateAccess;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.raid.Raid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobEntityMixin implements VillagerStateAccess {
    @Unique private int villagerLullaby$awakeUntil;
    @Unique private int villagerLullaby$aiInterval = 1;
    @Unique private VillagerMode villagerLullaby$mode = VillagerMode.FULL;

    @Override
    public VillagerMode villagerLullaby$getMode() {
        return this.villagerLullaby$mode;
    }

    @Override
    public int villagerLullaby$getAiInterval() {
        return this.villagerLullaby$aiInterval;
    }

    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void villagerLullaby$throttleVillagerAi(CallbackInfo ci) {
        if (!((Object)this instanceof Villager villager)) {
            if (Config.freeRangeThrottling && Config.wakeRadius > 0) {
                Mob mob = (Mob)(Object)this;
                if (Math.floorMod(mob.tickCount + mob.getId(), Config.scanTicks) == 0
                    && ThreatTypes.types().containsKey(mob.getType())) {
                    int r = Config.wakeRadius;
                    for (Villager nearby : mob.level().getEntitiesOfClass(Villager.class, mob.getBoundingBox().inflate(r))) {
                        if (nearby.distanceToSqr(mob) <= r*r) {
                            ((MobEntityMixin)(Object)nearby).villagerLullaby$awakeUntil = nearby.tickCount + Config.wakeTicks;
                        }
                    }
                }
            }
            return;
        }

        BlockState standingBlock = villager.level().getBlockState(villager.blockPosition().below());

        // Gold is the highest-priority rule. It provides fully vanilla AI for
        // iron farms and any other villager that must never be throttled.
        if (standingBlock.is(Blocks.GOLD_BLOCK)) {
            this.villagerLullaby$aiInterval = 1;
            this.villagerLullaby$mode = VillagerMode.GOLD_EXEMPT;
            Adaptive.record(false);
            return;
        }

        if (Config.emeraldStasis && villagerLullaby$isStandingOn(villager, Blocks.EMERALD_BLOCK)) {
            if (villager.isTrading()) {
                this.villagerLullaby$aiInterval = 1;
                this.villagerLullaby$mode = VillagerMode.TRADING;
                Adaptive.record(false);
                return;
            }
            this.villagerLullaby$aiInterval = 0;
            this.villagerLullaby$mode = VillagerMode.EMERALD_STASIS;
            villager.getNavigation().stop();
            Adaptive.record(true);
            ci.cancel();
            return;
        }

        if (villager.isTrading()) {
            this.villagerLullaby$aiInterval = 1;
            this.villagerLullaby$mode = VillagerMode.TRADING;
            Adaptive.record(false);
            return;
        }

        if (!Config.freeRangeThrottling) {
            this.villagerLullaby$aiInterval = 1;
            this.villagerLullaby$mode = VillagerMode.FULL;
            Adaptive.record(false);
            return;
        }

        if (villager.tickCount < this.villagerLullaby$awakeUntil || villager.hurtTime > 0 || villager.isOnFire()) {
            this.villagerLullaby$aiInterval = 1;
            this.villagerLullaby$mode = VillagerMode.EMERGENCY;
            Adaptive.record(false);
            return;
        }

        if (villager.getBrain().getMemory(MemoryModuleType.HURT_BY).isPresent()
            || villager.getBrain().getMemory(MemoryModuleType.HURT_BY_ENTITY).isPresent()
            || villager.getBrain().getMemory(MemoryModuleType.NEAREST_HOSTILE).isPresent()) {
            this.villagerLullaby$aiInterval = 1;
            this.villagerLullaby$mode = VillagerMode.EMERGENCY;
            Adaptive.record(false);
            return;
        }

        int phase = villager.tickCount + villager.getId();
        // Emerald stasis uses 0 to mean that AI is fully suspended. If a
        // villager steps or jumps off the block, never carry that sentinel
        // into the ordinary throttling modulo below.
        if (this.villagerLullaby$aiInterval <= 0
            || Math.floorMod(phase, Config.playerCheckInterval) == 0) {
            this.villagerLullaby$aiInterval = villagerLullaby$chooseInterval(villager, (ServerLevel)villager.level());
        }

        this.villagerLullaby$mode = this.villagerLullaby$aiInterval == 1 ? VillagerMode.FULL : VillagerMode.THROTTLED;

        if (Math.floorMod(phase, this.villagerLullaby$aiInterval) != 0) {
            Adaptive.record(true);
            ci.cancel();
        } else {
            Adaptive.record(false);
        }
    }

    @Unique
    private static boolean villagerLullaby$isStandingOn(Villager villager, net.minecraft.world.level.block.Block block) {
        AABB box = villager.getBoundingBox();
        int y = Mth.floor(box.minY - 0.01);
        int minX = Mth.floor(box.minX + 0.001);
        int maxX = Mth.floor(box.maxX - 0.001);
        int minZ = Mth.floor(box.minZ + 0.001);
        int maxZ = Mth.floor(box.maxZ - 0.001);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (villager.level().getBlockState(pos.set(x, y, z)).is(block)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Unique
    private static int villagerLullaby$chooseInterval(Villager villager, ServerLevel world) {
        Raid raid = world.getRaidAt(villager.blockPosition());
        if (raid != null && raid.isActive() && !raid.isOver()) {
            return 1;
        }

        Player player = world.getNearestPlayer(villager, Config.farDistance);
        if (player == null) {
            return Adaptive.interval(Config.dormantAiInterval,2);
        }

        double squaredDistance = villager.distanceToSqr(player);
        if (squaredDistance <= (double)Config.fullSpeedDistance * Config.fullSpeedDistance) {
            return 1;
        }
        if (squaredDistance <= (double)Config.mediumDistance * Config.mediumDistance) {
            return Adaptive.interval(Config.mediumAiInterval,0);
        }
        return Adaptive.interval(Config.farAiInterval,1);
    }
}
