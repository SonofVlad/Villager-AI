package com.sonofvlad.villagerlullaby.mixin;

import com.sonofvlad.villagerlullaby.Config;
import com.sonofvlad.villagerlullaby.VillagerMode;
import com.sonofvlad.villagerlullaby.VillagerStateAccess;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.village.raid.Raid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public abstract class MobEntityMixin implements VillagerStateAccess {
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

    @Inject(method = "tickNewAi", at = @At("HEAD"), cancellable = true)
    private void villagerLullaby$throttleVillagerAi(CallbackInfo ci) {
        if (!((Object)this instanceof VillagerEntity villager)) {
            return;
        }

        BlockState standingBlock = villager.getEntityWorld().getBlockState(villager.getBlockPos().down());

        // Gold is the highest-priority rule. It provides fully vanilla AI for
        // iron farms and any other villager that must never be throttled.
        if (standingBlock.isOf(Blocks.GOLD_BLOCK)) {
            this.villagerLullaby$aiInterval = 1;
            this.villagerLullaby$mode = VillagerMode.GOLD_EXEMPT;
            return;
        }

        if (Config.emeraldStasis && villagerLullaby$isStandingOn(villager, Blocks.EMERALD_BLOCK)) {
            if (villager.hasCustomer()) {
                this.villagerLullaby$aiInterval = 1;
                this.villagerLullaby$mode = VillagerMode.TRADING;
                return;
            }
            this.villagerLullaby$aiInterval = 0;
            this.villagerLullaby$mode = VillagerMode.EMERALD_STASIS;
            villager.getNavigation().stop();
            ci.cancel();
            return;
        }

        if (villager.hasCustomer()) {
            this.villagerLullaby$aiInterval = 1;
            this.villagerLullaby$mode = VillagerMode.TRADING;
            return;
        }

        if (!Config.freeRangeThrottling) {
            this.villagerLullaby$aiInterval = 1;
            this.villagerLullaby$mode = VillagerMode.FULL;
            return;
        }

        if (villager.hurtTime > 0 || villager.isOnFire()) {
            this.villagerLullaby$aiInterval = 1;
            this.villagerLullaby$mode = VillagerMode.EMERGENCY;
            return;
        }

        if (villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.HURT_BY).isPresent()
            || villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.HURT_BY_ENTITY).isPresent()
            || villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.NEAREST_HOSTILE).isPresent()) {
            this.villagerLullaby$aiInterval = 1;
            this.villagerLullaby$mode = VillagerMode.EMERGENCY;
            return;
        }

        int phase = villager.age + villager.getId();
        // Emerald stasis uses 0 to mean that AI is fully suspended. If a
        // villager steps or jumps off the block, never carry that sentinel
        // into the ordinary throttling modulo below.
        if (this.villagerLullaby$aiInterval <= 0
            || Math.floorMod(phase, Config.playerCheckInterval) == 0) {
            this.villagerLullaby$aiInterval = villagerLullaby$chooseInterval(villager, (ServerWorld)villager.getEntityWorld());
        }

        this.villagerLullaby$mode = this.villagerLullaby$aiInterval == 1 ? VillagerMode.FULL : VillagerMode.THROTTLED;

        if (Math.floorMod(phase, this.villagerLullaby$aiInterval) != 0) {
            ci.cancel();
        }
    }

    @Unique
    private static boolean villagerLullaby$isStandingOn(VillagerEntity villager, net.minecraft.block.Block block) {
        Box box = villager.getBoundingBox();
        int y = MathHelper.floor(box.minY - 0.01);
        int minX = MathHelper.floor(box.minX + 0.001);
        int maxX = MathHelper.floor(box.maxX - 0.001);
        int minZ = MathHelper.floor(box.minZ + 0.001);
        int maxZ = MathHelper.floor(box.maxZ - 0.001);
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (villager.getEntityWorld().getBlockState(pos.set(x, y, z)).isOf(block)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Unique
    private static int villagerLullaby$chooseInterval(VillagerEntity villager, ServerWorld world) {
        Raid raid = world.getRaidAt(villager.getBlockPos());
        if (raid != null && raid.isActive() && !raid.isFinished()) {
            return 1;
        }

        PlayerEntity player = world.getClosestPlayer(villager, Config.farDistance);
        if (player == null) {
            return Config.dormantAiInterval;
        }

        double squaredDistance = villager.squaredDistanceTo(player);
        if (squaredDistance <= (double)Config.fullSpeedDistance * Config.fullSpeedDistance) {
            return 1;
        }
        if (squaredDistance <= (double)Config.mediumDistance * Config.mediumDistance) {
            return Config.mediumAiInterval;
        }
        return Config.farAiInterval;
    }
}
