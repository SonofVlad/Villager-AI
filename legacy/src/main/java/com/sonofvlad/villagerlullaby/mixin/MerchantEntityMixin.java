package com.sonofvlad.villagerlullaby.mixin;

import com.sonofvlad.villagerlullaby.Config;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.village.TradeOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MerchantEntity.class)
public abstract class MerchantEntityMixin {
    /**
     * A villager trade still grants items, XP, statistics, and advancement
     * progress; only the persistent use-counter increment is suppressed.
     */
    @Redirect(
        method = "trade",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/village/TradeOffer;use()V")
    )
    private void villagerLullaby$keepVillagerOfferAvailable(TradeOffer offer) {
        if (!Config.infiniteVillagerTrades || !((Object)this instanceof VillagerEntity)) {
            offer.use();
        }
    }
}
