package com.sonofvlad.villagerlullaby.mixin;

import com.sonofvlad.villagerlullaby.Config;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.ItemCost;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MerchantOffer.class)
public abstract class TradeOfferMixin {
    @Shadow private int specialPriceDiff;

    /**
     * Ignore demand without changing the saved demand or multiplier. Reputation
     * adjustments remain represented by specialPriceDiff.
     */
    @Inject(method = "getModifiedCostCount", at = @At("HEAD"), cancellable = true)
    private void villagerLullaby$priceWithoutDemand(ItemCost firstBuyItem, CallbackInfoReturnable<Integer> cir) {
        if (Config.disableDemandInflation) {
            ItemStack original = firstBuyItem.itemStack();
            cir.setReturnValue(Math.clamp(firstBuyItem.count() + this.specialPriceDiff, 1, original.getMaxStackSize()));
        }
    }

    /**
     * Trade offers sent to unmodded clients advertise zero demand, keeping the
     * client display consistent with the server-side price calculation. The
     * actual saved field is untouched because the persistent codec reads it
     * directly rather than through this getter.
     */
    @Inject(method = "getDemand", at = @At("HEAD"), cancellable = true)
    private void villagerLullaby$advertiseZeroDemand(CallbackInfoReturnable<Integer> cir) {
        if (Config.disableDemandInflation) {
            cir.setReturnValue(0);
        }
    }
}
